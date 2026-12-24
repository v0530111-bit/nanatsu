package br.aldoria.forge.net;

import br.aldoria.core.Race;
import br.aldoria.core.Stat;
import br.aldoria.forge.Actions;
import br.aldoria.forge.Quests;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/** Pedido do cliente. O servidor valida tudo. */
public record ActionPacket(Kind kind, int index, int amount) {
    public enum Kind { CHOOSE_RACE, SPEND, POWER, EVOLVE, AWAKEN, DODGE, ACCEPT_QUEST, TURN_IN, CHOOSE_CLASS }

    public static ActionPacket race(Race race) { return new ActionPacket(Kind.CHOOSE_RACE, race.ordinal(), 0); }
    public static ActionPacket spend(Stat stat, int points) { return new ActionPacket(Kind.SPEND, stat.ordinal(), points); }
    public static ActionPacket power(int slot) { return new ActionPacket(Kind.POWER, slot, 0); }
    public static ActionPacket evolve(int slot) { return new ActionPacket(Kind.EVOLVE, slot, 0); }
    public static ActionPacket awaken() { return new ActionPacket(Kind.AWAKEN, 0, 0); }
    public static ActionPacket accept(int heroEntity) { return new ActionPacket(Kind.ACCEPT_QUEST, heroEntity, 0); }
    public static ActionPacket turnIn(int heroEntity) { return new ActionPacket(Kind.TURN_IN, heroEntity, 0); }
    public static ActionPacket playerClass(br.aldoria.core.PlayerClass c) {
        return new ActionPacket(Kind.CHOOSE_CLASS, c.ordinal(), 0);
    }
    public static ActionPacket dodge() { return new ActionPacket(Kind.DODGE, 0, 0); }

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
            if (kind == Kind.ACCEPT_QUEST || kind == Kind.TURN_IN) {
                Quests.interact(player, index, kind == Kind.TURN_IN);
                return;
            }
            Actions.Result result = switch (kind) {
                case CHOOSE_RACE -> index >= 0 && index < Race.values().length
                        ? Actions.choose(player, Race.values()[index]) : null;
                case SPEND -> index >= 0 && index < Stat.values().length
                        ? Actions.spend(player, Stat.values()[index], amount) : null;
                case POWER -> Actions.power(player, index);
                case EVOLVE -> Actions.evolve(player, index);
                case AWAKEN -> Actions.awaken(player);
                case DODGE -> Actions.dodge(player);
                case CHOOSE_CLASS -> index >= 0 && index < br.aldoria.core.PlayerClass.values().length
                        ? Actions.chooseClass(player, br.aldoria.core.PlayerClass.values()[index]) : null;
                default -> null;
            };
            if (result != null) player.displayClientMessage(result.message(), true);
        });
        ctx.setPacketHandled(true);
    }
}
