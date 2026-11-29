package dev.curatorium.emotes.client;

import dev.curatorium.emotes.net.Emote;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.ToIntFunction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

/** Turns {@code :name:} and Unicode emojis in received text into emotes drawn with the emote font. */
public final class ChatEmotes {
    /** Discord emoji names: letters, digits and underscores, plus + and - for :+1: and :-1:. */
    public static final Pattern TOKEN = Pattern.compile(":([A-Za-z0-9_+\\-]{2,32}):");

    /** Unicode emojis in text: given the text and a position, the emoji there (and its end), or null. */
    public interface UnicodeMatcher extends BiFunction<String, Integer, DefaultEmojis.Match> {}

    public static Component apply(Component message, Function<String, Emote> lookup, ToIntFunction<Emote> codepoint) {
        return apply(message, lookup, codepoint, null);
    }

    /**
     * The message with each known {@code :name:} (and, with {@code unicode}, each Unicode emoji)
     * replaced, keeping the styles (colours, click and hover events) around it. Returns the same
     * object when nothing matched.
     */
    public static Component apply(Component message, Function<String, Emote> lookup, ToIntFunction<Emote> codepoint,
                                  UnicodeMatcher unicode) {
        // Quick check on the plain text before rebuilding anything.
        String plain = message.getString();
        boolean tokens = plain.indexOf(':') >= 0 && TOKEN.matcher(plain).find();
        boolean emojis = unicode != null && mayHaveEmoji(plain);
        if (!tokens && !emojis) return message;
        MutableComponent out = Component.empty();
        boolean[] changed = { false };
        message.visit((style, text) -> {
            Matcher m = TOKEN.matcher(text);
            int from = 0, i = 0;
            while (i < text.length()) {
                char c = text.charAt(i);
                if (c == ':' && tokens) {
                    m.region(i, text.length());
                    if (m.lookingAt()) {
                        Emote e = lookup.apply(m.group(1));
                        int cp = e == null ? -1 : codepoint.applyAsInt(e);
                        if (cp >= 0) {
                            if (i > from) out.append(Component.literal(text.substring(from, i)).withStyle(style));
                            out.append(emote(e, cp, style));
                            from = i = m.end();
                            changed[0] = true;
                            continue;
                        }
                        // Unknown name: leave it, but let its closing ':' start the next one (":no:yes:").
                        i = m.end() - 1;
                        continue;
                    }
                } else if (emojis && DefaultEmojis.mayStart(c)) {
                    DefaultEmojis.Match hit = unicode.apply(text, i);
                    int cp = hit == null ? -1 : codepoint.applyAsInt(hit.emote());
                    if (cp >= 0) {
                        if (i > from) out.append(Component.literal(text.substring(from, i)).withStyle(style));
                        out.append(emote(hit.emote(), cp, style));
                        from = i = hit.end();
                        changed[0] = true;
                        continue;
                    }
                }
                i++;
            }
            if (from < text.length()) out.append(Component.literal(text.substring(from)).withStyle(style));
            return Optional.empty();
        }, Style.EMPTY);
        return changed[0] ? out : message;
    }

    private static boolean mayHaveEmoji(String s) {
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= 0x203C || c == 0xA9 || c == 0xAE || c == 0x20E3) return true;
        }
        return false;
    }

    /** One emote: its character in the emote font, white, with its name on hover and shift-click. */
    static MutableComponent emote(Emote e, int codepoint, Style around) {
        Style s = around.withFont(EmoteFontSet.ID)
                .withColor(ChatFormatting.WHITE)
                .withBold(false).withItalic(false).withObfuscated(false)
                .withUnderlined(false).withStrikethrough(false)
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(e.token())))
                .withInsertion(e.token());
        return Component.literal(new String(Character.toChars(codepoint))).withStyle(s);
    }

    private ChatEmotes() {}
}
