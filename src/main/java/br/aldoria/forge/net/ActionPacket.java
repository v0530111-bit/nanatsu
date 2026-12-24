package br.aldoria.forge.net;

import br.aldoria.core.Race;
import br.aldoria.core.Stat;
import br.aldoria.forge.Actions;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/** Pedido do cliente. O servidor valida tudo. */
public record ActionPacket(Kind kind, int index, int amount) {
    public enum Kind { CHOOSE_RACE, SPEND, ABILITY }

    public static ActionPacket race(Race race) { return new ActionPacket(Kind.CHOOSE_RACE, race.ordinal(), 0); }
    public static ActionPacket spend(Stat stat, int points) { return new ActionPacket(Kind.SPEND, stat.ordinal(), points); }
    public static ActionPacket ability() { return new ActionPacket(Kind.ABILITY, 0, 0); }

    void encode(FriendlyByteBuf buf) {
        buf.writeEnum(kind);
        buf.writeVarInt(index);
        buf.writeVarInt(amount);
    }

    static ActionPacket decode(FriendlyByteBuf buf) {
        return new ActionPacket(buf.readEnum(Kind.class), buf.readVarInt(), buf.readVarInt());
    }

    void handle(Supplier<NetworkEvent.Context> context) {
        NetworkEvent.Context ctx = context.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player == null) return;
            Actions.Result result = switch (kind) {
                case CHOOSE_RACE -> index >= 0 && index < Race.values().length
                        ? Actions.choose(player, Race.values()[index]) : null;
                case SPEND -> index >= 0 && index < Stat.values().length
                        ? Actions.spend(player, Stat.values()[index], amount) : null;
                case ABILITY -> Actions.ability(player);
            };
            if (result != null) player.displayClientMessage(result.message(), true);
        });
        ctx.setPacketHandled(true);
    }
}
