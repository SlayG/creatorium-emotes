package dev.curatorium.emotes.client;

import dev.curatorium.emotes.CuratoriumEmotes;
import dev.curatorium.emotes.net.Emote;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Discord's default (Unicode) emojis, with Discord's shortcodes: {@code :smile:}, {@code :thumbsup_tone3:},
 * {@code :flag_us:}... Loaded from {@code creatorium_emotes/default_emoji.tsv} (built from the MIT-licensed
 * discord-emoji tables), drawn with Twemoji images. Each emoji is one character from Plane 15's
 * private use area, so they never compete with the server's custom emotes for characters.
 */
public final class DefaultEmojis {
    public static final int FIRST_CODEPOINT = 0xF0000;
    private static final int VS16 = 0xFE0F;

    /** A Unicode emoji found in text: the emote, and where the text after it starts. */
    public record Match(Emote emote, int end) {}

    private static final class Node {
        Map<Integer, Node> next;
        Emote emote;
    }

    private static final class Table {
        final List<Emote> list = new ArrayList<>();
        final Map<String, Emote> byName = new HashMap<>();
        final List<String> tokens = new ArrayList<>();
        final Node root = new Node();
    }

    private static volatile Table table;

    private static Table table() {
        Table t = table;
        if (t == null) {
            synchronized (DefaultEmojis.class) {
                if (table == null) table = load();
                t = table;
            }
        }
        return t;
    }

    private static Table load() {
        Table t = new Table();
        try (InputStream in = DefaultEmojis.class.getResourceAsStream("/creatorium_emotes/default_emoji.tsv")) {
            if (in == null) throw new IOException("default_emoji.tsv missing");
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line;
            while ((line = r.readLine()) != null) {
                if (line.isEmpty() || line.startsWith("#")) continue;
                String[] f = line.split("\t");
                if (f.length < 3) continue;
                String[] names = f[2].split(",");
                Emote e = new Emote(names[0], -(t.list.size() + 1L), false, f[1]);
                t.list.add(e);
                for (String n : names) {
                    t.byName.putIfAbsent(n.toLowerCase(Locale.ROOT), e);
                    t.tokens.add(":" + n + ":");
                }
                Node node = t.root;
                for (int cp : f[0].codePoints().filter(c -> c != VS16).toArray()) {
                    if (node.next == null) node.next = new HashMap<>();
                    node = node.next.computeIfAbsent(cp, k -> new Node());
                }
                if (node.emote == null) node.emote = e;
            }
        } catch (IOException ex) {
            CuratoriumEmotes.LOG.warn("Creatorium Emotes: default emojis unavailable ({})", ex.toString());
        }
        return t;
    }

    /** By shortcode, ignoring case. Null if it isn't one of Discord's. */
    public static Emote find(String name) {
        return table().byName.get(name.toLowerCase(Locale.ROOT));
    }

    /** Every {@code :shortcode:}, aliases included, for Tab completion. */
    public static List<String> tokens() {
        return table().tokens;
    }

    public static int codepoint(Emote e) {
        return e.isDefault() ? FIRST_CODEPOINT + (int) (-e.id() - 1) : -1;
    }

    public static Emote byCodepoint(int cp) {
        int i = cp - FIRST_CODEPOINT;
        List<Emote> list = table().list;
        return i >= 0 && i < list.size() ? list.get(i) : null;
    }

    /** Whether a character could start an emoji, to skip plain text quickly. */
    static boolean mayStart(char c) {
        return c >= 0x203C || c == '#' || c == '*' || (c >= '0' && c <= '9') || c == 0xA9 || c == 0xAE;
    }

    /**
     * The longest emoji starting at {@code from}, or null. Variation selectors are optional, but a
     * lone character that's also ordinary text (©, ®, ™, ‼...) only counts when one follows it.
     */
    public static Match match(String text, int from) {
        Node node = table().root;
        Emote best = null;
        int bestEnd = -1, bestCount = 0, count = 0, i = from;
        while (i < text.length()) {
            int cp = text.codePointAt(i);
            if (cp == VS16) {
                i += Character.charCount(cp);
                if (best != null && bestEnd == i - 1) bestEnd = i;
                continue;
            }
            Node next = node.next == null ? null : node.next.get(cp);
            if (next == null) break;
            node = next;
            i += Character.charCount(cp);
            count++;
            if (node.emote != null) {
                best = node.emote;
                bestEnd = i;
                bestCount = count;
            }
        }
        if (best == null) return null;
        if (bestEnd < text.length() && text.charAt(bestEnd) == VS16) bestEnd++;
        if (bestCount == 1) {
            int first = text.codePointAt(from);
            boolean hasVs16 = bestEnd > 0 && text.charAt(bestEnd - 1) == VS16;
            if (first < 0x2190 && !hasVs16) return null;
        }
        return new Match(best, bestEnd);
    }

    private DefaultEmojis() {}
}
