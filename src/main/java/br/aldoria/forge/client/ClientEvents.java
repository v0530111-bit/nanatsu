package br.aldoria.forge.client;

import br.aldoria.forge.AldoriaMod;
import com.mojang.blaze3d.platform.InputConstants;
import br.aldoria.forge.net.ActionPacket;
import br.aldoria.forge.net.Network;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

public final class ClientEvents {
    static final KeyMapping MENU = new KeyMapping("key.aldoria.menu", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_M, "key.categories.aldoria");
    static final KeyMapping[] POWERS = {
            key("power1", GLFW.GLFW_KEY_Z), key("power2", GLFW.GLFW_KEY_X), key("power3", GLFW.GLFW_KEY_V),
            key("power4", GLFW.GLFW_KEY_B), key("power5", GLFW.GLFW_KEY_N)};
    static final KeyMapping AWAKEN = key("awaken", GLFW.GLFW_KEY_G);
    static final KeyMapping DODGE = key("dodge", GLFW.GLFW_KEY_R);

    private static KeyMapping key(String name, int code) {
        return new KeyMapping("key.aldoria." + name, KeyConflictContext.IN_GAME,
                InputConstants.Type.KEYSYM, code, "key.categories.aldoria");
    }

    @Mod.EventBusSubscriber(modid = AldoriaMod.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class ModBus {
        @SubscribeEvent
        public static void keys(RegisterKeyMappingsEvent event) {
            event.register(MENU);
            for (KeyMapping key : POWERS) event.register(key);
            event.register(AWAKEN);
            event.register(DODGE);
        }

        @SubscribeEvent
        public static void overlays(RegisterGuiOverlaysEvent event) {
            event.registerAboveAll("hud", Hud::render);
        }
    }

    @Mod.EventBusSubscriber(modid = AldoriaMod.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class ForgeBus {
        @SubscribeEvent
        public static void tick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            Minecraft mc = Minecraft.getInstance();
            while (MENU.consumeClick()) {
                if (mc.screen == null && mc.player != null) mc.setScreen(new AldoriaScreen());
            }
            for (int i = 0; i < POWERS.length; i++) {
                while (POWERS[i].consumeClick()) send(ActionPacket.power(i));
            }
            while (AWAKEN.consumeClick()) send(ActionPacket.awaken());
            while (DODGE.consumeClick()) send(ActionPacket.dodge());
        }

        private static void send(ActionPacket packet) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen == null && mc.getConnection() != null) Network.toServer(packet);
        }

        @SubscribeEvent
        public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
            ClientProfile.DATA.reset();
            Effects.clear();
        }
    }
}
