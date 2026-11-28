package dev.curatorium.emotes.client;

import dev.curatorium.emotes.net.Emote;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.ToIntFunction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

/** Turns {@code :name:} in received chat into emotes drawn with the emote font. */
public final class ChatEmotes {
    /** Discord emoji names: 2 to 32 letters, digits and underscores. */
    public static final Pattern TOKEN = Pattern.compile(":([A-Za-z0-9_]{2,32}):");

    /**
     * The message with each known {@code :name:} replaced, keeping the styles (colours, click
     * and hover events) around it. Returns the same object when nothing matched.
     */
    public static Component apply(Component message, Function<String, Emote> lookup, ToIntFunction<Emote> codepoint) {
        // Quick check on the plain text before rebuilding anything.
        if (message.getString().indexOf(':') < 0 || !TOKEN.matcher(message.getString()).find()) return message;
        MutableComponent out = Component.empty();
        boolean[] changed = { false };
        message.visit((style, text) -> {
            Matcher m = TOKEN.matcher(text);
            int from = 0, pos = 0;
            while (pos < text.length() && m.find(pos)) {
                Emote e = lookup.apply(m.group(1));
                int cp = e == null ? -1 : codepoint.applyAsInt(e);
                if (cp < 0) {
                    // Unknown name: leave it, but let its closing ':' start the next one (":no:yes:").
                    pos = m.end() - 1;
                    continue;
                }
                if (m.start() > from) out.append(Component.literal(text.substring(from, m.start())).withStyle(style));
                out.append(emote(e, cp, style));
                from = pos = m.end();
                changed[0] = true;
            }
            if (from < text.length()) out.append(Component.literal(text.substring(from)).withStyle(style));
            return Optional.empty();
        }, Style.EMPTY);
        return changed[0] ? out : message;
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
