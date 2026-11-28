package dev.curatorium.emotes.net;

/** A Discord custom emoji: its name, its snowflake id, and whether it's animated. */
public record Emote(String name, long id, boolean animated) {
    /** The image on Discord's CDN, sized for in-game use. */
    public String imageUrl() {
        return "https://cdn.discordapp.com/emojis/" + Long.toUnsignedString(id) + (animated ? ".gif" : ".png") + "?size=64";
    }

    /** As typed in chat. */
    public String token() {
        return ":" + name + ":";
    }
}
