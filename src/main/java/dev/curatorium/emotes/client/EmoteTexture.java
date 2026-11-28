package dev.curatorium.emotes.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import java.awt.image.BufferedImage;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.server.packs.resources.ResourceManager;

/**
 * One emote on the GPU: a {@link EmoteFrames#SIZE} square holding the current frame. All
 * frames stay on the CPU as one tall strip; changing frame uploads that part of the strip.
 * Create, tick and close it on the render thread.
 */
final class EmoteTexture extends AbstractTexture {
    private final NativeImage strip;
    private final EmoteFrames frames;
    private int shown = -1;

    EmoteTexture(EmoteFrames frames) {
        this.frames = frames;
        int n = frames.frames().size(), s = EmoteFrames.SIZE;
        strip = new NativeImage(NativeImage.Format.RGBA, s, s * n, false);
        for (int f = 0; f < n; f++) {
            BufferedImage img = frames.frames().get(f);
            for (int y = 0; y < s; y++) {
                for (int x = 0; x < s; x++) {
                    int argb = img.getRGB(x, y);
                    // NativeImage stores ABGR.
                    int abgr = (argb & 0xFF00FF00) | ((argb >> 16) & 0xFF) | ((argb & 0xFF) << 16);
                    strip.setPixelRGBA(x, f * s + y, abgr);
                }
            }
        }
        TextureUtil.prepareImage(getId(), s, s);
        show(0);
    }

    boolean animated() {
        return frames.frames().size() > 1;
    }

    /** Shows the frame due at this time; uploads only when it changes. */
    void tick(long timeMs) {
        show(frames.frameAt(timeMs));
    }

    private void show(int frame) {
        if (frame == shown) return;
        shown = frame;
        int s = EmoteFrames.SIZE;
        bind();
        // level, x, y, skip pixels, skip rows, width, height, blur, clamp, mipmap, close
        strip.upload(0, 0, 0, 0, frame * s, s, s, true, true, false, false);
    }

    @Override
    public void load(ResourceManager manager) {
        // Nothing to load: the pixels came from Discord.
    }

    @Override
    public void close() {
        strip.close();
        releaseId();
    }
}
