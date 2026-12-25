package br.aldoria.forge.item;

import br.aldoria.core.PlayerProfile;
import br.aldoria.forge.ProfileProvider;
import br.aldoria.forge.combat.Combat;
import br.aldoria.forge.combat.MeleeEvents;
import br.aldoria.forge.combat.Scheduler;
import br.aldoria.forge.entity.LanceProjectile;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Vésper, a lança astral. Agachar + botão direito troca o modo. */
public final class VesperLance extends SwordItem implements AldoriaWeapon {
    public enum Mode {
        COMET("cometa", 1, 20, 40, 0x7FB8FF), ORBIT("orbita", 5, 30, 260, 0xC9D6FF),
        METEOR("meteoros", 10, 40, 160, 0xFF9A5C), CONSTELLATION("constelacao", 15, 50, 240, 0xB48CFF);

        public final String id;
        public final int level, cost, cooldown, color;

        Mode(String id, int level, int cost, int cooldown, int color) {
            this.id = id;
            this.level = level;
            this.cost = cost;
            this.cooldown = cooldown;
            this.color = color;
        }
    }

    public VesperLance(Properties properties) {
        super(Tiers.NETHERITE, 3, -2.6f, properties);
    }

    public static Mode mode(ItemStack stack) {
        int i = stack.hasTag() ? stack.getTag().getInt("mode") : 0;
        return Mode.values()[Math.floorMod(i, Mode.values().length)];
    }

    @Override
    public int slashColor() {
        return 0x8FA8FF;
    }

    @Override
    public boolean isDamageable(ItemStack stack) {
        return false;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (!(user instanceof ServerPlayer player)) return InteractionResultHolder.success(stack);
        if (player.isShiftKeyDown()) {
            stack.getOrCreateTag().putInt("mode", (mode(stack).ordinal() + 1) % Mode.values().length);
            player.displayClientMessage(Component.translatable("aldoria.lance." + mode(stack).id), true);
            Combat.sound(player, SoundEvents.AMETHYST_BLOCK_CHIME, 1.8f);
            return InteractionResultHolder.consume(stack);
        }
        Mode mode = mode(stack);
        PlayerProfile profile = player.getCapability(ProfileProvider.PROFILE).orElse(null);
        if (profile == null) return InteractionResultHolder.fail(stack);
        if (profile.race() != null && profile.level() < mode.level) {
            player.displayClientMessage(Component.translatable("aldoria.menu.unlock", mode.level), true);
            return InteractionResultHolder.fail(stack);
        }
        profile = Combat.pay(player, mode.cost);
        if (profile == null) return InteractionResultHolder.fail(stack);
        cast(player, mode, (float) profile.weaponScale());
        Combat.animate(player, mode == Mode.COMET ? "cast" : "raise", mode == Mode.COMET ? 10 : 24);
        player.getCooldowns().addCooldown(this, mode.cooldown);
        return InteractionResultHolder.consume(stack);
    }

    private void cast(ServerPlayer player, Mode mode, float scale) {
        switch (mode) {
            case COMET -> {
                LanceProjectile.launch(player, 12 * scale);
                Combat.sound(player, SoundEvents.TRIDENT_THROW, 0.8f);
            }
            case ORBIT -> {
                MeleeEvents.ORBIT_UNTIL.put(player.getUUID(), player.level().getGameTime() + 160);
                Combat.effect(player, EffectPacket.ORBIT, mode.color, player.position(), Vec3.ZERO, 2.2f, 160);
                for (int i = 1; i <= 16; i++) {
                    Scheduler.later(i * 10, () -> {
                        if (!player.isAlive() || player.hasDisconnected()) return;
                        for (LivingEntity e : Combat.enemies(player, player.getBoundingBox().inflate(2.8, 1, 2.8))) {
                            e.hurt(player.damageSources().indirectMagic(player, player), 3 * scale);
                        }
                    });
                }
                Combat.sound(player, SoundEvents.BEACON_ACTIVATE, 1.8f);
            }
            case METEOR -> {
                Vec3 target = player.pick(24, 0, false).getLocation();
                Combat.effect(player, EffectPacket.RING, mode.color, target.add(0, 0.1, 0), Vec3.ZERO, 5, 30);
                for (int i = 0; i < 7; i++) {
                    double a = i * 2.4, r = i == 0 ? 0 : 1 + i * 0.5;
                    Vec3 hit = target.add(Math.cos(a) * r, 0, Math.sin(a) * r);
                    Scheduler.later(2 + i * 5, () -> Combat.effect(player, EffectPacket.METEOR, mode.color, hit,
                            new Vec3(3, 10, 2), 0.9f, 10));
                    Scheduler.later(10 + i * 5, () -> {
                        for (LivingEntity e : Combat.enemies(player,
                                new net.minecraft.world.phys.AABB(hit, hit).inflate(2.2))) {
                            e.hurt(player.damageSources().indirectMagic(player, player), 7 * scale);
                            e.setSecondsOnFire(3);
                        }
                        Combat.effect(player, EffectPacket.DOME, mode.color, hit, Vec3.ZERO, 2.2f, 8);
                        player.level().playSound(null, hit.x, hit.y, hit.z, br.aldoria.forge.registry.ModContent.SOUND_METEOR.get(),
                                net.minecraft.sounds.SoundSource.PLAYERS, 0.6f, 1);
                    });
                }
            }
            case CONSTELLATION -> {
                List<LivingEntity> marked = Combat.enemies(player, player.getBoundingBox().inflate(12, 5, 12));
                for (LivingEntity e : marked) {
                    Combat.effect(player, EffectPacket.PILLAR, mode.color, e.position(), Vec3.ZERO, 0.8f, 30);
                }
                Scheduler.later(30, () -> {
                    Vec3 from = player.position().add(0, 2.4, 0);
                    for (LivingEntity e : marked) {
                        if (!e.isAlive()) continue;
                        Vec3 to = e.position().add(0, e.getBbHeight() / 2, 0);
                        Combat.effect(player, EffectPacket.BEAM, mode.color, from, to.subtract(from), 0.2f, 14);
                        e.hurt(player.damageSources().indirectMagic(player, player), 14 * scale);
                        from = to;
                    }
                    Combat.sound(player, SoundEvents.LIGHTNING_BOLT_IMPACT, 1.6f);
                });
            }
        }
    }

    @Override
    public Component getName(ItemStack stack) {
        return super.getName(stack).copy().append(" - ")
                .append(Component.translatable("aldoria.lance." + mode(stack).id));
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("aldoria.lance.help").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        consumer.accept(br.aldoria.forge.client.Animations.ITEM_POSES);
    }
}
