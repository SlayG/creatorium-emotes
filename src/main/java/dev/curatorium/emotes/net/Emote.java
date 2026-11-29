package dev.curatorium.emotes.net;

/**
 * An emote: a Discord custom emoji (name, snowflake id, animated), or one of Discord's default
 * emojis ({@code twemoji} is its Twemoji image file, e.g. "1f604"; the id is negative and local).
 */
public record Emote(String name, long id, boolean animated, String twemoji) {
    /** Twemoji release the default emoji images come from (graphics CC-BY 4.0, by Twitter and contributors). */
    public static final String TWEMOJI_BASE = "https://cdn.jsdelivr.net/gh/jdecked/twemoji@17.0.3/assets/72x72/";

    /** A server custom emoji. */
    public Emote(String name, long id, boolean animated) {
        this(name, id, animated, null);
    }

    public boolean isDefault() {
        return twemoji != null;
    }

    /** The image to download, sized for in-game use. */
    public String imageUrl() {
        if (twemoji != null) return TWEMOJI_BASE + twemoji + ".png";
        return "https://cdn.discordapp.com/emojis/" + Long.toUnsignedString(id) + (animated ? ".gif" : ".png") + "?size=64";
    }

    /** As typed in chat. */
    public String token() {
        return ":" + name + ":";
    }
}
