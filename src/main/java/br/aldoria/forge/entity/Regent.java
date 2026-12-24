package br.aldoria.forge.entity;

import br.aldoria.forge.combat.Combat;
import br.aldoria.forge.combat.Scheduler;
import br.aldoria.forge.net.EffectPacket;
import br.aldoria.forge.registry.ModContent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Chefe de três fases: golpe no chão, invocação e chuva sombria. */
public class Regent extends Shade {
    private final ServerBossEvent bar = new ServerBossEvent(Component.translatable("entity.aldoria.regente"),
            BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_6);
    private int phase = 1, timer;

    public Regent(EntityType<? extends Regent> type, Level level) {
        super(type, level);
        xpReward = 500;
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return Shade.attributes().add(Attributes.MAX_HEALTH, 600).add(Attributes.ATTACK_DAMAGE, 11)
                .add(Attributes.MOVEMENT_SPEED, 0.26).add(Attributes.ARMOR, 8)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, 48);
    }

    public int phase() {
        return phase;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bar.removePlayer(player);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        float life = getHealth() / getMaxHealth();
        bar.setProgress(life);
        int now = life > 0.66f ? 1 : life > 0.33f ? 2 : 3;
        if (now > phase) enter(now);
        if (tickCount % 20 == 0) Combat.effect(this, EffectPacket.AURA, color(), position(), Vec3.ZERO, 2, 24);
        if (getTarget() == null || ++timer < (phase == 3 ? 60 : 100)) return;
        timer = 0;
        switch (random.nextInt(phase)) {
            case 0 -> slam();
            case 1 -> summon();
            default -> darkRain();
        }
    }

    private int color() {
        return phase == 1 ? 0x8A5CFF : phase == 2 ? 0xD048C0 : 0xFF3B4E;
    }

    private void enter(int next) {
        phase = next;
        timer = 0;
        cast(30);
        var speed = getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.setBaseValue(next == 2 ? 0.29 : 0.34);
        Combat.effect(this, EffectPacket.RING, color(), position().add(0, 0.2, 0), Vec3.ZERO, 10, 24);
        Combat.effect(this, EffectPacket.PILLAR, color(), position(), Vec3.ZERO, 2.5f, 30);
        Combat.sound(this, SoundEvents.RAVAGER_ROAR, next == 3 ? 0.6f : 0.8f);
        if (next == 2) summon();
    }

    private void slam() {
        cast(26);
        Combat.effect(this, EffectPacket.RING, color(), position().add(0, 0.1, 0), Vec3.ZERO, 7, 20);
        Scheduler.later(20, () -> {
            if (!isAlive()) return;
            for (Player p : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(6, 1, 6))) {
                if (p.onGround() && p.hurt(damageSources().mobAttack(this), 10)) {
                    p.push(0, 0.8, 0);
                    p.hurtMarked = true;
                }
            }
            Combat.effect(this, EffectPacket.DOME, color(), position(), Vec3.ZERO, 6, 12);
            Combat.sound(this, SoundEvents.GENERIC_EXPLODE, 0.6f);
        });
    }

    private void summon() {
        if (!(level() instanceof ServerLevel server)
                || server.getEntitiesOfClass(Shade.class, new AABB(blockPosition()).inflate(20)).size() > 5) return;
        for (int i = -1; i <= 1; i += 2) {
            var type = i < 0 ? ModContent.SHADE.get() : ModContent.ACOLYTE.get();
            var minion = type.spawn(server, blockPosition().offset(i * 3, 0, 0), MobSpawnType.MOB_SUMMONED);
            if (minion != null) Combat.effect(this, EffectPacket.PILLAR, color(), minion.position(), Vec3.ZERO, 1, 20);
        }
    }

    private void darkRain() {
        cast(30);
        for (Player p : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(24))) {
            Vec3 spot = p.position();
            Combat.effect(this, EffectPacket.RING, color(), spot.add(0, 0.1, 0), Vec3.ZERO, 3, 24);
            Scheduler.later(16, () -> Combat.effect(this, EffectPacket.METEOR, color(), spot,
                    new Vec3(0, 12, 0), 0.8f, 8));
            Scheduler.later(24, () -> {
                if (!isAlive()) return;
                for (Player hit : level().getEntitiesOfClass(Player.class, new AABB(spot, spot).inflate(2.5))) {
                    hit.hurt(damageSources().indirectMagic(this, this), 12);
                }
                Combat.effect(this, EffectPacket.DOME, color(), spot, Vec3.ZERO, 2.5f, 8);
            });
        }
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        spawnAtLocation(new ItemStack(ModContent.FRAGMENT.get(), 3 + random.nextInt(3)));
    }
}
