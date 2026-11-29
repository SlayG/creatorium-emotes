package dev.curatorium.emotes.client;

import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Client wiring: chat, leaving a server, animation and the emote picker. */
public final class EmotesClient {
    public static void init(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, EmotesConfig.SPEC);
        IEventBus bus = NeoForge.EVENT_BUS;
        // LOW: after chat filters and other mods have had their say.
        bus.addListener(EventPriority.LOW, ClientChatReceivedEvent.class, e -> {
            if (!AllEmotes.active()) return;
            e.setMessage(AllEmotes.apply(e.getMessage()));
        });
        bus.addListener(EventPriority.LOW, RenderNameTagEvent.class, Nametags::onRender);
        bus.addListener(ClientPlayerNetworkEvent.LoggingOut.class, e -> EmoteRegistry.clear());
        // Default emojis work on any server, so offer their shortcodes from the start.
        bus.addListener(ClientPlayerNetworkEvent.LoggingIn.class, e -> EmoteRegistry.refreshCompletions());
        bus.addListener(RenderFrameEvent.Pre.class, e -> EmoteImages.tick());
        bus.addListener(ScreenEvent.Init.Post.class, EmotePicker::onInit);
        bus.addListener(ScreenEvent.Render.Post.class, EmotePicker::onRender);
        bus.addListener(ScreenEvent.MouseButtonPressed.Pre.class, EmotePicker::onClick);
        bus.addListener(ScreenEvent.MouseScrolled.Pre.class, EmotePicker::onScroll);
    }

    private EmotesClient() {}
}
