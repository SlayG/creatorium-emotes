package dev.curatorium.emotes.client;

import dev.curatorium.emotes.CuratoriumEmotes;
import dev.curatorium.emotes.net.Emote;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.loading.FMLPaths;

/**
 * Downloads emote images from Discord's CDN (once: they're cached on disk by id, and an id's
 * image never changes), decodes them off the main thread, and keeps one texture per emote.
 */
public final class EmoteImages {
    private static final int MAX_BYTES = 1 << 20;
    /** Animated emotes not drawn for this long stop being re-uploaded. */
    private static final long IDLE_MS = 3000;

    private static final ExecutorService WORKERS = Executors.newFixedThreadPool(4, r -> {
        Thread t = new Thread(r, "Creatorium Emotes download");
        t.setDaemon(true);
        return t;
    });
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    /** Render thread only. */
    private static final Map<Long, EmoteTexture> textures = new HashMap<>();
    private static final Map<Long, Long> lastDrawn = new ConcurrentHashMap<>();
    private static final Set<Long> requested = ConcurrentHashMap.newKeySet();
    /** After a failed download, don't retry for a minute (default emojis are re-requested every frame). */
    private static final Map<Long, Long> retryAfter = new ConcurrentHashMap<>();
    private static final long RETRY_MS = 60_000;
    /** Bumped by clear(), so downloads from an earlier server don't land after leaving it. */
    private static volatile int generation;

    static ResourceLocation location(long id) {
        return ResourceLocation.fromNamespaceAndPath(CuratoriumEmotes.MOD_ID, "emote/" + Long.toUnsignedString(id));
    }

    /** Starts loading every emote not loaded yet. */
    static void request(List<Emote> list) {
        if (!EmotesConfig.ENABLED.get()) return;
        int gen = generation;
        long now = System.currentTimeMillis();
        for (Emote e : list) {
            Long wait = retryAfter.get(e.id());
            if (wait != null && wait > now) continue;
            if (!requested.add(e.id())) continue;
            WORKERS.execute(() -> {
                try {
                    EmoteFrames frames = EmoteFrames.decode(bytes(e));
                    Minecraft.getInstance().execute(() -> {
                        if (gen != generation) return;
                        EmoteTexture tex = new EmoteTexture(frames);
                        TextureManager tm = Minecraft.getInstance().getTextureManager();
                        tm.register(location(e.id()), tex);
                        textures.put(e.id(), tex);
                    });
                } catch (IOException | RuntimeException ex) {
                    CuratoriumEmotes.LOG.warn("Creatorium Emotes: could not load :{}: ({})", e.name(), ex.toString());
                    retryAfter.put(e.id(), System.currentTimeMillis() + RETRY_MS);
                    requested.remove(e.id());
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    requested.remove(e.id());
                }
            });
        }
    }

    private static byte[] bytes(Emote e) throws IOException, InterruptedException {
        Path dir = FMLPaths.GAMEDIR.get().resolve(CuratoriumEmotes.MOD_ID).resolve("cache");
        Path file = dir.resolve(e.isDefault() ? "twemoji-" + e.twemoji() + ".png"
                : Long.toUnsignedString(e.id()) + (e.animated() ? ".gif" : ".png"));
        if (Files.isRegularFile(file) && Files.size(file) > 0) return Files.readAllBytes(file);
        HttpRequest req = HttpRequest.newBuilder(URI.create(e.imageUrl()))
                .timeout(Duration.ofSeconds(10))
                .header("User-Agent", "CreatoriumEmotes/1.3 (Minecraft mod)")
                .GET().build();
        HttpResponse<InputStream> res = HTTP.send(req, HttpResponse.BodyHandlers.ofInputStream());
        byte[] data;
        try (InputStream in = res.body()) {
            if (res.statusCode() != 200) throw new IOException("HTTP " + res.statusCode());
            data = in.readNBytes(MAX_BYTES + 1);
        }
        if (data.length > MAX_BYTES) throw new IOException("image over 1 MB");
        Files.createDirectories(dir);
        Path tmp = Files.createTempFile(dir, "dl", ".tmp");
        Files.write(tmp, data);
        Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        return data;
    }

    /** Whether the emote's texture is ready. Render thread. */
    static boolean ready(long id) {
        return textures.containsKey(id);
    }

    /** Notes that the emote is on screen, so its animation keeps running. Render thread. */
    static void drawn(long id) {
        lastDrawn.put(id, System.currentTimeMillis());
    }

    /** Once per frame: moves animated emotes that are on screen to their current frame. */
    static void tick() {
        if (textures.isEmpty() || !EmotesConfig.ANIMATE.get()) return;
        long now = System.currentTimeMillis();
        for (Map.Entry<Long, EmoteTexture> en : textures.entrySet()) {
            EmoteTexture t = en.getValue();
            if (!t.animated()) continue;
            Long seen = lastDrawn.get(en.getKey());
            if (seen != null && now - seen < IDLE_MS) t.tick(now);
        }
    }

    /** Frees every texture. Main thread. */
    static void clear() {
        generation++;
        TextureManager tm = Minecraft.getInstance().getTextureManager();
        for (Long id : new HashSet<>(textures.keySet())) tm.release(location(id));
        textures.clear();
        requested.clear();
        retryAfter.clear();
        lastDrawn.clear();
    }

    private EmoteImages() {}
}
