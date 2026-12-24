package br.aldoria.forge;

import br.aldoria.core.PlayerProfile;
import br.aldoria.core.Power;
import br.aldoria.core.Race;
import br.aldoria.core.Stat;
import br.aldoria.forge.net.Network;
import br.aldoria.forge.net.SyncPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Ações validadas no servidor, usadas pelos comandos e pelo menu. */
public final class Actions {
    public record Result(boolean success, Component message) {}

    public static Result choose(ServerPlayer player, Race race) {
        PlayerProfile p = profile(player);
        if (!p.chooseRace(race)) return fail("aldoria.race.already");
        RaceEffects.applyAttributes(player, p);
        player.setHealth(player.getMaxHealth());
        sync(player, p);
        return ok("aldoria.race.chosen", Component.translatable("aldoria.race." + race.id));
    }

    public static Result chooseClass(ServerPlayer player, br.aldoria.core.PlayerClass chosen) {
        PlayerProfile p = profile(player);
        if (!p.chooseClass(chosen)) return fail("aldoria.class.fail", br.aldoria.core.PlayerClass.LEVEL);
        RaceEffects.applyAttributes(player, p);
        sync(player, p);
        return ok("aldoria.class.chosen", Component.translatable("aldoria.class." + chosen.id));
    }

    public static Result spend(ServerPlayer player, Stat stat, int points) {
        PlayerProfile p = profile(player);
        if (!p.spend(stat, points)) return fail("aldoria.stat.fail");
        RaceEffects.applyAttributes(player, p);
        sync(player, p);
        return ok("aldoria.stat.ok", Component.translatable("aldoria.stat." + stat.id), p.stat(stat), p.freePoints());
    }

    public static Result power(ServerPlayer player, int slot) {
        if (!player.isAlive() || player.isSpectator()) return fail("aldoria.ability.blocked");
        PlayerProfile p = profile(player);
        long now = now(player);
        return switch (p.usePower(slot, now)) {
            case OK -> {
                Power power = Power.of(p.race(), slot);
                Powers.cast(player, p, power);
                sync(player, p);
                yield ok("aldoria.ability.ok", Component.translatable("aldoria.power." + power.id));
            }
            case NO_RACE -> fail("aldoria.race.none");
            case LOCKED -> fail("aldoria.power.locked");
            case NO_ENERGY -> fail("aldoria.ability.energy");
            case COOLDOWN -> fail("aldoria.ability.cooldown", (p.readyAt(slot) - now + 19) / 20);
        };
    }

    public static Result evolve(ServerPlayer player, int slot) {
        PlayerProfile p = profile(player);
        if (!p.evolve(slot)) return fail("aldoria.evolve.fail");
        sync(player, p);
        return ok("aldoria.evolve.ok", Component.translatable("aldoria.power." + Power.of(p.race(), slot).id), p.rank(slot));
    }

    public static Result awaken(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator()) return fail("aldoria.ability.blocked");
        PlayerProfile p = profile(player);
        if (!p.toggleAwakening()) return fail("aldoria.awaken.fail", PlayerProfile.AWAKEN_LEVEL);
        RaceEffects.applyAttributes(player, p);
        if (p.awakened()) {
            Powers.awakenBurst(player, p);
            Quests.award(player, "despertar");
        }
        sync(player, p);
        return ok(p.awakened() ? "aldoria.awaken.on" : "aldoria.awaken.off");
    }

    public static Result dodge(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator() || player.isPassenger()) return fail("aldoria.ability.blocked");
        PlayerProfile p = profile(player);
        if (!p.dodge(now(player))) return fail("aldoria.dodge.fail");
        Powers.dodge(player, p);
        sync(player, p);
        return ok("aldoria.dodge.ok");
    }

    public static void sync(ServerPlayer player, PlayerProfile p) {
        long[] left = p.readyAtCopy();
        for (int i = 0; i < left.length; i++) left[i] = Math.max(0, left[i] - now(player));
        Network.send(player, new SyncPacket(ProfileProvider.save(p), left, p.awakened()));
    }

    static PlayerProfile profile(ServerPlayer player) {
        return player.getCapability(ProfileProvider.PROFILE)
                .orElseThrow(() -> new IllegalStateException("perfil ausente"));
    }

    // tempo do mundo principal: igual em todas as dimensões
    private static long now(ServerPlayer player) {
        return player.server.overworld().getGameTime();
    }

    private static Result ok(String key, Object... args) {
        return new Result(true, Component.translatable(key, args));
    }

    private static Result fail(String key, Object... args) {
        return new Result(false, Component.translatable(key, args));
    }
}
