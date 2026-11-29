package dev.curatorium.emotes.client;

import net.neoforged.neoforge.common.ModConfigSpec;

/** {@code config/creatorium_emotes-client.toml}. */
public final class EmotesConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue ENABLED;
    public static final ModConfigSpec.BooleanValue ANIMATE;
    public static final ModConfigSpec.BooleanValue DEFAULT_EMOJIS;
    public static final ModConfigSpec.BooleanValue TAB_LIST;
    public static final ModConfigSpec.BooleanValue NAMETAGS;
    public static final ModConfigSpec.BooleanValue NAMETAG_TAB_NAME;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        ENABLED = b.comment("Show the server's Discord emojis in chat. Off leaves :name: as text and downloads nothing.")
                .define("enabled", true);
        ANIMATE = b.comment("Animate animated emojis. Off shows their first frame.").define("animate", true);
        DEFAULT_EMOJIS = b.comment("Also show Discord's default emojis (:smile:, and emoji characters like 😄) with Twemoji images,",
                        "downloaded from cdn.jsdelivr.net the first time each one appears.")
                .define("defaultEmojis", true);
        TAB_LIST = b.comment("Show emojis in the tab list too.").define("tabList", true);
        NAMETAGS = b.comment("Show emojis in names above heads too.").define("nametags", true);
        NAMETAG_TAB_NAME = b.comment("Above a player's head, show the name the server gives them in the tab list",
                        "(nickname, rank prefix, AFK) instead of only their real name.")
                .define("nametagUsesTabListName", true);
        SPEC = b.build();
    }

    private EmotesConfig() {}
}
