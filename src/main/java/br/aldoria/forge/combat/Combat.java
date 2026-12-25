package br.aldoria.forge.combat;

import br.aldoria.core.PlayerProfile;
import br.aldoria.forge.ProfileProvider;
import br.aldoria.forge.net.EffectPacket;
import br.aldoria.forge.net.Network;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Utilidades de combate usadas por armas e chefes. */
public final class Combat {
    public static List<LivingEntity> enemies(ServerPlayer player, AABB box) {
        return player.level().getEntitiesOfClass(LivingEntity.class, box, e -> e != player && e.isAlive()
                && !(e instanceof ArmorStand) && !player.isAlliedTo(e)
                && !(e instanceof OwnableEntity o && player.getUUID().equals(o.getOwnerUUID())));
    }

    /** Cobra energia e avisa o jogador se não puder. @return o perfil, ou null */
    public static PlayerProfile pay(ServerPlayer player, int cost) {
        PlayerProfile p = player.getCapability(ProfileProvider.PROFILE).orElse(null);
        if (p == null) return null;
        if (!p.spendEnergy(cost)) {
            player.displayClientMessage(Component.translatable(
                    p.race() == null ? "aldoria.race.none" : "aldoria.ability.energy"), true);
            return null;
        }
        br.aldoria.forge.Actions.sync(player, p);
        return p;
    }

    /** Dano de habilidade: ignora o intervalo entre golpes, para acertos múltiplos contarem. */
    public static boolean hit(ServerPlayer player, LivingEntity target, float amount) {
        target.invulnerableTime = 0;
        return target.hurt(player.damageSources().indirectMagic(player, player), amount);
    }

    /** Ponto que o jogador está mirando (bloco ou alcance máximo). */
    public static Vec3 aim(ServerPlayer player, double range) {
        return player.pick(range, 0, false).getLocation();
    }

    /** Inimigos atravessados pelo segmento. */
    public static List<LivingEntity> line(ServerPlayer player, Vec3 from, Vec3 to, double width) {
        List<LivingEntity> found = enemies(player, new AABB(from, to).inflate(width + 1));
        found.removeIf(e -> {
            AABB box = e.getBoundingBox().inflate(width);
            return !box.contains(from) && box.clip(from, to).isEmpty();
        });
        return found;
    }

    /** Direção horizontal do olhar. */
    public static Vec3 forward(ServerPlayer player) {
        double yaw = Math.toRadians(player.getYRot());
        return new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
    }

    public static void heal(ServerPlayer player, double radius, float amount) {
        for (ServerPlayer ally : player.serverLevel().getEntitiesOfClass(ServerPlayer.class,
                player.getBoundingBox().inflate(radius), p -> p == player || player.isAlliedTo(p))) {
            ally.heal(amount);
        }
    }

    /** Efeito visível para todos que veem a entidade. */
    public static void effect(Entity source, int shape, int color, Vec3 at, Vec3 dir, float size, int ticks) {
        int follow = shape == EffectPacket.AURA || shape == EffectPacket.ORBIT ? source.getId() : -1;
        Network.around(source, new EffectPacket(shape, color, at, dir, size, ticks, follow, ""));
    }

    /** Animação de combate: "cast", "raise" ou "slam". */
    public static void animate(Entity source, String type, int ticks) {
        Network.around(source, new EffectPacket(EffectPacket.ANIM, 0, Vec3.ZERO, Vec3.ZERO, 0, ticks,
                source.getId(), type));
    }

    public static void sound(Entity source, SoundEvent sound, float pitch) {
        source.level().playSound(null, source.blockPosition(), sound, SoundSource.PLAYERS, 0.8f, pitch);
    }
}
