package br.aldoria.forge.client;

import br.aldoria.core.HeroType;
import br.aldoria.core.PlayerProfile;
import br.aldoria.core.Quest;
import br.aldoria.forge.entity.Hero;
import br.aldoria.forge.net.ActionPacket;
import br.aldoria.forge.net.Network;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

/** Conversa com um herói: retrato, fala escrita aos poucos e missão. */
public final class DialogScreen extends Screen {
    private final Hero hero;
    private final Quest quest;
    private final long opened = Util.getMillis();
    private Gilded action;

    private DialogScreen(Hero hero) {
        super(hero.getDisplayName());
        this.hero = hero;
        this.quest = Quest.of(hero.heroType());
    }

    public static void open(int entityId) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.level.getEntity(entityId) instanceof Hero hero) mc.setScreen(new DialogScreen(hero));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private int left() { return (width - Math.min(360, width - 16)) / 2; }
    private int top() { return height - 150; }

    @Override
    protected void init() {
        action = addRenderableWidget(new Gilded(left() + 104, height - 30, 120, Component.empty(), this::choose));
        addRenderableWidget(new Gilded(left() + 232, height - 30, 100,
                Component.translatable("aldoria.quest.close"), this::onClose));
    }

    private static final class Gilded extends AbstractButton {
        private final Runnable press;
        private float glow;

        Gilded(int x, int y, int w, Component label, Runnable press) {
            super(x, y, w, 20, label);
            this.press = press;
        }

        @Override
        public void onPress() {
            press.run();
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            glow += ((isHoveredOrFocused() && active ? 1 : 0) - glow) * 0.2f;
            int x = getX(), y = getY(), lift = (int) (glow * 40);
            g.fillGradient(x, y, x + width, y + height, active ? 0xFF4A3770 + (lift << 16 | lift << 8 | lift) : 0xFF2A2633,
                    active ? 0xFF2C2146 : 0xFF1F1C26);
            g.renderOutline(x, y, width, height, active ? 0xFFE8C46A : 0xFF55505F);
            if (glow > 0.05f) g.renderOutline(x - 2, y - 2, width + 4, height + 4, (int) (glow * 120) << 24 | 0xFFD98A);
            g.drawCenteredString(Minecraft.getInstance().font, getMessage(), x + width / 2, y + 6,
                    active ? 0xFFF2EBDD : 0xFF9C94AD);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }

    private void choose() {
        PlayerProfile p = ClientProfile.DATA;
        Network.toServer(p.canTurnIn(quest) ? ActionPacket.turnIn(hero.getId()) : ActionPacket.accept(hero.getId()));
    }

    @Override
    public void tick() {
        if (!hero.isAlive() || minecraft.player == null || minecraft.player.distanceTo(hero) > 8) onClose();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        PlayerProfile p = ClientProfile.DATA;
        HeroType type = hero.heroType();
        int color = 0xFF000000 | type.color;
        float open = Math.min(1, (Util.getMillis() - opened) / 250f);
        int x = left(), w = Math.min(360, width - 16), y = top() + Math.round((1 - open) * (1 - open) * 60);

        g.fillGradient(0, height - 200, width, height, 0x00000000, 0xC0000000);
        g.fillGradient(x, y, x + w, height - 4, 0xF0241C36, 0xF00E0B15);
        g.renderOutline(x, y, w, height - 4 - y, 0xFFE8C46A);
        g.fill(x + 3, y + 3, x + 95, height - 7, 0x80000000);
        g.renderOutline(x + 3, y + 3, 92, height - 10 - y, color);
        Component name = hero.getCustomName();
        hero.setCustomName(null);
        hero.setCustomNameVisible(false);
        InventoryScreen.renderEntityInInventoryFollowsMouse(g, x + 49, height - 14, 54,
                x + 49 - mouseX, height - 100 - mouseY, hero);
        hero.setCustomName(name);
        hero.setCustomNameVisible(true);

        g.drawString(font, title, x + 104, y + 8, color, true);
        g.fill(x + 104, y + 20, x + w - 8, y + 21, color);

        boolean done = p.completed(quest), mine = p.quest() == quest, other = p.quest() != null && !mine;
        Component speech = Component.translatable(done ? "aldoria.quest.finished"
                : "aldoria.quest." + quest.id() + ".text");
        int shown = (int) ((Util.getMillis() - opened) / 22);
        String text = speech.getString();
        int line = y + 26;
        for (FormattedCharSequence row : font.split(Component.literal(text.substring(0, Math.min(shown, text.length()))),
                w - 116)) {
            g.drawString(font, row, x + 104, line, 0xFFF2EBDD, false);
            line += 10;
        }
        if (!done) {
            var item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(quest.reward));
            Component target = Component.translatable("aldoria.target." + quest.target);
            g.drawString(font, Component.translatable("aldoria.quest." + quest.id() + ".title"),
                    x + 104, y + 58, 0xFFE8C46A, true);
            g.drawString(font, Component.translatable("aldoria.quest.goal", target, quest.goal),
                    x + 104, y + 70, 0xFF9C94AD, false);
            if (item != null) {
                ItemStack reward = new ItemStack(item);
                g.renderItem(reward, x + 104, y + 82);
                g.drawString(font, Component.translatable("aldoria.quest.reward", quest.xp), x + 124, y + 82,
                        0xFF9C94AD, false);
                g.drawString(font, Component.literal(quest.rewardCount + "x ").append(reward.getHoverName()),
                        x + 124, y + 92, 0xFFF2EBDD, false);
            }
        }
        if (mine && !p.canTurnIn(quest)) {
            g.drawString(font, Component.translatable("aldoria.quest.wait", p.questProgress(), quest.goal),
                    x + 104, y + 106, color, false);
        } else if (other && !done) {
            g.drawString(font, Component.translatable("aldoria.quest.other"), x + 104, y + 106, 0xFFFF8A7A, false);
        }

        action.visible = !done;
        action.active = p.race() != null && (p.canTurnIn(quest) || p.quest() == null);
        action.setMessage(Component.translatable(mine ? "aldoria.quest.turnin" : "aldoria.quest.accept"));
        super.render(g, mouseX, mouseY, partialTick);
    }
}
