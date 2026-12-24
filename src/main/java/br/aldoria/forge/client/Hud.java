package br.aldoria.forge.client;

import br.aldoria.core.PlayerProfile;
import br.aldoria.core.Power;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.gui.overlay.ForgeGui;

/** Painel de jogo no canto superior esquerdo. */
final class Hud {
    private static boolean wasAwakened;
    private static long awakenedAt;

    private static void banner(GuiGraphics g, Font font, int width, int height, int color, float t) {
        if (t >= 1) return;
        float slide = Math.min(1, t * 5);
        int alpha = (int) (255 * Math.min(1, (1 - t) * 3));
        if (alpha < 8) return;
        int y = height / 4, half = Math.round(110 * slide);
        g.fill(width / 2 - half, y - 6, width / 2 + half, y + 26, alpha * 2 / 3 << 24 | 0x000000);
        g.fill(width / 2 - half, y - 7, width / 2 + half, y - 6, alpha << 24 | color & 0xFFFFFF);
        g.fill(width / 2 - half, y + 26, width / 2 + half, y + 27, alpha << 24 | color & 0xFFFFFF);
        g.pose().pushPose();
        g.pose().translate(width / 2f, y, 0);
        g.pose().scale(2.5f, 2.5f, 1);
        g.drawCenteredString(font, Component.translatable("aldoria.hud.awaken_title"), 0, 0, alpha << 24 | color & 0xFFFFFF);
        g.pose().popPose();
    }

    static void render(ForgeGui gui, GuiGraphics g, float partialTick, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        PlayerProfile p = ClientProfile.DATA;
        if (mc.options.hideGui || mc.screen instanceof AldoriaScreen || mc.options.renderDebug || mc.player == null || p.race() == null) return;
        Font font = mc.font;
        int color = AldoriaScreen.color(p.race());
        long now = Util.getMillis();
        if (p.awakened() && !wasAwakened) awakenedAt = now;
        wasAwakened = p.awakened();
        banner(g, font, width, height, color, (now - awakenedAt) / 1800f);

        g.fillGradient(4, 4, 134, 86, 0xB0241C36, 0xB00E0B15);
        g.renderOutline(4, 4, 130, 82, p.awakened() ? color : 0xFFE8C46A);
        g.drawString(font, Component.translatable("aldoria.race." + p.race().id), 9, 8, color, true);
        String level = "Lv " + p.level();
        g.drawString(font, level, 129 - font.width(level), 8, 0xFFF2EBDD, true);

        bar(g, font, 9, 19, mc.player.getHealth() / mc.player.getMaxHealth(), 0xFFD8434F,
                (int) Math.ceil(mc.player.getHealth()) + "/" + (int) mc.player.getMaxHealth());
        bar(g, font, 9, 30, (float) (p.energy() / p.maxEnergy()), 0xFF3F86D6,
                (int) p.energy() + "/" + (int) p.maxEnergy());
        g.drawString(font, Component.translatable("aldoria.hud.power", p.combatPower()), 9, 41, 0xFFE8C46A, true);

        for (int slot = 0; slot < Power.SLOTS; slot++) {
            int x = 9 + slot * 41, y = 52;
            Power power = Power.of(p.race(), slot);
            boolean unlocked = p.unlocked(slot);
            double left = ClientProfile.cooldownSeconds(slot);
            g.fill(x, y, x + 38, y + 30, 0xC008060D);
            if (unlocked && left > 0) {
                int h = (int) Math.ceil(30 * Math.min(1, left * 20 / power.cooldownTicks));
                g.fill(x, y + 30 - h, x + 38, y + 30, 0x90505060);
            }
            boolean ready = unlocked && left <= 0 && p.energy() >= power.cost;
            g.renderOutline(x, y, 38, 30, ready ? color : 0xFF55505F);
            g.drawCenteredString(font, ClientEvents.POWERS[slot].getTranslatedKeyMessage(), x + 19, y + 5,
                    ready ? 0xFFF2EBDD : 0xFF807890);
            String state = !unlocked ? "Lv" + power.unlockLevel() : left > 0 ? (int) Math.ceil(left) + "s"
                    : Integer.toString(power.cost);
            g.drawCenteredString(font, state, x + 19, y + 18, ready ? 0xFF7FB8FF : 0xFF807890);
        }
        if (p.awakened()) g.drawString(font, Component.translatable("aldoria.hud.awakened"), 6, 90, color, true);
    }

    private static void bar(GuiGraphics g, Font font, int x, int y, float value, int color, String text) {
        g.fill(x, y, x + 120, y + 9, 0xFF08060D);
        g.fill(x + 1, y + 1, x + 1 + Math.round(118 * Math.max(0, Math.min(1, value))), y + 8, color);
        g.drawCenteredString(font, text, x + 60, y + 1, 0xFFFFFFFF);
    }
}
