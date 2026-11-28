package dev.curatorium.emotes.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;

/**
 * Names above heads. Vanilla only shows a player's real name there, so when the server gives a
 * player a tab-list name (Curatorium Essentials puts the nickname, LuckPerms prefix/suffix and
 * AFK there) that is shown instead. Then emotes are swapped in, on players and named mobs alike.
 */
final class Nametags {
    static void onRender(RenderNameTagEvent e) {
        Component content = e.getContent();
        // Leave it alone if another mod already changed it.
        if (EmotesConfig.NAMETAG_TAB_NAME.get() && content == e.getOriginalContent()
                && e.getEntity() instanceof AbstractClientPlayer player) {
            var conn = Minecraft.getInstance().getConnection();
            PlayerInfo info = conn == null ? null : conn.getPlayerInfo(player.getUUID());
            if (info != null && info.getTabListDisplayName() != null) content = info.getTabListDisplayName();
        }
        if (EmotesConfig.NAMETAGS.get()) content = EmoteText.apply(content);
        if (content != e.getContent()) e.setContent(content);
    }

    private Nametags() {}
}
