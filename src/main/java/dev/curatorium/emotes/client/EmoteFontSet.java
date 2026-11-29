package dev.curatorium.emotes.client;

import com.mojang.blaze3d.font.GlyphInfo;
import com.mojang.blaze3d.font.SheetGlyphInfo;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.curatorium.emotes.CuratoriumEmotes;
import dev.curatorium.emotes.net.Emote;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import net.minecraft.client.gui.font.FontSet;
import net.minecraft.client.gui.font.GlyphRenderTypes;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import net.minecraft.client.gui.font.glyphs.EmptyGlyph;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

/**
 * The emote font ({@code creatorium_emotes:emoji}). Each emote's private-use character is one
 * glyph drawn from that emote's own texture, so animating it is just changing the texture.
 * Added to the game's fonts by {@code FontManagerMixin} after every resource reload.
 */
public final class EmoteFontSet extends FontSet {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(CuratoriumEmotes.MOD_ID, "emoji");

    /** Drawn 9 pixels square, from one pixel above the top of capitals to the bottom of descenders. */
    private static final float LEFT = 0, RIGHT = 9, TOP = -1, BOTTOM = 8;
    private static final float ADVANCE = 10;

    private static final GlyphInfo INFO = new GlyphInfo() {
        @Override
        public float getAdvance() {
            return ADVANCE;
        }

        @Override
        public float getBoldOffset() {
            return 0;
        }

        @Override
        public float getShadowOffset() {
            return 0;
        }

        @Override
        public BakedGlyph bake(Function<SheetGlyphInfo, BakedGlyph> stitcher) {
            return EmptyGlyph.INSTANCE;
        }
    };

    private static final Map<Long, BakedGlyph> baked = new ConcurrentHashMap<>();

    public EmoteFontSet(TextureManager textures) {
        super(textures, ID);
        // No providers: anything that isn't an emote is the missing glyph.
        reload(List.of(), Set.of());
    }

    @Override
    public GlyphInfo getGlyphInfo(int codepoint, boolean filterFishy) {
        return EmoteRegistry.byCodepoint(codepoint) != null ? INFO : super.getGlyphInfo(codepoint, filterFishy);
    }

    @Override
    public BakedGlyph getGlyph(int codepoint) {
        Emote e = EmoteRegistry.byCodepoint(codepoint);
        if (e == null) return super.getGlyph(codepoint);
        // Space for it is kept from the start, so text doesn't shift when the image arrives.
        if (!EmoteImages.ready(e.id())) {
            // Default emojis are fetched the first time they're on screen, not all 3,800 up front.
            if (e.isDefault()) EmoteImages.request(List.of(e));
            return EmptyGlyph.INSTANCE;
        }
        EmoteImages.drawn(e.id());
        return baked.computeIfAbsent(e.id(), id -> new Glyph(GlyphRenderTypes.createForColorTexture(EmoteImages.location(id))));
    }

    /** A full-colour glyph that skips the text shadow: a dark copy under an emote looks muddy. */
    private static final class Glyph extends BakedGlyph {
        Glyph(GlyphRenderTypes types) {
            super(types, 0, 1, 0, 1, LEFT, RIGHT, TOP, BOTTOM);
        }

        @Override
        public void render(boolean italic, float x, float y, Matrix4f pose, VertexConsumer buffer, float r, float g, float b, float a, int light) {
            // Emotes are always styled white, so only the shadow pass (colour x 0.25) is this dark.
            if (r < 0.3f && g < 0.3f && b < 0.3f) return;
            super.render(false, x, y, pose, buffer, 1, 1, 1, a, light);
        }
    }
}
