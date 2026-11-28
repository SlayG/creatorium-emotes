package dev.curatorium.emotes.client;

import net.neoforged.neoforge.common.ModConfigSpec;

/** {@code config/curatorium_emotes-client.toml}. */
public final class EmotesConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue ENABLED;
    public static final ModConfigSpec.BooleanValue ANIMATE;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        ENABLED = b.comment("Show the server's Discord emojis in chat. Off leaves :name: as text and downloads nothing.")
                .define("enabled", true);
        ANIMATE = b.comment("Animate animated emojis. Off shows their first frame.").define("animate", true);
        SPEC = b.build();
    }

    private EmotesConfig() {}
}
