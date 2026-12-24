package br.aldoria.forge;

import br.aldoria.core.PlayerProfile;
import br.aldoria.core.Race;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Traduz o perfil em atributos, passivas e habilidades raciais. */
final class RaceEffects {
    private static final UUID HEALTH_ID = UUID.fromString("7b0d2f6e-6c1b-4f0a-9a57-1f2f6f3c9a01");
    private static final UUID DAMAGE_ID = UUID.fromString("7b0d2f6e-6c1b-4f0a-9a57-1f2f6f3c9a02");
    private static final UUID SPEED_ID = UUID.fromString("7b0d2f6e-6c1b-4f0a-9a57-1f2f6f3c9a03");

    static void applyAttributes(ServerPlayer player, PlayerProfile profile) {
        set(player, Attributes.MAX_HEALTH, HEALTH_ID, profile.healthBonusMultiplier());
        set(player, Attributes.ATTACK_DAMAGE, DAMAGE_ID, profile.damageBonusMultiplier());
        set(player, Attributes.MOVEMENT_SPEED, SPEED_ID, profile.speedBonusMultiplier());
        if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
    }

    private static void set(ServerPlayer player, Attribute attribute, UUID id, double multiplier) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) return;
        instance.removeModifier(id);
        if (multiplier != 1) {
            instance.addPermanentModifier(new AttributeModifier(id, "aldoria", multiplier - 1,
                    AttributeModifier.Operation.MULTIPLY_TOTAL));
        }
    }

    /** Chamado uma vez por segundo. */
    static void passive(ServerPlayer player, Race race) {
        ServerLevel level = player.serverLevel();
        BlockPos eyes = BlockPos.containing(player.getX(), player.getEyeY(), player.getZ());
        boolean sun = level.isDay() && level.canSeeSky(eyes) && !level.isRainingAt(eyes);
        boolean night = level.isNight();
        switch (race) {
            case VAMPIRE -> {
                if (sun) give(player, MobEffects.WEAKNESS, 60, 0);
                if (night) give(player, MobEffects.NIGHT_VISION, 260, 0);
            }
            case DEMON -> {
                if (night) give(player, MobEffects.DAMAGE_BOOST, 60, 0);
                if (sun) give(player, MobEffects.DIG_SLOWDOWN, 60, 0);
            }
            case CELESTIAL -> {
                if (sun) give(player, MobEffects.REGENERATION, 60, 0);
                if (night) give(player, MobEffects.WEAKNESS, 60, 0);
            }
            case GIANT -> give(player, MobEffects.DAMAGE_RESISTANCE, 60, 0);
            case HUMAN, FAIRY -> { }   // humano: bônus de XP; fada: imune a queda
        }
    }

    /** Habilidade ativa da raça (custo e recarga já cobrados). */
    static void ability(ServerPlayer player, Race race) {
        switch (race) {
            case HUMAN -> {            // Determinação
                give(player, MobEffects.DAMAGE_BOOST, 200, 0);
                give(player, MobEffects.DAMAGE_RESISTANCE, 200, 0);
            }
            case DEMON -> {            // Pulso sombrio
                for (LivingEntity target : player.level().getEntitiesOfClass(LivingEntity.class,
                        player.getBoundingBox().inflate(5), e -> e != player && !player.isAlliedTo(e))) {
                    if (target.hurt(player.damageSources().indirectMagic(player, player), 8)) {
                        target.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 0), player);
                    }
                }
            }
            case CELESTIAL -> {        // Graça: cura a si e a jogadores próximos
                for (ServerPlayer ally : player.serverLevel().getEntitiesOfClass(ServerPlayer.class,
                        player.getBoundingBox().inflate(8), p -> p == player || player.isAlliedTo(p))) {
                    ally.heal(8);
                }
            }
            case FAIRY -> {            // Voo de pólen
                give(player, MobEffects.LEVITATION, 30, 2);
                give(player, MobEffects.SLOW_FALLING, 200, 0);
            }
            case GIANT -> {            // Tremor
                for (LivingEntity target : player.level().getEntitiesOfClass(LivingEntity.class,
                        player.getBoundingBox().inflate(6, 2, 6),
                        e -> e != player && e.onGround() && !player.isAlliedTo(e))) {
                    if (target.hurt(player.damageSources().playerAttack(player), 6)) {
                        target.push(0, 0.8, 0);
                        target.hurtMarked = true;
                    }
                }
            }
            case VAMPIRE -> {          // Sede
                give(player, MobEffects.MOVEMENT_SPEED, 160, 1);
                give(player, MobEffects.REGENERATION, 160, 1);
            }
        }
    }

    private static void give(ServerPlayer player, MobEffect effect, int ticks, int amplifier) {
        player.addEffect(new MobEffectInstance(effect, ticks, amplifier, true, false, true));
    }
}
