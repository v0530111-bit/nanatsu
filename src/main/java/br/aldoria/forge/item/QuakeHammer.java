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
public final class QuakeHammer extends SwordItem {
    public QuakeHammer(Properties properties) {
        super(Tiers.DIAMOND, 7, -3.2f, properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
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
        lines.add(Component.translatable("aldoria.hammer.help").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        consumer.accept(br.aldoria.forge.client.Animations.ITEM_POSES);
    }
}
