package br.aldoria.forge;

import br.aldoria.core.PlayerProfile;
import br.aldoria.core.Race;
import br.aldoria.forge.net.EffectPacket;
import br.aldoria.forge.net.Network;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = AldoriaMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class GameEvents {

    @SubscribeEvent
    public static void attach(AttachCapabilitiesEvent<Entity> event) {
        if (!(event.getObject() instanceof Player)) return;
        ProfileProvider provider = new ProfileProvider();
        event.addCapability(new ResourceLocation(AldoriaMod.MODID, "profile"), provider);
        event.addListener(provider::invalidate);
    }

    @SubscribeEvent
    public static void clone(PlayerEvent.Clone event) {
        event.getOriginal().reviveCaps();
        event.getOriginal().getCapability(ProfileProvider.PROFILE).ifPresent(old ->
                event.getEntity().getCapability(ProfileProvider.PROFILE).ifPresent(now -> now.copyFrom(old)));
        event.getOriginal().invalidateCaps();
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        refresh(event.getEntity());
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        refresh(event.getEntity());
        if (!event.isEndConquered()) event.getEntity().setHealth(event.getEntity().getMaxHealth());
    }

    private static void refresh(Player player) {
        if (player instanceof ServerPlayer server) {
            server.getCapability(ProfileProvider.PROFILE).ifPresent(profile -> {
                RaceEffects.applyAttributes(server, profile);
                Actions.sync(server, profile);
            });
        }
    }

    @SubscribeEvent
    public static void changeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        refresh(event.getEntity());
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)
                || player.tickCount % 20 != 0 || !player.isAlive()) return;
        player.getCapability(ProfileProvider.PROFILE).ifPresent(profile -> {
            if (profile.race() == null) return;
            boolean was = profile.awakened();
            profile.regenerate(1);
            if (profile.awakened()) Powers.aura(player, profile.race());
            else if (was) RaceEffects.applyAttributes(player, profile);
            RaceEffects.passive(player, profile.race());
            Actions.sync(player, profile);
        });
    }

    @SubscribeEvent
    public static void kill(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)
                || event.getEntity() == player) return;
        player.getCapability(ProfileProvider.PROFILE).ifPresent(profile -> {
            if (profile.race() == null) return;
            double xp = event.getEntity().getMaxHealth();
            if (profile.race() == Race.HUMAN) xp *= 1.2;
            grantXp(player, profile, Math.round(xp));
            Quests.kill(player, profile, event.getEntity());
            if (event.getEntity() instanceof br.aldoria.forge.entity.Regent) Quests.award(player, "regente");
        });
    }

    static void grantXp(ServerPlayer player, PlayerProfile profile, long amount) {
        int levels = profile.addXp(amount);
        if (levels == 0) {
            Actions.sync(player, profile);
            return;
        }
        RaceEffects.applyAttributes(player, profile);
        player.sendSystemMessage(Component.translatable("aldoria.level_up", profile.level(), profile.freePoints()));
        Actions.sync(player, profile);
    }

    @SubscribeEvent
    public static void fall(LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            player.getCapability(ProfileProvider.PROFILE).ifPresent(profile -> {
                if (profile.race() == Race.FAIRY) event.setCanceled(true);
            });
        }
    }

    @SubscribeEvent
    public static void attacked(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        Long until = Powers.INVULNERABLE_UNTIL.get(player.getUUID());
        if (until != null && player.level().getGameTime() < until) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void damageNumbers(LivingDamageEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player) || event.getEntity() == player
                || event.getAmount() <= 0) return;
        LivingEntity target = event.getEntity();
        Network.send(player, new EffectPacket(EffectPacket.TEXT, 0xFFD45A,
                target.position().add(0, target.getBbHeight() + 0.3, 0), Vec3.ZERO, 1, 18, -1,
                Integer.toString(Math.round(event.getAmount()))));
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        Powers.INVULNERABLE_UNTIL.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void commands(RegisterCommandsEvent event) {
        AldoriaCommands.register(event.getDispatcher());
    }
}
