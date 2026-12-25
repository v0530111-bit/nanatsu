package br.aldoria.forge.item;

import br.aldoria.core.PlayerProfile;
import br.aldoria.forge.combat.Combat;
import br.aldoria.forge.combat.Scheduler;
import br.aldoria.forge.net.EffectPacket;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Foice: giro que rouba vida e vórtice que puxa os inimigos. */
public final class EclipseScythe extends SwordItem implements AldoriaWeapon {
    public EclipseScythe(Properties properties) {
        super(Tiers.NETHERITE, 4, -2.8f, properties);
    }

    @Override
    public int slashColor() {
        return 0xB060FF;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (!(user instanceof ServerPlayer player)) return InteractionResultHolder.success(stack);
        if (player.isShiftKeyDown()) {
            PlayerProfile profile = Arsenal.use(player, "foice_vortice", 45, 240);
            if (profile == null) return InteractionResultHolder.fail(stack);
            float scale = (float) profile.weaponScale();
            Vec3 center = Combat.aim(player, 14);
            for (int i = 0; i < 6; i++) {
                Scheduler.later(1 + i * 5, () -> {
                    Combat.effect(player, EffectPacket.DOME, slashColor(), center, Vec3.ZERO, 3.5f, 6);
                    Combat.effect(player, EffectPacket.RING, 0x40105A, center.add(0, 0.2, 0), Vec3.ZERO, 6, 8);
                    for (LivingEntity e : Combat.enemies(player,
                            new net.minecraft.world.phys.AABB(center, center).inflate(7, 3, 7))) {
                        Vec3 pull = center.subtract(e.position()).scale(0.22);
                        e.push(pull.x, 0.08, pull.z);
                        e.hurtMarked = true;
                    }
                });
            }
            Scheduler.later(34, () -> {
                for (LivingEntity e : Combat.enemies(player,
                        new net.minecraft.world.phys.AABB(center, center).inflate(4, 3, 4))) {
                    Combat.hit(player, e, 14 * scale);
                }
                Combat.effect(player, EffectPacket.PILLAR, slashColor(), center, Vec3.ZERO, 2.5f, 20);
                Combat.sound(player, SoundEvents.GENERIC_EXPLODE, 1.4f);
            });
            Combat.sound(player, SoundEvents.PORTAL_TRIGGER, 1.8f);
            Combat.animate(player, "raise", 24);
            return InteractionResultHolder.consume(stack);
        }
        PlayerProfile profile = Arsenal.use(player, "foice_giro", 25, 60);
        if (profile == null) return InteractionResultHolder.fail(stack);
        for (LivingEntity e : Combat.enemies(player, player.getBoundingBox().inflate(4.5, 1.5, 4.5))) {
            if (Combat.hit(player, e, (float) (10 * profile.weaponScale()))) player.heal(2);
        }
        for (int i = 0; i < 4; i++) {
            double a = Math.PI / 2 * i;
            Combat.effect(player, EffectPacket.SLASH, slashColor(), player.position().add(0, 1, 0),
                    new Vec3(Math.cos(a), 0, Math.sin(a)), 3.2f, 10);
        }
        Combat.effect(player, EffectPacket.RING, slashColor(), player.position().add(0, 0.8, 0), Vec3.ZERO, 5, 10);
        Combat.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.6f);
        Combat.animate(player, "slam", 10);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("aldoria.weapon.foice.a").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("aldoria.weapon.foice.b").withStyle(ChatFormatting.DARK_PURPLE));
    }

    @Override
    public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        consumer.accept(br.aldoria.forge.client.Animations.ITEM_POSES);
    }
}
