package dev.curatorium.emotes.server;

import dev.curatorium.emotes.CuratoriumEmotes;
import dev.curatorium.emotes.net.Emote;
import dev.curatorium.emotes.net.EmoteListPayload;
import dev.curatorium.essentials.discord.DiscordEmojis;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * Sends Curatorium Essentials' emoji list to players who have this mod. Only loaded when
 * Essentials is installed: this is the one class that refers to it.
 */
public final class EmoteSync {
    private static volatile EmoteListPayload current = new EmoteListPayload(List.of());

    public static void init(IEventBus bus) {
        current = payload(DiscordEmojis.snapshot());
        DiscordEmojis.addListener(list -> {
            current = payload(list);
            var server = ServerLifecycleHooks.getCurrentServer();
            if (server != null) server.getPlayerList().getPlayers().forEach(EmoteSync::send);
        });
        bus.addListener(PlayerEvent.PlayerLoggedInEvent.class, e -> {
            if (e.getEntity() instanceof ServerPlayer p) send(p);
        });
        CuratoriumEmotes.LOG.info("Curatorium Emotes: sending Curatorium Essentials' Discord emojis to players with the mod");
    }

    private static void send(ServerPlayer p) {
        if (p.connection.hasChannel(EmoteListPayload.TYPE.id())) PacketDistributor.sendToPlayer(p, current);
    }

    private static EmoteListPayload payload(List<DiscordEmojis.Emote> list) {
        return new EmoteListPayload(list.stream().map(e -> new Emote(e.name(), e.id(), e.animated())).toList());
    }

    private EmoteSync() {}
}
