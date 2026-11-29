package dev.curatorium.emotes.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import dev.curatorium.emotes.net.Emote;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import org.junit.jupiter.api.Test;

class DefaultEmojisTest {
    private static String file(String text) {
        DefaultEmojis.Match m = DefaultEmojis.match(text, 0);
        return m == null ? null : m.emote().twemoji() + "@" + m.end();
    }

    @Test
    void shortcodesAndAliases() {
        assertEquals("1f604", DefaultEmojis.find("smile").twemoji());
        assertEquals("1f604", DefaultEmojis.find("SMILE").twemoji());
        Emote up = DefaultEmojis.find("thumbsup");
        assertNotNull(up);
        assertEquals(up, DefaultEmojis.find("+1"));
        assertEquals("1f44d-1f3fd", DefaultEmojis.find("thumbsup_tone3").twemoji());
        assertEquals("1f1fa-1f1f8", DefaultEmojis.find("flag_us").twemoji());
        assertNull(DefaultEmojis.find("catjam"));
    }

    @Test
    void codepointsRoundTrip() {
        Emote e = DefaultEmojis.find("skull");
        int cp = DefaultEmojis.codepoint(e);
        assertEquals(e, DefaultEmojis.byCodepoint(cp));
        assertEquals(true, cp >= DefaultEmojis.FIRST_CODEPOINT);
    }

    @Test
    void unicodeSequences() {
        assertEquals("1f604@2", file("😄 hi"));
        assertEquals("1f44d-1f3fd@4", file("👍🏽"));                          // skin tone
        assertEquals("1f468-1f3fc-200d-1f4bb@7", file("👨🏼‍💻!"));           // ZWJ sequence
        assertEquals("1f1fa-1f1f8@4", file("🇺🇸"));                          // flag
        assertEquals("2764@2", file("❤️"));                                 // with VS16
        assertEquals("2764@1", file("❤ x"));                                // without VS16
        assertEquals("31-20e3@3", file("1️⃣"));                             // keycap
    }

    @Test
    void ordinaryTextCharactersNeedTheEmojiSelector() {
        assertNull(file("© 2026"));
        assertNull(file("™"));
        assertNull(file("12 apples"));
        assertNotNull(file("©️"));
    }

    @Test
    void chatMixesTokensAndUnicode() {
        Component out = ChatEmotes.apply(Component.literal("gg :thumbsup: 😂 © ok"), DefaultEmojis::find,
                DefaultEmojis::codepoint, DefaultEmojis::match);
        List<String> runs = new ArrayList<>();
        out.visit((style, text) -> {
            runs.add(text.codePointAt(0) >= DefaultEmojis.FIRST_CODEPOINT ? "<emoji>" : text);
            return Optional.empty();
        }, Style.EMPTY);
        assertEquals(List.of("gg ", "<emoji>", " ", "<emoji>", " © ok"), runs);
    }
}
