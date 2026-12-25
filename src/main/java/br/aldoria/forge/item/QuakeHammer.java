package br.aldoria.forge.item;

import br.aldoria.core.PlayerProfile;
import br.aldoria.forge.combat.Combat;
import br.aldoria.forge.net.EffectPacket;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Martelo de golpe carregado. */
public final class QuakeHammer extends SwordItem implements AldoriaWeapon {
    public QuakeHammer(Properties properties) {
        super(Tiers.DIAMOND, 7, -3.2f, properties);
    }

    @Override
    public int slashColor() {
        return 0xE0A050;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player user, InteractionHand hand) {
        if (user.isShiftKeyDown()) {
            ItemStack stack = user.getItemInHand(hand);
            if (!(user instanceof ServerPlayer player)) return InteractionResultHolder.success(stack);
            PlayerProfile profile = Arsenal.use(player, "martelo_fissura", 35, 160);
            if (profile == null) return InteractionResultHolder.fail(stack);
            float scale = (float) profile.weaponScale();
            Vec3 dir = Combat.forward(player);
            Vec3 origin = player.position();
            java.util.Set<LivingEntity> struck = new java.util.HashSet<>();
            for (int i = 1; i <= 7; i++) {
                Vec3 at = origin.add(dir.scale(i * 2));
                br.aldoria.forge.combat.Scheduler.later(i * 2, () -> {
                    for (LivingEntity e : Combat.enemies(player,
                            new net.minecraft.world.phys.AABB(at, at).inflate(1.6, 2, 1.6))) {
                        if (!struck.add(e)) continue;
                        Combat.hit(player, e, 12 * scale);
                        e.push(0, 0.8, 0);
                        e.hurtMarked = true;
                    }
                    Combat.effect(player, EffectPacket.PILLAR, slashColor(), at, Vec3.ZERO, 0.9f, 14);
                    Combat.effect(player, EffectPacket.DOME, 0x8A5A30, at, Vec3.ZERO, 1.4f, 8);
                    player.level().playSound(null, at.x, at.y, at.z, net.minecraft.sounds.SoundEvents.GENERIC_EXPLODE,
                            net.minecraft.sounds.SoundSource.PLAYERS, 0.25f, 0.6f);
                });
            }
            Combat.animate(player, "slam", 16);
            return InteractionResultHolder.consume(stack);
        }
        Player player = user;
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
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
        float charge = Math.min(1f, (getUseDuration(stack) - timeLeft) / 30f);
        if (!(user instanceof ServerPlayer player) || charge < 0.3f) return;
        PlayerProfile profile = Combat.pay(player, 25);
        if (profile == null) return;
        float radius = 3 + 4 * charge;
        for (LivingEntity e : Combat.enemies(player, player.getBoundingBox().inflate(radius, 2, radius))) {
            if (e.hurt(player.damageSources().indirectMagic(player, player),
                    (float) (16 * charge * profile.weaponScale()))) {
                e.push(0, 0.4 + 0.6 * charge, 0);
                e.hurtMarked = true;
            }
        }
        Combat.effect(player, EffectPacket.RING, 0xE0A050, player.position().add(0, 0.15, 0), Vec3.ZERO, radius, 14);
        Combat.sound(player, SoundEvents.GENERIC_EXPLODE, 0.7f);
        Combat.animate(player, "slam", 14);
        player.getCooldowns().addCooldown(this, 60);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("aldoria.weapon.martelo.a").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("aldoria.weapon.martelo.b").withStyle(ChatFormatting.DARK_PURPLE));
    }

    @Override
    public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        consumer.accept(br.aldoria.forge.client.Animations.ITEM_POSES);
    }
}
