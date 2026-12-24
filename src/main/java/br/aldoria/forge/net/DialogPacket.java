package br.aldoria.forge.net;

import br.aldoria.forge.client.DialogScreen;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

/** Abre a conversa com um herói. */
public record DialogPacket(int entityId) {
    void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(entityId);
    }

    static DialogPacket decode(FriendlyByteBuf buf) {
        return new DialogPacket(buf.readVarInt());
    }

    void handle(Supplier<NetworkEvent.Context> context) {
        NetworkEvent.Context ctx = context.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> DialogScreen.open(entityId)));
        ctx.setPacketHandled(true);
    }
}
