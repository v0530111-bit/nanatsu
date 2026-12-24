package br.aldoria.forge;

import br.aldoria.core.PlayerProfile;
import br.aldoria.core.Race;
import net.minecraft.network.chat.Component;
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
            profile.regenerate(1);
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
    public static void commands(RegisterCommandsEvent event) {
        AldoriaCommands.register(event.getDispatcher());
    }
}
