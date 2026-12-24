package br.aldoria.forge.entity;

import br.aldoria.forge.combat.Combat;
import br.aldoria.forge.net.EffectPacket;
import br.aldoria.forge.registry.ModContent;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

/** A lança arremessada: vai, atravessa inimigos e volta. */
public class LanceProjectile extends Entity {
    private ServerPlayer owner;
    private float damage;
    private final Set<Integer> hit = new HashSet<>();

    public LanceProjectile(EntityType<? extends LanceProjectile> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public static void launch(ServerPlayer player, float damage) {
        LanceProjectile lance = new LanceProjectile(ModContent.LANCE.get(), player.level());
        lance.owner = player;
        lance.damage = damage;
        lance.setPos(player.getEyePosition().add(0, -0.3, 0));
        lance.setYRot(player.getYRot());
        lance.setXRot(player.getXRot());
        lance.setDeltaMovement(player.getLookAngle().scale(1.3));
        player.level().addFreshEntity(lance);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (owner == null || !owner.isAlive() || owner.hasDisconnected() || owner.level() != level()
                || tickCount > 60) {
            discard();
            return;
        }
        if (tickCount > 14) {
            Vec3 back = owner.getEyePosition().subtract(position());
            if (back.length() < 1.6) {
                discard();
                return;
            }
            setDeltaMovement(back.normalize().scale(1.5));
            if (tickCount == 15) hit.clear();
        }
        Vec3 from = position();
        setPos(from.add(getDeltaMovement()));
        for (LivingEntity e : Combat.enemies(owner, getBoundingBox().expandTowards(from.subtract(position())).inflate(0.5))) {
            if (hit.add(e.getId())) e.hurt(damageSources().indirectMagic(this, owner), damage);
        }
        Combat.effect(this, EffectPacket.BEAM, 0x7FB8FF, from, position().subtract(from), 0.14f, 6);
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
