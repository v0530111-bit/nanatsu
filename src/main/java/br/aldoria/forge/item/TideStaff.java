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

/** Cajado das marés: onda que empurra e fonte que cura. */
public final class TideStaff extends SwordItem implements AldoriaWeapon {
    public TideStaff(Properties properties) {
        super(Tiers.IRON, 1, -2.4f, properties);
    }

    @Override
    public int slashColor() {
        return 0x4FC8FF;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (!(user instanceof ServerPlayer player)) return InteractionResultHolder.success(stack);
        if (player.isShiftKeyDown()) {
            PlayerProfile profile = Arsenal.use(player, "cajado_fonte", 40, 300);
            if (profile == null) return InteractionResultHolder.fail(stack);
            Combat.heal(player, 8, (float) (8 * profile.weaponScale()));
            player.clearFire();
            Combat.effect(player, EffectPacket.PILLAR, slashColor(), player.position(), Vec3.ZERO, 1.6f, 30);
            Combat.effect(player, EffectPacket.RING, slashColor(), player.position().add(0, 0.15, 0), Vec3.ZERO, 8, 20);
            player.serverLevel().sendParticles(ParticleTypes.HEART, player.getX(), player.getY() + 2,
                    player.getZ(), 8, 0.6, 0.3, 0.6, 0);
            Combat.sound(player, SoundEvents.AMETHYST_BLOCK_CHIME, 0.8f);
            Combat.animate(player, "raise", 16);
            return InteractionResultHolder.consume(stack);
        }
        PlayerProfile profile = Arsenal.use(player, "cajado_onda", 20, 40);
        if (profile == null) return InteractionResultHolder.fail(stack);
        Vec3 dir = Combat.forward(player);
        for (LivingEntity e : Combat.enemies(player, player.getBoundingBox().inflate(9, 2, 9))) {
            Vec3 to = e.position().subtract(player.position()).multiply(1, 0, 1);
            if (to.length() > 9 || to.normalize().dot(dir) < 0.7) continue;
            Combat.hit(player, e, (float) (7 * profile.weaponScale()));
            e.clearFire();
            e.knockback(1.4, -dir.x, -dir.z);
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2), player);
        }
        Vec3 from = player.position().add(0, 0.9, 0);
        for (int i = 0; i < 3; i++) {
            Combat.effect(player, EffectPacket.SLASH, i == 1 ? 0xFFFFFF : slashColor(), from.add(dir),
                    dir.scale(5 + i * 2), 1.6f + i * 0.5f, 10 + i * 3);
        }
        player.serverLevel().sendParticles(ParticleTypes.SPLASH, player.getX() + dir.x * 3, player.getY() + 0.5,
                player.getZ() + dir.z * 3, 120, 2, 0.4, 2, 0.3);
        Combat.sound(player, SoundEvents.GENERIC_SPLASH, 1.1f);
        Combat.animate(player, "cast", 10);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("aldoria.weapon.cajado.a").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("aldoria.weapon.cajado.b").withStyle(ChatFormatting.DARK_PURPLE));
    }

    @Override
    public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        consumer.accept(br.aldoria.forge.client.Animations.ITEM_POSES);
    }
}
