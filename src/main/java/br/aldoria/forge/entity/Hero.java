package br.aldoria.forge.entity;

import br.aldoria.core.HeroType;
import br.aldoria.forge.combat.Combat;
import br.aldoria.forge.net.EffectPacket;
import br.aldoria.forge.net.Network;
import br.aldoria.forge.registry.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Herói: dá missões, defende o lugar onde mora e tem um golpe próprio. */
public class Hero extends PathfinderMob {
    private static final EntityDataAccessor<Integer> TYPE =
            SynchedEntityData.defineId(Hero.class, EntityDataSerializers.INT);
    private int special;

    public Hero(EntityType<? extends Hero> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 80).add(Attributes.ATTACK_DAMAGE, 7)
                .add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.ARMOR, 8).add(Attributes.FOLLOW_RANGE, 16);
    }

    public static Hero spawn(ServerLevel level, HeroType type, BlockPos pos) {
        Hero hero = ModContent.HERO.get().create(level);
        if (hero == null) return null;
        hero.setHeroType(type);
        hero.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 180, 0);
        hero.restrictTo(pos, 6);
        level.addFreshEntity(hero);
        return hero;
    }

    public HeroType heroType() {
        return HeroType.byIndex(entityData.get(TYPE));
    }

    public void setHeroType(HeroType type) {
        entityData.set(TYPE, type.ordinal());
        setCustomName(Component.translatable("aldoria.hero." + type.id));
        setCustomNameVisible(true);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(TYPE, 0);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("hero", heroType().id);
        if (hasRestriction()) tag.putLong("home", getRestrictCenter().asLong());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        for (HeroType t : HeroType.values()) if (t.id.equals(tag.getString("hero"))) entityData.set(TYPE, t.ordinal());
        if (tag.contains("home")) restrictTo(BlockPos.of(tag.getLong("home")), 6);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, false));
        goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Monster.class, true));
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getEntity() instanceof Player && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        return super.hurt(source, amount);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (player instanceof ServerPlayer server) Network.send(server, new br.aldoria.forge.net.DialogPacket(getId()));
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) return;
        if (tickCount % 100 == 0) heal(4);
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive() || distanceTo(target) > 10 || ++special < 80) return;
        special = 0;
        useSpecial(target);
    }

    private void useSpecial(LivingEntity target) {
        HeroType type = heroType();
        Vec3 from = getEyePosition();
        Vec3 to = target.position().add(0, target.getBbHeight() / 2, 0);
        float damage = 7;
        switch (type) {
            case ISAURA -> target.setSecondsOnFire(5);
            case TOBIAS -> Combat.effect(this, EffectPacket.DOME, type.color, position(), Vec3.ZERO, 5, 12);
            case NAYELI -> {
                Vec3 pull = position().subtract(target.position()).normalize().scale(0.8);
                target.push(pull.x, 0.2, pull.z);
            }
            case BORUN -> target.knockback(2, getX() - target.getX(), getZ() - target.getZ());
            case SEFA -> heal(6);
            case LIRI -> target.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 0), this);
            case VHAROK -> damage = 12;
        }
        Combat.effect(this, EffectPacket.BEAM, type.color, from, to.subtract(from), 0.22f, 10);
        Combat.effect(this, EffectPacket.RING, type.color, target.position().add(0, 0.1, 0), Vec3.ZERO, 2, 12);
        Combat.sound(this, ModContent.SOUND_CAST.get(), 1.2f);
        target.hurt(damageSources().mobAttack(this), damage);
        swing(InteractionHand.MAIN_HAND);
    }
}
