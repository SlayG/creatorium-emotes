package dev.curatorium.emotes.client;

import dev.curatorium.emotes.CuratoriumEmotes;
import dev.curatorium.emotes.net.Emote;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.game.ClientboundCustomChatCompletionsPacket;

/**
 * The emotes the current server offers, and the private-use character each one is drawn as
 * with the emote font. Characters are handed out once per game session and never reused, so
 * chat already on screen keeps showing the right emote after the list changes.
 */
public final class EmoteRegistry {
    /** First of the Private Use Area characters used; the emote font has nothing else. */
    static final int FIRST_CODEPOINT = 0xE000;
    private static final int LAST_CODEPOINT = 0xF8FF;

    private static volatile List<Emote> emotes = List.of();
    private static volatile Map<String, Emote> exact = Map.of();
    private static volatile Map<String, Emote> folded = Map.of();
    private static final Map<Long, Integer> codepoints = new HashMap<>();
    private static final Map<Integer, Emote> byCodepoint = new ConcurrentHashMap<>();
    private static int next = FIRST_CODEPOINT;

    /** Called on the main thread when the server sends its list. */
    public static synchronized void set(List<Emote> list) {
        Map<String, Emote> ex = new HashMap<>();
        Map<String, Emote> fo = new HashMap<>();
        for (Emote e : list) {
            ex.putIfAbsent(e.name(), e);
            fo.putIfAbsent(e.name().toLowerCase(Locale.ROOT), e);
            Integer cp = codepoints.get(e.id());
            if (cp == null && next <= LAST_CODEPOINT) {
                cp = next++;
                codepoints.put(e.id(), cp);
            }
            // Renames keep the character; the latest name and flags win.
            if (cp != null) byCodepoint.put(cp, e);
        }
        emotes = List.copyOf(list);
        exact = Map.copyOf(ex);
        folded = Map.copyOf(fo);
        EmoteText.invalidate();
        CuratoriumEmotes.LOG.info("Creatorium Emotes: the server offers {} emote(s)", list.size());
        refreshCompletions();
        EmoteImages.request(list);
    }

    /** On leaving a server. Characters stay assigned; textures are freed. */
    public static synchronized void clear() {
        setCompletions(List.of());
        emotes = List.of();
        exact = Map.of();
        folded = Map.of();
        EmoteText.invalidate();
        EmoteImages.clear();
    }

    private static List<String> completions = List.of();

    /** Tab completions: the server's emotes, plus Discord's default shortcodes unless turned off. */
    static synchronized void refreshCompletions() {
        List<String> tokens = new java.util.ArrayList<>(emotes.stream().map(Emote::token).toList());
        if (EmotesConfig.DEFAULT_EMOJIS.get()) tokens.addAll(DefaultEmojis.tokens());
        setCompletions(List.copyOf(tokens));
    }

    /** ":name:" as chat Tab completions (typing ":cat" then Tab), alongside player names. */
    private static void setCompletions(List<String> tokens) {
        var conn = Minecraft.getInstance().getConnection();
        if (conn != null) {
            var provider = conn.getSuggestionsProvider();
            provider.modifyCustomCompletions(ClientboundCustomChatCompletionsPacket.Action.REMOVE, completions);
            if (EmotesConfig.ENABLED.get()) provider.modifyCustomCompletions(ClientboundCustomChatCompletionsPacket.Action.ADD, tokens);
        }
        completions = tokens;
    }

    public static List<Emote> all() {
        return emotes;
    }

    /** By name: exact first, then ignoring case (as Curatorium Essentials matches them). */
    public static Emote find(String name) {
        Emote e = exact.get(name);
        return e != null ? e : folded.get(name.toLowerCase(Locale.ROOT));
    }

    /** The character this emote is drawn as, or -1 if none is left. */
    public static synchronized int codepoint(Emote e) {
        Integer cp = codepoints.get(e.id());
        return cp == null ? -1 : cp;
    }

    /** The emote drawn by this character, also after it left the list (so old chat keeps its look). */
    public static Emote byCodepoint(int cp) {
        if (cp >= DefaultEmojis.FIRST_CODEPOINT) return DefaultEmojis.byCodepoint(cp);
        return byCodepoint.get(cp);
    }

    private EmoteRegistry() {}
}
