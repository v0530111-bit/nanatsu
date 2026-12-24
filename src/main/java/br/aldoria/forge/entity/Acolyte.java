package br.aldoria.forge.entity;

import br.aldoria.forge.combat.Combat;
import br.aldoria.forge.net.EffectPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Atacante à distância: marca o raio antes de disparar, para dar tempo de esquivar. */
public class Acolyte extends Shade {
    private int charge;
    private Vec3 aim = Vec3.ZERO;

    public Acolyte(EntityType<? extends Acolyte> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return Shade.attributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.22);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        LivingEntity target = getTarget();
        if (level().isClientSide || !isAlive() || target == null || distanceTo(target) > 16) {
            charge = 0;
            return;
        }
        charge++;
        if (charge == 45) {
            cast(18);
            aim = target.position().add(0, target.getBbHeight() / 2, 0);
            Combat.effect(this, EffectPacket.RING, 0xFF6A4A, target.position().add(0, 0.1, 0), Vec3.ZERO, 1.2f, 15);
        } else if (charge >= 60) {
            charge = 0;
            Vec3 from = getEyePosition();
            Combat.effect(this, EffectPacket.BEAM, 0xFF6A4A, from, aim.subtract(from), 0.18f, 8);
            Combat.sound(this, SoundEvents.WITHER_SHOOT, 1.6f);
            if (hasLineOfSight(target) && target.getBoundingBox().inflate(0.4).clip(from, aim).isPresent()) {
                target.hurt(damageSources().mobAttack(this), 6);
            }
        }
    }
}
