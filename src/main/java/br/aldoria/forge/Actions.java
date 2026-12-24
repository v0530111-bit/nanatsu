package br.aldoria.forge;

import br.aldoria.core.PlayerProfile;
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

    public static Result spend(ServerPlayer player, Stat stat, int points) {
        PlayerProfile p = profile(player);
        if (!p.spend(stat, points)) return fail("aldoria.stat.fail");
        RaceEffects.applyAttributes(player, p);
        sync(player, p);
        return ok("aldoria.stat.ok", Component.translatable("aldoria.stat." + stat.id), p.stat(stat), p.freePoints());
    }

    public static Result ability(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator()) return fail("aldoria.ability.blocked");
        PlayerProfile p = profile(player);
        long now = now(player);
        return switch (p.useAbility(now)) {
            case OK -> {
                RaceEffects.ability(player, p.race());
                sync(player, p);
                yield ok("aldoria.ability.ok", (int) p.energy());
            }
            case NO_RACE -> fail("aldoria.race.none");
            case NO_ENERGY -> fail("aldoria.ability.energy");
            case COOLDOWN -> fail("aldoria.ability.cooldown", (p.abilityReadyAt() - now + 19) / 20);
        };
    }

    static void sync(ServerPlayer player, PlayerProfile p) {
        Network.send(player, new SyncPacket(ProfileProvider.save(p), Math.max(0, p.abilityReadyAt() - now(player))));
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
