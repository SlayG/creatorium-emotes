package dev.curatorium.emotes.client;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.network.chat.Component;

/**
 * {@link ChatEmotes#apply} for text drawn every frame (tab list, nametags), remembered so the
 * same name isn't rebuilt each frame. Render thread only; cleared when the emote list changes.
 */
public final class EmoteText {
    private static final int MAX = 512;
    private static final Map<Component, Component> cache = new LinkedHashMap<>(64, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Component, Component> eldest) {
            return size() > MAX;
        }
    };

    public static Component apply(Component text) {
        if (text == null || !EmotesConfig.ENABLED.get() || EmoteRegistry.all().isEmpty()) return text;
        return cache.computeIfAbsent(text, t -> ChatEmotes.apply(t, EmoteRegistry::find, EmoteRegistry::codepoint));
    }

    static void invalidate() {
        cache.clear();
    }

    private EmoteText() {}
}
