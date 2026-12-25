package br.aldoria.forge;

import br.aldoria.core.PlayerProfile;
import br.aldoria.core.Power;
import br.aldoria.core.Race;
import br.aldoria.forge.net.EffectPacket;
import br.aldoria.forge.net.Network;
import br.aldoria.forge.registry.ModContent;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Execução dos poderes no servidor. */
final class Powers {
    private static final int[] COLORS = {0xE3A857, 0xB5459E, 0x7FD4F5, 0x7EDB85, 0xC97B4A, 0xE0475B};
    static final Map<UUID, Long> INVULNERABLE_UNTIL = new HashMap<>();

    static void cast(ServerPlayer player, PlayerProfile profile, Power power) {
        double strength = profile.powerStrength(power.slot);
        sound(player, ModContent.SOUND_CAST.get(), 0.9f + 0.1f * power.slot);
        br.aldoria.forge.combat.Combat.animate(player,
                power.kind == Power.Kind.BURST ? "slam" : power.kind == Power.Kind.BEAM || power.kind == Power.Kind.VOLLEY ? "cast" : "raise", 12);
        int color = COLORS[power.race.ordinal()];
        switch (power.kind) {
            case BUFF -> buff(player, power, profile.rank(power.slot), color);
            case BURST -> burst(player, power, (float) strength, color);
            case BEAM -> beam(player, power, (float) strength, color);
            case DASH -> dash(player, power, (float) strength, color);
            case HEAL -> heal(player, power, (float) strength, color);
            case RAIN -> rain(player, power, (float) strength, color);
            case VOLLEY -> volley(player, power, (float) strength, color);
            case FIELD -> field(player, power, (float) strength, color);
            case LEAP -> {
                give(player, MobEffects.LEVITATION, 25 + 4 * profile.rank(power.slot), 3);
                give(player, MobEffects.SLOW_FALLING, 200, 0);
                effect(player, EffectPacket.PILLAR, color, player.position(), Vec3.ZERO, 1.5f, 20);
                sound(player, SoundEvents.AMETHYST_BLOCK_CHIME, 1.4f);
            }
        }
    }

    private static void buff(ServerPlayer player, Power power, int rank, int color) {
        int ticks = 160 + 40 * rank;
        switch (power) {
            case RESOLVE -> {
                give(player, MobEffects.DAMAGE_BOOST, ticks, 0);
                give(player, MobEffects.DAMAGE_RESISTANCE, ticks, 0);
            }
            case STONESKIN -> {
                give(player, MobEffects.DAMAGE_RESISTANCE, ticks, 1);
                give(player, MobEffects.ABSORPTION, ticks, rank);
            }
            default -> {
                give(player, MobEffects.MOVEMENT_SPEED, ticks, 1);
                give(player, MobEffects.REGENERATION, ticks, 1);
            }
        }
        effect(player, EffectPacket.AURA, color, player.position(), Vec3.ZERO, 1.1f, 40);
        sound(player, SoundEvents.BEACON_ACTIVATE, 1.5f);
    }

    private static List<LivingEntity> enemies(ServerPlayer player, AABB box) {
        return player.level().getEntitiesOfClass(LivingEntity.class, box, e -> e != player && e.isAlive()
                && !(e instanceof ArmorStand) && !player.isAlliedTo(e)
                && !(e instanceof OwnableEntity o && player.getUUID().equals(o.getOwnerUUID())));
    }

    private static boolean damage(ServerPlayer player, LivingEntity target, float amount) {
        return target.hurt(player.damageSources().indirectMagic(player, player), amount);
    }

    private static void burst(ServerPlayer player, Power power, float amount, int color) {
        float radius = 6;
        for (LivingEntity target : enemies(player, player.getBoundingBox().inflate(radius, 3, radius))) {
            if (target.distanceTo(player) > radius + 1 || !damage(player, target, amount)) continue;
            switch (power) {
                case DARKPULSE -> target.addEffect(new MobEffectInstance(MobEffects.WITHER, 80, 0), player);
                case LIGHTSEAL -> target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 3), player);
                case QUAKE -> {
                    target.push(0, 0.9, 0);
                    target.hurtMarked = true;
                }
                default -> target.knockback(1.6, player.getX() - target.getX(), player.getZ() - target.getZ());
            }
        }
        effect(player, EffectPacket.RING, color, player.position().add(0, 0.15, 0), Vec3.ZERO, radius, 14);
        effect(player, EffectPacket.DOME, color, player.position(), Vec3.ZERO, radius * 0.7f, 12);
        sound(player, SoundEvents.GENERIC_EXPLODE, power == Power.QUAKE ? 0.6f : 1.3f);
    }

    private static void beam(ServerPlayer player, Power power, float amount, int color) {
        Vec3 start = player.getEyePosition();
        Vec3 end = start.add(player.getLookAngle().scale(18));
        HitResult wall = player.level().clip(new ClipContext(start, end,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 stop = wall.getLocation();
        for (LivingEntity target : enemies(player, new AABB(start, stop).inflate(1.5))) {
            AABB box = target.getBoundingBox().inflate(0.5);
            if (!box.contains(start) && box.clip(start, stop).isEmpty()) continue;
            if (!damage(player, target, amount)) continue;
            switch (power) {
                case THORNS -> target.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 0), player);
                case BOULDER -> target.knockback(2, -player.getLookAngle().x, -player.getLookAngle().z);
                case REDCLAW -> player.heal(amount * 0.4f);
                case DAWNRAY -> target.setSecondsOnFire(4);
                default -> { }
            }
        }
        effect(player, EffectPacket.BEAM, color, start.add(0, -0.25, 0), stop.subtract(start),
                power == Power.BOULDER ? 0.55f : 0.28f, 10);
        sound(player, power == Power.CRESCENT ? SoundEvents.PLAYER_ATTACK_SWEEP : SoundEvents.WITHER_SHOOT, 1.4f);
    }

    /** Vários impactos que caem onde o jogador mira. */
    private static void rain(ServerPlayer player, Power power, float amount, int color) {
        Vec3 aim = br.aldoria.forge.combat.Combat.aim(player, 22);
        var level = player.level();
        int strikes = power == Power.CATACLYSM ? 9 : 6;
        effect(player, EffectPacket.RING, color, aim.add(0, 0.1, 0), Vec3.ZERO, 5, 40);
        for (int i = 0; i < strikes; i++) {
            double a = i * 2.4, r = i == 0 ? 0 : 0.8 + i * 0.45;
            Vec3 hit = aim.add(Math.cos(a) * r, 0, Math.sin(a) * r);
            br.aldoria.forge.combat.Scheduler.later(1 + i * 4, () -> {
                if (gone(player, level)) return;
                effect(player, EffectPacket.METEOR, color, hit, new Vec3(2, 9, 1),
                        power == Power.STEELRAIN ? 0.5f : 1.1f, 9);
            });
            br.aldoria.forge.combat.Scheduler.later(9 + i * 4, () -> {
                if (gone(player, level)) return;
                for (LivingEntity target : enemies(player, new AABB(hit, hit).inflate(2.6))) {
                    br.aldoria.forge.combat.Combat.hit(player, target, amount);
                    if (power == Power.CATACLYSM) target.setSecondsOnFire(4);
                }
                effect(player, EffectPacket.DOME, color, hit, Vec3.ZERO, 2.4f, 8);
                level.playSound(null, hit.x, hit.y, hit.z, ModContent.SOUND_METEOR.get(), SoundSource.PLAYERS, 0.5f,
                        power == Power.STEELRAIN ? 1.6f : 0.8f);
            });
        }
    }

    /** Leque de cinco feixes. */
    private static void volley(ServerPlayer player, Power power, float amount, int color) {
        Vec3 start = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        java.util.Set<LivingEntity> struck = new java.util.HashSet<>();
        for (int i = -2; i <= 2; i++) {
            Vec3 dir = look.yRot((float) Math.toRadians(i * 12));
            Vec3 end = player.level().clip(new ClipContext(start, start.add(dir.scale(15)),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
            struck.addAll(br.aldoria.forge.combat.Combat.line(player, start, end, 0.6));
            effect(player, EffectPacket.BEAM, color, start.add(0, -0.3, 0), end.subtract(start), 0.16f, 12);
        }
        for (LivingEntity target : struck) {
            if (!damage(player, target, amount)) continue;
            switch (power) {
                case PETALS -> target.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 0), player);
                case RIFTS -> target.addEffect(new MobEffectInstance(MobEffects.WITHER, 80, 0), player);
                case BATS -> player.heal(amount * 0.25f);
                default -> target.setSecondsOnFire(3);
            }
        }
        sound(player, SoundEvents.ILLUSIONER_CAST_SPELL, 1.3f);
    }

    /** Área que continua agindo por alguns segundos. */
    private static void field(ServerPlayer player, Power power, float amount, int color) {
        var level = player.level();
        boolean aimed = power == Power.CYCLONE || power == Power.SPLIT;
        Vec3 center = aimed ? br.aldoria.forge.combat.Combat.aim(player, 16) : player.position();
        float radius = 5.5f;
        effect(player, EffectPacket.PILLAR, color, center, Vec3.ZERO, radius * 0.8f, 30);
        effect(player, EffectPacket.DOME, color, center, Vec3.ZERO, radius, 20);
        for (int i = 0; i < 8; i++) {
            br.aldoria.forge.combat.Scheduler.later(1 + i * 15, () -> {
                if (gone(player, level)) return;
                effect(player, EffectPacket.RING, color, center.add(0, 0.15, 0), Vec3.ZERO, radius, 18);
                effect(player, EffectPacket.PILLAR, color, center, Vec3.ZERO, radius, 16);
                AABB area = new AABB(center, center).inflate(radius, 3, radius);
                for (LivingEntity target : enemies(player, area)) {
                    br.aldoria.forge.combat.Combat.hit(player, target, amount);
                    if (power == Power.BLOODMOON) player.heal(1);
                    if (power == Power.SPLIT) {
                        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 3), player);
                    }
                    if (power == Power.CYCLONE) {
                        Vec3 pull = center.subtract(target.position()).scale(0.18);
                        target.push(pull.x, 0.18, pull.z);
                        target.hurtMarked = true;
                    }
                }
                if ((power == Power.BANNER || power == Power.SANCTUM)
                        && player.position().distanceToSqr(center) < radius * radius) {
                    if (power == Power.BANNER) give(player, MobEffects.DAMAGE_BOOST, 40, 0);
                    br.aldoria.forge.combat.Combat.heal(player, radius, power == Power.SANCTUM ? amount * 0.6f : 1);
                }
            });
        }
        sound(player, SoundEvents.BEACON_POWER_SELECT, 1.2f);
    }

    private static boolean gone(ServerPlayer player, net.minecraft.world.level.Level level) {
        return !player.isAlive() || player.hasDisconnected() || player.level() != level;
    }

    private static Vec3 forward(ServerPlayer player) {
        double yaw = Math.toRadians(player.getYRot());
        return new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
    }

    private static void push(ServerPlayer player, Vec3 velocity) {
        player.setDeltaMovement(velocity);
        player.hurtMarked = true;
        player.resetFallDistance();
    }

    private static void dash(ServerPlayer player, Power power, float amount, int color) {
        Vec3 dir = forward(player);
        for (LivingEntity target : enemies(player, player.getBoundingBox().expandTowards(dir.scale(7)).inflate(1))) {
            damage(player, target, amount);
        }
        push(player, dir.scale(1.9).add(0, 0.25, 0));
        invulnerable(player, 12);
        if (power == Power.MIST) give(player, MobEffects.INVISIBILITY, 80, 0);
        effect(player, EffectPacket.BEAM, color, player.position().add(0, 0.9, 0), dir.scale(7), 0.6f, 12);
        sound(player, SoundEvents.ENDERMAN_TELEPORT, 0.8f);
    }

    private static void heal(ServerPlayer player, Power power, float amount, int color) {
        for (ServerPlayer ally : player.serverLevel().getEntitiesOfClass(ServerPlayer.class,
                player.getBoundingBox().inflate(8), p -> p == player || player.isAlliedTo(p))) {
            ally.heal(amount);
            if (power == Power.GARDEN) give(ally, MobEffects.REGENERATION, 160, 1);
            effect(ally, EffectPacket.PILLAR, color, ally.position(), Vec3.ZERO, 1.2f, 24);
        }
        effect(player, EffectPacket.RING, color, player.position().add(0, 0.15, 0), Vec3.ZERO, 8, 20);
        sound(player, SoundEvents.AMETHYST_BLOCK_CHIME, 0.9f);
    }

    static void awakenBurst(ServerPlayer player, PlayerProfile profile) {
        int color = COLORS[profile.race().ordinal()];
        effect(player, EffectPacket.RING, color, player.position().add(0, 0.15, 0), Vec3.ZERO, 7, 18);
        effect(player, EffectPacket.PILLAR, color, player.position(), Vec3.ZERO, 2, 30);
        aura(player, profile.race());
        sound(player, ModContent.SOUND_AWAKEN.get(), 1);
    }

    static void aura(ServerPlayer player, Race race) {
        effect(player, EffectPacket.AURA, COLORS[race.ordinal()], player.position(), Vec3.ZERO, 1, 24);
    }

    static void dodge(ServerPlayer player, PlayerProfile profile) {
        // na direção do movimento atual não é confiável no servidor: usa o olhar
        push(player, forward(player).scale(1.15).add(0, 0.2, 0));
        invulnerable(player, 10);
        effect(player, EffectPacket.RING, COLORS[profile.race().ordinal()], player.position().add(0, 0.1, 0),
                Vec3.ZERO, 1.6f, 8);
        sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1.8f);
    }

    private static void invulnerable(ServerPlayer player, int ticks) {
        INVULNERABLE_UNTIL.put(player.getUUID(), player.level().getGameTime() + ticks);
    }

    private static void effect(ServerPlayer player, int shape, int color, Vec3 at, Vec3 dir, float size, int ticks) {
        int follow = shape == EffectPacket.AURA ? player.getId() : -1;
        Network.broadcast(player, new EffectPacket(shape, color, at, dir, size, ticks, follow, ""));
    }

    private static void sound(ServerPlayer player, SoundEvent sound, float pitch) {
        player.level().playSound(null, player.blockPosition(), sound, SoundSource.PLAYERS, 0.8f, pitch);
    }

    private static void give(ServerPlayer player, MobEffect effect, int ticks, int amplifier) {
        player.addEffect(new MobEffectInstance(effect, ticks, amplifier, true, false, true));
    }
}
