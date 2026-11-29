package dev.curatorium.emotes.client;

import dev.curatorium.emotes.net.Emote;
import net.minecraft.network.chat.Component;

/** The server's custom emotes first, then (unless turned off) Discord's default emojis. */
public final class AllEmotes {
    public static Emote find(String name) {
        Emote e = EmoteRegistry.find(name);
        if (e != null || !EmotesConfig.DEFAULT_EMOJIS.get()) return e;
        return DefaultEmojis.find(name);
    }

    public static int codepoint(Emote e) {
        return e.isDefault() ? DefaultEmojis.codepoint(e) : EmoteRegistry.codepoint(e);
    }

    /** {@code :name:} and Unicode emojis in the text, swapped for emotes. */
    public static Component apply(Component text) {
        ChatEmotes.UnicodeMatcher unicode = EmotesConfig.DEFAULT_EMOJIS.get() ? DefaultEmojis::match : null;
        return ChatEmotes.apply(text, AllEmotes::find, AllEmotes::codepoint, unicode);
    }

    /** Whether there's anything to show at all. */
    public static boolean active() {
        return EmotesConfig.ENABLED.get() && (EmotesConfig.DEFAULT_EMOJIS.get() || !EmoteRegistry.all().isEmpty());
    }

    private AllEmotes() {}
}
