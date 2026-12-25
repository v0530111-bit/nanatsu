package br.aldoria.forge.client;

import br.aldoria.core.PlayerClass;
import br.aldoria.core.PlayerProfile;
import br.aldoria.core.Power;
import br.aldoria.core.Quest;
import br.aldoria.core.Race;
import br.aldoria.core.Stat;
import br.aldoria.forge.item.VesperLance;
import br.aldoria.forge.net.ActionPacket;
import br.aldoria.forge.registry.ModContent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import br.aldoria.forge.net.Network;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

/** Menu único do mod. Toda a arte é desenhada por código. */
public final class AldoriaScreen extends Screen {
    private static final int W = 340, H = 220;
    private static final int GOLD = 0xFFE8C46A, TEXT = 0xFFF2EBDD, MUTED = 0xFF9C94AD, DARK = 0xFF17131F;
    private static final String[] TABS = {"hero", "race", "stats", "power", "arms", "quests"};
    private static final int[] RACE_COLORS = {0xFFE3A857, 0xFFB5459E, 0xFF7FD4F5, 0xFF7EDB85, 0xFFC97B4A, 0xFFE0475B};

    private record Button(int x, int y, int w, int h, Runnable action) {}

    private final List<Button> buttons = new ArrayList<>();
    private int weapon;
    private final Map<String, Float> hover = new HashMap<>();
    private final float[][] embers = new float[36][4];
    private int tab;
    private Race selected = Race.HUMAN;
    private boolean confirming;
    private final long opened = Util.getMillis();
    private long tabChanged = opened, lastFrame = opened;
    private float dt, indicator, scale = 1, originX, originY;
    private float shownXp, shownEnergy, shownPower;
    private final float[] shownStats = new float[Stat.values().length];

    AldoriaScreen() {
        super(Component.translatable("aldoria.menu.title"));
        Random random = new Random(7);
        for (float[] e : embers) {
            e[0] = random.nextFloat() * W;
            e[1] = random.nextFloat() * H;
            e[2] = 5 + random.nextFloat() * 14;
            e[3] = random.nextFloat() * 6.28f;
        }
        if (ClientProfile.DATA.race() != null) selected = ClientProfile.DATA.race();
    }

    void showTab(int index) {
        if (index == tab) return;
        tab = index;
        confirming = false;
        tabChanged = Util.getMillis();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ---------------- desenho principal ----------------

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        long now = Util.getMillis();
        dt = Math.min(0.1f, (now - lastFrame) / 1000f);
        lastFrame = now;
        renderBackground(g);

        float open = Mth.clamp((now - opened) / 380f, 0, 1);
        float back = 1 + 2.2f * (float) Math.pow(open - 1, 3) + 1.2f * (float) Math.pow(open - 1, 2);
        float fit = Math.min(1f, Math.min((width - 8f) / W, (height - 8f) / H));
        scale = fit * (0.85f + 0.15f * back);
        originX = (width - W * scale) / 2f;
        originY = (height - H * scale) / 2f + (1 - back) * 18;
        int mx = (int) ((mouseX - originX) / scale), my = (int) ((mouseY - originY) / scale);

        buttons.clear();
        g.pose().pushPose();
        g.pose().translate(originX, originY, 0);
        g.pose().scale(scale, scale, 1);

        frame(g, now);
        tabs(g, mx, my);

        float slide = 1 - Mth.clamp((now - tabChanged) / 260f, 0, 1);
        int off = Math.round(slide * slide * slide * 24);
        switch (tab) {
            case 0 -> hero(g, off, mx, my, now);
            case 1 -> race(g, off, mx, my, now);
            case 2 -> stats(g, off, mx, my);
            case 3 -> power(g, off, mx, my, now);
            case 4 -> arms(g, off, mx, my);
            default -> journal(g, off, mx, my);
        }
        g.pose().popPose();
    }

    private void frame(GuiGraphics g, long now) {
        g.fill(4, 6, W + 4, H + 6, 0x60000000);
        g.fillGradient(0, 0, W, H, 0xF5241C36, 0xF50E0B15);
        for (float[] e : embers) {
            float y = Mth.positiveModulo(e[1] - (now - opened) / 1000f * e[2], H - 6) + 3;
            float x = Mth.clamp(e[0] + Mth.sin(now / 900f + e[3]) * 7, 3, W - 5);
            int alpha = (int) (40 + 100 * (0.5f + 0.5f * Mth.sin(now / 350f + e[3])) * (y / H));
            g.fill((int) x, (int) y, (int) x + 2, (int) y + 2, alpha << 24 | 0x00FFB45C);
        }
        g.renderOutline(0, 0, W, H, 0xFF6B5327);
        g.renderOutline(2, 2, W - 4, H - 4, GOLD);
        for (int[] c : new int[][] {{2, 2}, {W - 3, 2}, {2, H - 3}, {W - 3, H - 3}}) diamond(g, c[0], c[1], 5, GOLD);
        // brilho percorrendo a borda superior
        int sweep = (int) (now / 6 % (W + 200)) - 100;
        for (int i = 0; i < 40; i++) {
            int x = sweep + i;
            if (x > 6 && x < W - 6) g.fill(x, 2, x + 1, 3, (int) (255 * Mth.sin(i / 40f * 3.14f)) << 24 | 0x00FFFFFF);
        }
        g.drawCenteredString(font, title, W / 2, 9, GOLD);
        diamond(g, W / 2 - font.width(title) / 2 - 10, 13, 3, GOLD);
        diamond(g, W / 2 + font.width(title) / 2 + 10, 13, 3, GOLD);
    }

    private void tabs(GuiGraphics g, int mx, int my) {
        int w = 54, x0 = (W - w * TABS.length) / 2;
        indicator = approach(indicator, tab, 14);
        for (int i = 0; i < TABS.length; i++) {
            int x = x0 + i * w, index = i;
            float h = hovering("tab" + i, mx, my, x, 24, w, 16);
            g.drawCenteredString(font, tr("tab." + TABS[i]), x + w / 2, 28, mix(tab == i ? GOLD : MUTED, TEXT, h));
            buttons.add(new Button(x, 24, w, 16, () -> showTab(index)));
        }
        int x = x0 + Math.round(indicator * w);
        g.fill(10, 41, W - 10, 42, 0x40E8C46A);
        g.fill(x + 10, 40, x + w - 10, 42, GOLD);
    }

    // ---------------- abas ----------------

    private void hero(GuiGraphics g, int off, int mx, int my, long now) {
        PlayerProfile p = ClientProfile.DATA;
        if (p.race() == null) {
            emblem(g, W / 2 + off, 100, 30, Race.HUMAN, now);
            g.drawCenteredString(font, tr("menu.no_race"), W / 2 + off, 148, TEXT);
            button(g, "go", W / 2 - 60 + off, 168, 120, 20, tr("menu.choose_path"), true, mx, my, () -> showTab(1));
            return;
        }
        emblem(g, 68 + off, 108, 34, p.race(), now);
        g.drawCenteredString(font, raceName(p.race()), 68 + off, 160, color(p.race()));
        g.drawCenteredString(font, tr("menu.level", p.level()), 68 + off, 172, TEXT);

        int x = 134 + off, w = 190;
        g.drawString(font, tr("menu.power"), x, 52, MUTED, false);
        shownPower = approach(shownPower, p.combatPower(), 6);
        g.pose().pushPose();
        g.pose().translate(x, 63, 0);
        g.pose().scale(2.4f, 2.4f, 1);
        g.drawString(font, Integer.toString(Math.round(shownPower)), 0, 0, GOLD, true);
        g.pose().popPose();

        float xp = p.level() >= PlayerProfile.MAX_LEVEL ? 1 : (float) p.xp() / PlayerProfile.xpToNext(p.level());
        shownXp = approach(shownXp, xp, 6);
        g.drawString(font, tr("menu.xp"), x, 94, TEXT, false);
        right(g, p.level() >= PlayerProfile.MAX_LEVEL ? "MAX" : p.xp() + " / " + PlayerProfile.xpToNext(p.level()), x + w, 94, MUTED);
        bar(g, x, 105, w, shownXp, 0xFF8BD45A, now);

        shownEnergy = approach(shownEnergy, (float) (p.energy() / p.maxEnergy()), 8);
        g.drawString(font, tr("menu.energy"), x, 120, TEXT, false);
        right(g, (int) p.energy() + " / " + (int) p.maxEnergy(), x + w, 120, MUTED);
        bar(g, x, 131, w, shownEnergy, 0xFF5AA9F0, now);

        if (p.playerClass() != null) {
            g.drawCenteredString(font, tr("class." + p.playerClass().id), 68 + off, 184, GOLD);
        }
        if (p.playerClass() == null && p.level() >= PlayerClass.LEVEL) {
            Component hint = tr("class.pick");
            for (PlayerClass c : PlayerClass.values()) {
                int bx = x + c.ordinal() % 2 * 97, by = 147 + c.ordinal() / 2 * 22;
                button(g, "class" + c.id, bx, by, 93, 18, tr("class." + c.id), true, mx, my,
                        () -> send(ActionPacket.playerClass(c)));
                if (mx >= bx && mx < bx + 93 && my >= by && my < by + 18) hint = tr("class." + c.id + ".desc");
            }
            g.drawCenteredString(font, hint, x + 95, 191, TEXT);
        }
        int y = 148;
        for (Stat stat : p.playerClass() == null && p.level() >= PlayerClass.LEVEL ? new Stat[0] : Stat.values()) {
            g.drawString(font, tr("stat." + stat.id), x, y, MUTED, false);
            right(g, Integer.toString(p.stat(stat)), x + w, y, TEXT);
            y += 12;
        }
        if (p.freePoints() > 0 && (p.playerClass() != null || p.level() < PlayerClass.LEVEL)) {
            float pulse = 0.5f + 0.5f * Mth.sin(now / 200f);
            g.drawCenteredString(font, tr("menu.points", p.freePoints()), W / 2 + off, 202, mix(GOLD, TEXT, pulse));
        }
    }

    private void race(GuiGraphics g, int off, int mx, int my, long now) {
        PlayerProfile p = ClientProfile.DATA;
        for (Race r : Race.values()) {
            int x = 12 + off, y = 48 + r.ordinal() * 27;
            float h = hovering("race" + r.id, mx, my, x, y, 92, 24);
            int shift = Math.round(h * 4);
            g.fill(x + shift, y, x + 92 + shift, y + 24, mix(DARK, 0xFF3A2F52, selected == r ? 1 : h));
            g.fill(x + shift, y, x + 3 + shift, y + 24, color(r));
            if (selected == r) g.renderOutline(x + shift, y, 92, 24, color(r));
            g.drawString(font, raceName(r), x + 10 + shift, y + 8, p.race() == r ? GOLD : TEXT, false);
            buttons.add(new Button(x, y, 92, 24, () -> {
                selected = r;
                confirming = false;
            }));
        }
        emblem(g, 142 + off, 82, 24, selected, now);
        g.drawString(font, raceName(selected), 182 + off, 52, color(selected), true);
        wrap(g, tr("race." + selected.id + ".desc"), 182 + off, 66, 148, MUTED);

        meter(g, tr("menu.health"), selected.healthMultiplier / 1.5, 116 + off, 124, selected);
        meter(g, tr("menu.damage"), selected.damageMultiplier / 1.2, 116 + off, 136, selected);
        meter(g, tr("menu.speed"), selected.speedMultiplier / 1.1, 116 + off, 148, selected);
        meter(g, tr("menu.energy"), selected.baseEnergy / 160.0, 116 + off, 160, selected);

        if (p.race() == null) {
            Component label = tr(confirming ? "menu.confirm" : "menu.choose");
            button(g, "choose", 160 + off, 188, 130, 20, label, true, mx, my, () -> {
                if (!confirming) {
                    confirming = true;
                    return;
                }
                send(ActionPacket.race(selected));
                confirming = false;
                showTab(0);
            });
            if (confirming) g.drawCenteredString(font, tr("menu.permanent"), 225 + off, 176, 0xFFFF8A7A);
        } else {
            g.drawCenteredString(font, tr("menu.your_race", raceName(p.race())), 225 + off, 194, GOLD);
        }
    }

    private void stats(GuiGraphics g, int off, int mx, int my) {
        PlayerProfile p = ClientProfile.DATA;
        g.drawCenteredString(font, tr("menu.points", p.freePoints()), W / 2 + off, 50, p.freePoints() > 0 ? GOLD : MUTED);
        for (Stat stat : Stat.values()) {
            int i = stat.ordinal(), y = 66 + i * 34, x = 16 + off;
            g.fill(x, y, x + 308, y + 30, 0x90100C1A);
            g.drawString(font, tr("stat." + stat.id), x + 8, y + 5, TEXT, false);
            g.drawString(font, tr("stat." + stat.id + ".desc"), x + 8, y + 17, MUTED, false);
            shownStats[i] = approach(shownStats[i], p.stat(stat) / (float) PlayerProfile.MAX_STAT, 8);
            bar(g, x + 126, y + 12, 94, shownStats[i], GOLD, Util.getMillis());
            right(g, Integer.toString(p.stat(stat)), x + 246, y + 11, TEXT);
            int room = Math.min(p.freePoints(), PlayerProfile.MAX_STAT - p.stat(stat));
            button(g, "one" + i, x + 252, y + 6, 22, 18, Component.literal("+1"), room >= 1, mx, my,
                    () -> send(ActionPacket.spend(stat, 1)));
            button(g, "five" + i, x + 278, y + 6, 22, 18, Component.literal("+5"), room >= 5, mx, my,
                    () -> send(ActionPacket.spend(stat, 5)));
        }
    }

    private void power(GuiGraphics g, int off, int mx, int my, long now) {
        PlayerProfile p = ClientProfile.DATA;
        Race r = p.race();
        if (r == null) {
            g.drawCenteredString(font, tr("menu.no_race"), W / 2 + off, 110, TEXT);
            return;
        }
        g.drawCenteredString(font, tr("menu.power_points", p.powerPoints()), W / 2 + off, 47,
                p.powerPoints() > 0 ? GOLD : MUTED);
        for (int slot = 0; slot < Power.SLOTS; slot++) {
            Power power = Power.of(r, slot);
            int index = slot;
            int x = 12 + off, y = 57 + slot * 27;
            boolean unlocked = p.unlocked(slot);
            float h = hovering("card" + slot, mx, my, x, y, 316, 25);
            g.fill(x, y, x + 316, y + 25, mix(0x90100C1A, 0xC02C2146, h));
            g.fill(x, y, x + 3, y + 25, unlocked ? color(r) : 0xFF55505F);
            g.drawString(font, tr("power." + power.id), x + 8, y + 3, unlocked ? color(r) : MUTED, true);
            for (int i = 0; i < Power.MAX_RANK; i++) {
                diamond(g, x + 128 + i * 8, y + 7, 3, i < p.rank(slot) ? GOLD : 0xFF3A3448);
            }
            right(g, unlocked ? power.cost + " / " + power.cooldownTicks / 20 + "s" : "Lv " + power.unlockLevel(),
                    x + 230, y + 3, MUTED);
            fitted(g, tr("power." + power.id + ".desc"), x + 8, y + 14, 224, TEXT);
            button(g, "up" + slot, x + 235, y + 4, 40, 17, tr("menu.evolve"),
                    unlocked && p.powerPoints() > 0 && p.rank(slot) < Power.MAX_RANK, mx, my,
                    () -> send(ActionPacket.evolve(index)));
            double left = ClientProfile.cooldownSeconds(slot);
            Component label = left > 0 ? Component.literal((int) Math.ceil(left) + "s") : tr("menu.use");
            button(g, "use" + slot, x + 277, y + 4, 36, 17, label,
                    unlocked && left <= 0 && p.energy() >= power.cost, mx, my, () -> send(ActionPacket.power(index)));
        }
        boolean can = p.awakened() || p.level() >= PlayerProfile.AWAKEN_LEVEL
                && p.energy() >= PlayerProfile.AWAKEN_MIN_ENERGY;
        Component label = p.level() < PlayerProfile.AWAKEN_LEVEL
                ? tr("menu.awaken_locked", PlayerProfile.AWAKEN_LEVEL)
                : tr(p.awakened() ? "menu.awaken_off" : "menu.awaken_on");
        button(g, "awaken", W / 2 - 80 + off, 195, 160, 18, label, can, mx, my, () -> send(ActionPacket.awaken()));
    }

    private void arms(GuiGraphics g, int off, int mx, int my) {
        PlayerProfile p = ClientProfile.DATA;
        Weapon[] all = Weapon.values();
        for (Weapon w : all) {
            int x = 12 + off, y = 45 + w.ordinal() * 24;
            boolean selected = w.ordinal() == weapon;
            float h = hovering("weapon" + w.ordinal(), mx, my, x, y, 118, 22);
            g.fill(x, y, x + 118, y + 22, selected ? 0xD03A2F52 : mix(0x90100C1A, 0xC02C2146, h));
            g.fill(x, y, x + (selected ? 3 : 2), y + 22, 0xFF000000 | w.color);
            g.renderItem(new ItemStack(w.item.get()), x + 6, y + 3);
            fitted(g, tr("weapon." + w.id + ".name"), x + 27, y + 7, 88, selected ? 0xFF000000 | w.color : TEXT);
            int index = w.ordinal();
            buttons.add(new Button(x, y, 118, 22, () -> weapon = index));
        }

        Weapon w = all[weapon];
        int left = 134 + off, color = 0xFF000000 | w.color;
        g.fill(left, 45, left + 194, 211, 0x90100C1A);
        g.fill(left, 45, left + 194, 46, color);
        g.drawCenteredString(font, w.item.get().getDescription(), left + 97, 50, color);

        // a arma em tamanho grande, balançando devagar sobre um brilho
        float time = net.minecraft.Util.getMillis() / 1000f;
        boolean lance = w == Weapon.VESPER;
        int cy = lance ? 88 : 108;
        float scale = lance ? 3.6f : 5.4f;
        for (int i = 0; i < 8; i++) {
            double a = time * 0.6 + i * Math.PI / 4;
            diamond(g, left + 97 + (int) (Math.cos(a) * scale * 10), cy + (int) (Math.sin(a) * scale * 3), 2, color);
        }
        g.pose().pushPose();
        g.pose().translate(left + 97, cy + Math.sin(time * 2) * 2, 0);
        g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees((float) Math.sin(time) * 6));
        g.pose().scale(scale, scale, 1);
        g.renderItem(new ItemStack(w.item.get()), -8, -8);
        g.pose().popPose();

        if (lance) {
            for (VesperLance.Mode mode : VesperLance.Mode.values()) {
                int y = 128 + mode.ordinal() * 20;
                boolean open = p.level() >= mode.level;
                g.fill(left + 4, y, left + 6, y + 18, open ? 0xFF000000 | mode.color : 0xFF55505F);
                g.drawString(font, tr("lance." + mode.id), left + 10, y, open ? 0xFF000000 | mode.color : MUTED, true);
                right(g, open ? mode.cost + " / " + mode.cooldown / 20 + "s" : "Lv " + mode.level, left + 190, y, MUTED);
                fitted(g, tr("lance." + mode.id + ".desc"), left + 10, y + 9, 180, TEXT);
            }
        } else {
            fitted(g, tr("weapon." + w.id + ".a"), left + 8, 170, 180, TEXT);
            fitted(g, tr("weapon." + w.id + ".b"), left + 8, 184, 180, 0xFFC9A0FF);
            fitted(g, tr("menu.weapon_hint"), left + 8, 199, 180, MUTED);
        }
    }

    /** Texto que encolhe para caber na largura. */
    private void fitted(GuiGraphics g, Component text, int x, int y, int max, int color) {
        float scale = Math.min(1f, max / (float) Math.max(1, font.width(text)));
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, text, 0, 0, color, false);
        g.pose().popPose();
    }

    private enum Weapon {
        VESPER("vesper", ModContent.VESPER, 0x8FA8FF), BLADE("lamina", ModContent.BLADE, 0xFF9A50),
        HAMMER("martelo", ModContent.HAMMER, 0xE0A050), BOW("arco", ModContent.BOW, 0xFFE08A),
        DAGGERS("adagas", ModContent.DAGGERS, 0xFF5A7A), SCYTHE("foice", ModContent.SCYTHE, 0xB060FF),
        STAFF("cajado", ModContent.STAFF, 0x4FC8FF);

        final String id;
        final net.minecraftforge.registries.RegistryObject<Item> item;
        final int color;

        Weapon(String id, net.minecraftforge.registries.RegistryObject<Item> item, int color) {
            this.id = id;
            this.item = item;
            this.color = color;
        }
    }

    void showWeapon(int index) {
        weapon = index;
    }

    private void journal(GuiGraphics g, int off, int mx, int my) {
        PlayerProfile p = ClientProfile.DATA;
        g.drawCenteredString(font, tr("quest.count", p.completedCount(), Quest.values().length), W / 2 + off, 47, GOLD);
        for (Quest q : Quest.values()) {
            int x = 12 + off, y = 59 + q.ordinal() * 22;
            boolean done = p.completed(q), active = p.quest() == q;
            int c = 0xFF000000 | q.giver.color;
            float h = hovering("quest" + q.id(), mx, my, x, y, 316, 20);
            g.fill(x, y, x + 316, y + 20, mix(active ? 0xC03A2F52 : 0x90100C1A, 0xC02C2146, h));
            g.fill(x, y, x + 3, y + 20, c);
            g.drawString(font, tr("quest." + q.id() + ".title"), x + 9, y + 2, done ? MUTED : c, true);
            g.drawString(font, tr("hero." + q.giver.id), x + 9, y + 11, MUTED, false);
            Component state = done ? Component.literal("\u2714")
                    : active ? Component.literal(p.questProgress() + "/" + q.goal)
                    : tr("quest.goal", tr("target." + q.target), q.goal);
            right(g, state.getString(), x + 310, y + 6, done ? 0xFF8BD45A : active ? GOLD : MUTED);
        }
    }

    // ---------------- peças ----------------

    private void emblem(GuiGraphics g, int cx, int cy, int radius, Race r, long now) {
        int c = color(r);
        float breathe = 1 + 0.04f * Mth.sin(now / 500f);
        for (int k = 4; k > 0; k--) {
            int s = Math.round((radius + k * 3) * breathe);
            diamond(g, cx, cy, s, 0x14000000 | c & 0xFFFFFF);
        }
        g.pose().pushPose();
        g.pose().translate(cx, cy, 0);
        g.pose().mulPose(Axis.ZP.rotationDegrees(now / 60f % 360));
        for (int i = 0; i < 48; i++) {
            double a = i / 48.0 * Math.PI * 2;
            int x = (int) Math.round(Math.cos(a) * radius), y = (int) Math.round(Math.sin(a) * radius);
            int s = i % 8 == 0 ? 2 : 1;
            g.fill(x - s, y - s, x + s, y + s, c);
        }
        g.pose().popPose();
        // estrela: cada raça tem um número de pontas
        int points = 3 + r.ordinal();
        float spin = -now / 1400f;
        for (int i = 0; i < points * 2; i++) {
            float a = spin + i * (float) Math.PI / points, b = a + (float) Math.PI / points;
            float ra = (i % 2 == 0 ? 0.75f : 0.32f) * radius * breathe;
            float rb = (i % 2 == 0 ? 0.32f : 0.75f) * radius * breathe;
            line(g, cx + Mth.cos(a) * ra, cy + Mth.sin(a) * ra, cx + Mth.cos(b) * rb, cy + Mth.sin(b) * rb, TEXT);
        }
        diamond(g, cx, cy, Math.max(3, radius / 6), c);
    }

    private void button(GuiGraphics g, String id, int x, int y, int w, int h, Component label, boolean enabled,
                        int mx, int my, Runnable action) {
        float glow = enabled ? hovering(id, mx, my, x, y, w, h) : 0;
        if (glow > 0.05f) g.renderOutline(x - 2, y - 2, w + 4, h + 4, (int) (glow * 110) << 24 | 0xFFD98A);
        g.fillGradient(x, y, x + w, y + h, enabled ? mix(0xFF4A3770, 0xFF7A58B0, glow) : 0xFF2A2633,
                enabled ? mix(0xFF2C2146, 0xFF4A3770, glow) : 0xFF1F1C26);
        g.renderOutline(x, y, w, h, enabled ? GOLD : 0xFF55505F);
        g.drawCenteredString(font, label, x + w / 2, y + (h - 8) / 2, enabled ? TEXT : MUTED);
        if (enabled) buttons.add(new Button(x, y, w, h, action));
    }

    private void bar(GuiGraphics g, int x, int y, int w, float value, int c, long now) {
        g.fill(x, y, x + w, y + 7, 0xFF08060D);
        int filled = Math.round((w - 2) * Mth.clamp(value, 0, 1));
        g.fillGradient(x + 1, y + 1, x + 1 + filled, y + 6, mix(c, 0xFFFFFFFF, 0.35f), mix(c, 0xFF000000, 0.25f));
        int shine = (int) (now / 12 % (w + 60)) - 30;
        if (shine >= 0 && shine + 8 < filled) g.fill(x + 1 + shine, y + 1, x + 9 + shine, y + 6, 0x40FFFFFF);
        g.renderOutline(x, y, w, 7, 0x80E8C46A);
    }

    private void meter(GuiGraphics g, Component label, double value, int x, int y, Race r) {
        g.drawString(font, label, x, y, MUTED, false);
        bar(g, x + 66, y, 148, (float) value, color(r), Util.getMillis());
    }

    private void wrap(GuiGraphics g, Component text, int x, int y, int w, int c) {
        for (FormattedCharSequence line : font.split(text, w)) {
            g.drawString(font, line, x, y, c, false);
            y += 10;
        }
    }

    private void right(GuiGraphics g, String text, int x, int y, int c) {
        g.drawString(font, text, x - font.width(text), y, c, false);
    }

    private static void diamond(GuiGraphics g, int cx, int cy, int r, int c) {
        for (int dy = -r; dy <= r; dy++) {
            int half = r - Math.abs(dy);
            g.fill(cx - half, cy + dy, cx + half + 1, cy + dy + 1, c);
        }
    }

    private static void line(GuiGraphics g, float x1, float y1, float x2, float y2, int c) {
        int steps = (int) Math.max(Math.abs(x2 - x1), Math.abs(y2 - y1)) + 1;
        for (int i = 0; i <= steps; i++) {
            int x = Math.round(Mth.lerp((float) i / steps, x1, x2)), y = Math.round(Mth.lerp((float) i / steps, y1, y2));
            g.fill(x, y, x + 1, y + 1, c);
        }
    }

    private float hovering(String id, int mx, int my, int x, int y, int w, int h) {
        boolean over = mx >= x && mx < x + w && my >= y && my < y + h;
        float value = approach(hover.getOrDefault(id, 0f), over ? 1 : 0, 12);
        hover.put(id, value);
        return value;
    }

    private float approach(float current, float target, float speed) {
        return Mth.lerp(1 - (float) Math.exp(-speed * dt), current, target);
    }

    private static int mix(int a, int b, float t) {
        int result = 0;
        for (int shift = 0; shift < 32; shift += 8) {
            result |= (int) Mth.lerp(t, a >>> shift & 255, b >>> shift & 255) << shift;
        }
        return result;
    }

    static int color(Race r) { return RACE_COLORS[r.ordinal()]; }
    private static Component tr(String key, Object... args) { return Component.translatable("aldoria." + key, args); }
    private static Component raceName(Race r) { return tr("race." + r.id); }

    private void send(ActionPacket packet) {
        if (minecraft != null && minecraft.getConnection() != null) Network.toServer(packet);
    }

    // ---------------- entrada ----------------

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);
        double mx = (mouseX - originX) / scale, my = (mouseY - originY) / scale;
        for (Button b : List.copyOf(buttons)) {
            if (mx >= b.x && mx < b.x + b.w && my >= b.y && my < b.y + b.h) {
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1f));
                b.action.run();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (ClientEvents.MENU.matches(key, scan)) {
            onClose();
            return true;
        }
        if (key >= GLFW.GLFW_KEY_1 && key <= GLFW.GLFW_KEY_6) {
            showTab(key - GLFW.GLFW_KEY_1);
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }
}
