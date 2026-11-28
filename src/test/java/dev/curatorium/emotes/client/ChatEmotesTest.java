package dev.curatorium.emotes.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import dev.curatorium.emotes.net.Emote;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import org.junit.jupiter.api.Test;

class ChatEmotesTest {
    private static final Emote CAT = new Emote("catjam", 1, true);
    private static final Emote TEA = new Emote("binaTea", 2, false);
    private static final Map<String, Emote> BY_NAME = Map.of("catjam", CAT, "binatea", TEA);

    private static Emote find(String name) {
        return BY_NAME.get(name.toLowerCase(Locale.ROOT));
    }

    private static int cp(Emote e) {
        return 0xE000 + (int) e.id();
    }

    private static Component apply(Component c) {
        return ChatEmotes.apply(c, ChatEmotesTest::find, ChatEmotesTest::cp);
    }

    /** Each styled run of the result as "text|font". */
    private static List<String> runs(Component c) {
        List<String> out = new ArrayList<>();
        c.visit((style, text) -> {
            out.add(text + "|" + style.getFont().getPath());
            return Optional.empty();
        }, Style.EMPTY);
        return out;
    }

    @Test
    void replacesKnownEmotes() {
        Component out = apply(Component.literal("hi :catjam: and :binaTea:!"));
        assertEquals(List.of("hi |default", "|emoji", " and |default", "|emoji", "!|default"), runs(out));
    }

    @Test
    void leavesUnknownNamesAndPlainTextAlone() {
        Component plain = Component.literal("no emotes here: 12:30");
        assertSame(plain, apply(plain));
        Component unknown = Component.literal(":nope: stays");
        assertSame(unknown, apply(unknown));
    }

    @Test
    void unknownThenKnownSharingAColon() {
        assertEquals(List.of(":nope|default", "|emoji"), runs(apply(Component.literal(":nope:binaTea:"))));
    }

    @Test
    void adjacentAndCaseInsensitive() {
        assertEquals(List.of("|emoji", "|emoji"), runs(apply(Component.literal(":CATJAM::catjam:"))));
    }

    @Test
    void keepsSurroundingStyleButEmoteIsPlainWhite() {
        Component in = Component.literal("x :catjam:").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
        List<Style> styles = new ArrayList<>();
        apply(in).visit((style, text) -> {
            styles.add(style);
            return Optional.empty();
        }, Style.EMPTY);
        assertEquals(2, styles.size());
        assertEquals(ChatFormatting.GOLD.getColor(), styles.get(0).getColor().getValue());
        assertEquals(true, styles.get(0).isBold());
        assertEquals(ChatFormatting.WHITE.getColor(), styles.get(1).getColor().getValue());
        assertEquals(false, styles.get(1).isBold());
        assertEquals(":catjam:", styles.get(1).getInsertion());
    }

    @Test
    void worksInsideTranslatedMessages() {
        Component in = Component.translatable("chat.type.text", Component.literal("Dev"), Component.literal("look :binaTea:"));
        String flat = apply(in).getString();
        assertEquals("<Dev> look ", flat);
    }

    @Test
    void outOfCharactersLeavesText() {
        Component in = Component.literal(":catjam:");
        assertSame(in, ChatEmotes.apply(in, ChatEmotesTest::find, e -> -1));
        assertNull(find("missing"));
    }
}
