package dev.curatorium.emotes.net;

import dev.curatorium.emotes.CuratoriumEmotes;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Server to client: every emoji the server offers. Sent on join and whenever the list changes. */
public record EmoteListPayload(List<Emote> emotes) implements CustomPacketPayload {
    public static final int MAX = 4000;
    public static final Type<EmoteListPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CuratoriumEmotes.MOD_ID, "list"));
    public static final StreamCodec<FriendlyByteBuf, EmoteListPayload> CODEC = StreamCodec.of(EmoteListPayload::write, EmoteListPayload::read);

    private static void write(FriendlyByteBuf buf, EmoteListPayload p) {
        List<Emote> list = p.emotes.size() > MAX ? p.emotes.subList(0, MAX) : p.emotes;
        buf.writeVarInt(list.size());
        for (Emote e : list) {
            buf.writeUtf(e.name(), 64);
            buf.writeLong(e.id());
            buf.writeBoolean(e.animated());
        }
    }

    private static EmoteListPayload read(FriendlyByteBuf buf) {
        int n = buf.readVarInt();
        if (n < 0 || n > MAX) throw new IllegalArgumentException("Too many emotes: " + n);
        List<Emote> list = new ArrayList<>(n);
        for (int i = 0; i < n; i++) list.add(new Emote(buf.readUtf(64), buf.readLong(), buf.readBoolean()));
        return new EmoteListPayload(List.copyOf(list));
    }

    /** Runs on the client's main thread. Kept here (not in the client package) so the lambda never loads client classes on a server. */
    public static void handleOnClient(EmoteListPayload p) {
        dev.curatorium.emotes.client.EmoteRegistry.set(p.emotes);
    }

    @Override
    public Type<EmoteListPayload> type() {
        return TYPE;
    }
}
