package dev.curatorium.emotes.mixin;

import dev.curatorium.emotes.client.EmoteText;
import dev.curatorium.emotes.client.EmotesConfig;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Emotes in tab-list names (for example a LuckPerms prefix the server puts there). */
@Mixin(PlayerTabOverlay.class)
abstract class PlayerTabOverlayMixin {
    @Inject(method = "getNameForDisplay", at = @At("RETURN"), cancellable = true)
    private void curatorium_emotes$emotesInName(PlayerInfo info, CallbackInfoReturnable<Component> cir) {
        if (EmotesConfig.TAB_LIST.get()) cir.setReturnValue(EmoteText.apply(cir.getReturnValue()));
    }
}
