package br.aldoria.forge.item;

import br.aldoria.forge.Travel;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Chave de um reino: usa para ir, usa de novo para voltar. */
public final class RealmKey extends Item {
    private final String place;

    public RealmKey(String place, Properties properties) {
        super(properties);
        this.place = place;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (user instanceof ServerPlayer player) {
            player.getCooldowns().addCooldown(this, 100);
            Travel.to(player, level.dimension() == Travel.key(place) ? "mundo" : place);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("aldoria.key.help").withStyle(ChatFormatting.GRAY));
    }
}
