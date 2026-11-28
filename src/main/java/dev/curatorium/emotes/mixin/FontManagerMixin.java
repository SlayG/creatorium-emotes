package dev.curatorium.emotes.mixin;

import dev.curatorium.emotes.client.EmoteFontSet;
import java.util.Map;
import net.minecraft.client.gui.font.FontManager;
import net.minecraft.client.gui.font.FontSet;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds the emote font after the game (re)loads its fonts from resource packs. */
@Mixin(FontManager.class)
abstract class FontManagerMixin {
    @Shadow @Final private Map<ResourceLocation, FontSet> fontSets;
    @Shadow @Final private TextureManager textureManager;

    @Inject(method = "apply", at = @At("TAIL"))
    private void curatorium_emotes$addEmoteFont(CallbackInfo ci) {
        fontSets.put(EmoteFontSet.ID, new EmoteFontSet(textureManager));
    }
}
