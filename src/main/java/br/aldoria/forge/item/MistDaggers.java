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

/** Adagas rápidas: investida cortante e sumiço na névoa. */
public final class MistDaggers extends SwordItem implements AldoriaWeapon {
    public MistDaggers(Properties properties) {
        super(Tiers.DIAMOND, 1, -1.2f, properties);
    }

    @Override
    public int slashColor() {
        return 0xD94F6A;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (!(user instanceof ServerPlayer player)) return InteractionResultHolder.success(stack);
        if (player.isShiftKeyDown()) {
            if (Arsenal.use(player, "adagas_nevoa", 30, 300) == null) return InteractionResultHolder.fail(stack);
            player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 120, 0, true, false, true));
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 120, 2, true, false, true));
            player.serverLevel().sendParticles(ParticleTypes.LARGE_SMOKE, player.getX(), player.getY() + 1,
                    player.getZ(), 60, 0.6, 0.9, 0.6, 0.02);
            Combat.effect(player, EffectPacket.RING, 0x9A6AD0, player.position().add(0, 0.1, 0), Vec3.ZERO, 3, 14);
            Combat.sound(player, SoundEvents.ENDERMAN_TELEPORT, 1.6f);
            return InteractionResultHolder.consume(stack);
        }
        PlayerProfile profile = Arsenal.use(player, "adagas_corte", 20, 50);
        if (profile == null) return InteractionResultHolder.fail(stack);
        Vec3 dir = Combat.forward(player);
        Vec3 from = player.position().add(0, 1, 0);
        for (LivingEntity e : Combat.line(player, from, from.add(dir.scale(7)), 1)) {
            Combat.hit(player, e, (float) (9 * profile.weaponScale()));
        }
        player.setDeltaMovement(dir.scale(1.7).add(0, 0.2, 0));
        player.hurtMarked = true;
        player.resetFallDistance();
        Combat.effect(player, EffectPacket.BEAM, slashColor(), from, dir.scale(7), 0.12f, 10);
        for (int i = 1; i <= 3; i++) {
            Combat.effect(player, EffectPacket.SLASH, i % 2 == 0 ? 0xFFFFFF : slashColor(),
                    from.add(dir.scale(i * 2)), dir.scale(0.6), 1.5f, 8 + i * 2);
        }
        Combat.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1.7f);
        Combat.animate(player, "cast", 8);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("aldoria.weapon.adagas.a").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("aldoria.weapon.adagas.b").withStyle(ChatFormatting.DARK_PURPLE));
    }

    @Override
    public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        consumer.accept(br.aldoria.forge.client.Animations.ITEM_POSES);
    }
}
