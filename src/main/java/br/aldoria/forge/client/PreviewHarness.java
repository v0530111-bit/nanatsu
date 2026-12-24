package br.aldoria.forge.client;

import br.aldoria.core.PlayerProfile;
import br.aldoria.core.Race;
import br.aldoria.core.Stat;
import br.aldoria.forge.AldoriaMod;
import br.aldoria.forge.ProfileProvider;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Só para o CI (variável ALDORIA_PREVIEW): fotografa cada aba. Fica fora do .jar. */
@Mod.EventBusSubscriber(modid = AldoriaMod.MODID, value = Dist.CLIENT)
public final class PreviewHarness {
    private static final boolean ENABLED = System.getenv("ALDORIA_PREVIEW") != null;
    private static AldoriaScreen screen;
    private static int ticks;

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (!ENABLED || event.phase != TickEvent.Phase.END || mc.getOverlay() != null) return;
        ticks++;
        if (ticks == 40) {
            PlayerProfile demo = new PlayerProfile();
            demo.chooseRace(Race.FAIRY);
            demo.addXp(5000);
            demo.spend(Stat.SPIRIT, 9);
            demo.spend(Stat.AGILITY, 6);
            ClientProfile.accept(ProfileProvider.save(demo), 0);
            screen = new AldoriaScreen();
            mc.setScreen(screen);
        }
        if (ticks > 40 && ticks % 60 == 0) {
            int shot = ticks / 60 - 2;
            if (shot >= 0 && shot < 4) {
                Screenshot.grab(mc.gameDirectory, "aba" + (shot + 1) + ".png", mc.getMainRenderTarget(), m -> {});
                if (shot < 3) screen.showTab(shot + 1);
            } else if (shot >= 5) {
                mc.stop();
            }
        }
    }
}
