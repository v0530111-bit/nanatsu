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

/** Arco que dispara luz; agachado, chama uma chuva de flechas. */
public final class DawnBow extends SwordItem implements AldoriaWeapon {
    public DawnBow(Properties properties) {
        super(Tiers.IRON, 0, -2.4f, properties);
    }

    @Override
    public int slashColor() {
        return 0xFFE08A;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (!user.isShiftKeyDown()) {
            user.startUsingItem(hand);
            return InteractionResultHolder.consume(stack);
        }
        if (!(user instanceof ServerPlayer player)) return InteractionResultHolder.success(stack);
        PlayerProfile profile = Arsenal.use(player, "arco_chuva", 40, 200);
        if (profile == null) return InteractionResultHolder.fail(stack);
        float scale = (float) profile.weaponScale();
        Vec3 aim = Combat.aim(player, 26);
        Combat.effect(player, EffectPacket.RING, slashColor(), aim.add(0, 0.1, 0), Vec3.ZERO, 4.5f, 40);
        for (int i = 0; i < 14; i++) {
            double a = i * 2.4, r = 0.3 * i;
            Vec3 hit = aim.add(Math.cos(a) * r, 0, Math.sin(a) * r);
            Scheduler.later(1 + i * 2, () -> Combat.effect(player, EffectPacket.METEOR, slashColor(), hit,
                    new Vec3(0.6, 11, 0.3), 0.35f, 8));
            Scheduler.later(9 + i * 2, () -> {
                for (LivingEntity e : Combat.enemies(player,
                        new net.minecraft.world.phys.AABB(hit, hit).inflate(1.8))) {
                    Combat.hit(player, e, 4 * scale);
                }
                Combat.effect(player, EffectPacket.DOME, slashColor(), hit, Vec3.ZERO, 1.2f, 6);
            });
        }
        Combat.sound(player, SoundEvents.ARROW_SHOOT, 0.7f);
        Combat.animate(player, "raise", 16);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 72000;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity user, int timeLeft) {
        float charge = Math.min(1f, (getUseDuration(stack) - timeLeft) / 20f);
        if (!(user instanceof ServerPlayer player) || charge < 0.3f) return;
        PlayerProfile profile = Arsenal.use(player, "arco_flecha", 12, 16);
        if (profile == null) return;
        Vec3 from = player.getEyePosition().add(0, -0.15, 0);
        Vec3 to = Combat.aim(player, 32);
        for (LivingEntity e : Combat.line(player, from, to, 0.5)) {
            Combat.hit(player, e, (float) (13 * charge * profile.weaponScale()));
        }
        Combat.effect(player, EffectPacket.BEAM, slashColor(), from, to.subtract(from), 0.06f + 0.14f * charge, 9);
        Combat.effect(player, EffectPacket.DOME, slashColor(), to, Vec3.ZERO, 1.2f * charge, 8);
        Combat.sound(player, SoundEvents.ARROW_SHOOT, 1.3f);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("aldoria.weapon.arco.a").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("aldoria.weapon.arco.b").withStyle(ChatFormatting.DARK_PURPLE));
    }

    @Override
    public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        consumer.accept(br.aldoria.forge.client.Animations.ITEM_POSES);
    }
}
