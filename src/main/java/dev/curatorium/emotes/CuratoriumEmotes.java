package dev.curatorium.emotes;

import dev.curatorium.emotes.client.EmotesClient;
import dev.curatorium.emotes.net.EmoteListPayload;
import dev.curatorium.emotes.server.EmoteSync;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Creatorium Emotes: the Curatorium Discord server's custom emojis in Minecraft chat.
 *
 * <p>Server side (with Curatorium Essentials): sends the emoji list that Essentials' bot keeps
 * to every player who has this mod. Client side: downloads the images from Discord, and turns
 * {@code :name:} in chat into the emoji, animated where Discord's is.
 *
 * <p>The network channel is optional both ways, so players without the mod, or this mod on a
 * server without it, join as normal and simply see {@code :name:}.
 */
@Mod(CuratoriumEmotes.MOD_ID)
public final class CuratoriumEmotes {
    public static final String MOD_ID = "creatorium_emotes";
    public static final Logger LOG = LoggerFactory.getLogger("Creatorium Emotes");

    public CuratoriumEmotes(IEventBus modBus, ModContainer container, Dist dist) {
        modBus.addListener(RegisterPayloadHandlersEvent.class, e -> e.registrar("1").optional()
                .playToClient(EmoteListPayload.TYPE, EmoteListPayload.CODEC, (payload, ctx) -> ctx.enqueueWork(() -> EmoteListPayload.handleOnClient(payload))));
        if (ModList.get().isLoaded("curatorium_essentials")) EmoteSync.init(NeoForge.EVENT_BUS);
        if (dist.isClient()) EmotesClient.init(modBus, container);
    }
}
