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
