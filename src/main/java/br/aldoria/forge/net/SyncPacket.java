package br.aldoria.forge.net;

import br.aldoria.forge.client.ClientProfile;
import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

/** Cópia do perfil enviada ao cliente. */
public record SyncPacket(CompoundTag profile, long[] cooldownLeft, boolean awakened) {
    void encode(FriendlyByteBuf buf) {
        buf.writeNbt(profile);
        buf.writeLongArray(cooldownLeft);
        buf.writeBoolean(awakened);
    }

    static SyncPacket decode(FriendlyByteBuf buf) {
        return new SyncPacket(buf.readNbt(), buf.readLongArray(), buf.readBoolean());
    }

    void handle(Supplier<NetworkEvent.Context> context) {
        NetworkEvent.Context ctx = context.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientProfile.accept(profile, cooldownLeft, awakened)));
        ctx.setPacketHandled(true);
    }
}
