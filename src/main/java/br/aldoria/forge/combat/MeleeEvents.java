package br.aldoria.forge.combat;

import br.aldoria.forge.AldoriaMod;
import br.aldoria.forge.item.AldoriaWeapon;
import br.aldoria.forge.item.Arsenal;
import br.aldoria.forge.item.DuskBlade;
import br.aldoria.forge.net.EffectPacket;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Combo de 3 golpes, bloqueio/aparar e proteção da órbita. */
@Mod.EventBusSubscriber(modid = AldoriaMod.MODID)
public final class MeleeEvents {
    private record Combo(int hits, long time) {}
    private static final Map<UUID, Combo> COMBOS = new HashMap<>();
    public static final Map<UUID, Long> ORBIT_UNTIL = new HashMap<>();

    @SubscribeEvent
    public static void hurt(LivingHurtEvent event) {
        // só golpes de verdade: o dano das habilidades não conta para o combo
        if (event.getSource().is(net.minecraft.world.damagesource.DamageTypes.PLAYER_ATTACK)
                && event.getSource().getDirectEntity() instanceof ServerPlayer player) {
            Item item = player.getMainHandItem().getItem();
            if (item instanceof AldoriaWeapon weapon) {
                Combat.effect(player, EffectPacket.SLASH, weapon.slashColor(),
                        player.position().add(Combat.forward(player)).add(0, 1.1, 0),
                        Combat.forward(player).scale(0.7), 1.3f, 6);
                long now = player.level().getGameTime();
                Combo last = COMBOS.get(player.getUUID());
                int hits = last != null && now - last.time <= 30 ? last.hits + 1 : 1;
                if (hits == 3) {
                    event.setAmount(event.getAmount() * 1.6f);
                    Combat.effect(player, EffectPacket.RING, 0xFFE8A0,
                            event.getEntity().position().add(0, 0.8, 0), Vec3.ZERO, 2, 8);
                    hits = 0;
                }
                COMBOS.put(player.getUUID(), new Combo(hits, now));
            }
        }
        if (event.getEntity() instanceof ServerPlayer player
                && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            Long until = ORBIT_UNTIL.get(player.getUUID());
            if (until != null && player.level().getGameTime() < until) event.setAmount(event.getAmount() * 0.7f);
            if (player.isUsingItem() && player.getUseItem().getItem() instanceof DuskBlade) {
                event.setAmount(event.getAmount() * 0.5f);
            }
        }
    }

    /** Levantar a lâmina na hora certa (0,4 s) anula o golpe e atordoa. */
    @SubscribeEvent
    public static void parry(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isUsingItem()
                || !(player.getUseItem().getItem() instanceof DuskBlade)
                || player.getTicksUsingItem() > 8
                || !(event.getSource().getDirectEntity() instanceof LivingEntity attacker)) return;
        event.setCanceled(true);
        attacker.knockback(1.2, player.getX() - attacker.getX(), player.getZ() - attacker.getZ());
        attacker.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 4), player);
        Combat.effect(player, EffectPacket.RING, 0xFFFFFF, player.position().add(0, 1, 0), Vec3.ZERO, 2.5f, 8);
        Combat.sound(player, SoundEvents.ANVIL_PLACE, 1.8f);
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        COMBOS.remove(event.getEntity().getUUID());
        ORBIT_UNTIL.remove(event.getEntity().getUUID());
        Arsenal.forget(event.getEntity().getUUID());
    }
}
