package br.aldoria.forge.net;

import br.aldoria.forge.client.Effects;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

/** Pede ao cliente que desenhe um efeito. */
public record EffectPacket(int shape, int color, Vec3 at, Vec3 dir, float size, int ticks, int follow, String text) {
    public static final int RING = 0, BEAM = 1, DOME = 2, AURA = 3, PILLAR = 4, TEXT = 5, ORBIT = 6, METEOR = 7, ANIM = 8, SLASH = 9;

    void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(shape);
        buf.writeInt(color);
        for (Vec3 v : new Vec3[] {at, dir}) {
            buf.writeDouble(v.x);
            buf.writeDouble(v.y);
            buf.writeDouble(v.z);
        }
        buf.writeFloat(size);
        buf.writeVarInt(ticks);
        buf.writeInt(follow);
        buf.writeUtf(text, 16);
    }

    static EffectPacket decode(FriendlyByteBuf buf) {
        return new EffectPacket(buf.readVarInt(), buf.readInt(),
                new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()),
                new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()),
                buf.readFloat(), buf.readVarInt(), buf.readInt(), buf.readUtf(16));
    }

    void handle(Supplier<NetworkEvent.Context> context) {
        NetworkEvent.Context ctx = context.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> Effects.add(this)));
        ctx.setPacketHandled(true);
    }
}
