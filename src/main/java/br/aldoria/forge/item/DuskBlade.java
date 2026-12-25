package br.aldoria.forge.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/** Lâmina de defesa: segure para bloquear; no tempo certo, apara. */
public final class DuskBlade extends SwordItem implements AldoriaWeapon {
    public DuskBlade(Properties properties) {
        super(Tiers.DIAMOND, 4, -2.2f, properties);
    }

    @Override
    public int slashColor() {
        return 0xFF9A50;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player.isShiftKeyDown()) {
            ItemStack stack = player.getItemInHand(hand);
            if (!(player instanceof net.minecraft.server.level.ServerPlayer server)) {
                return InteractionResultHolder.success(stack);
            }
            var profile = Arsenal.use(server, "lamina_onda", 25, 100);
            if (profile == null) return InteractionResultHolder.fail(stack);
            var look = server.getLookAngle();
            var from = server.getEyePosition().add(0, -0.4, 0);
            var to = from.add(look.scale(14));
            for (var e : br.aldoria.forge.combat.Combat.line(server, from, to, 1.2)) {
                br.aldoria.forge.combat.Combat.hit(server, e, (float) (11 * profile.weaponScale()));
            }
            br.aldoria.forge.combat.Combat.effect(server, br.aldoria.forge.net.EffectPacket.SLASH, slashColor(),
                    from.add(look), look.scale(13), 2.4f, 14);
            br.aldoria.forge.combat.Combat.effect(server, br.aldoria.forge.net.EffectPacket.SLASH, 0xFFFFFF,
                    from.add(look), look.scale(12), 1.5f, 14);
            br.aldoria.forge.combat.Combat.sound(server, net.minecraft.sounds.SoundEvents.PLAYER_ATTACK_SWEEP, 0.8f);
            br.aldoria.forge.combat.Combat.animate(server, "cast", 10);
            return InteractionResultHolder.consume(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 72000;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BLOCK;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("aldoria.weapon.lamina.a").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("aldoria.weapon.lamina.b").withStyle(ChatFormatting.DARK_PURPLE));
    }

    @Override
    public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        consumer.accept(br.aldoria.forge.client.Animations.ITEM_POSES);
    }
}
