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
import net.minecraft.client.gui.components.Button;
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
    private Button action;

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
        action = addRenderableWidget(Button.builder(Component.empty(), b -> choose())
                .bounds(left() + 104, height - 30, 120, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("aldoria.quest.close"), b -> onClose())
                .bounds(left() + 232, height - 30, 100, 20).build());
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
        InventoryScreen.renderEntityInInventoryFollowsMouse(g, x + 49, height - 14, 54,
                x + 49 - mouseX, height - 100 - mouseY, hero);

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
                g.drawString(font, Component.translatable("aldoria.quest.reward", quest.xp, quest.rewardCount,
                        reward.getHoverName()), x + 124, y + 86, 0xFF9C94AD, false);
            }
        }
        if (mine && !p.canTurnIn(quest)) {
            g.drawString(font, Component.translatable("aldoria.quest.wait", p.questProgress(), quest.goal),
                    x + 104, y + 102, color, false);
        } else if (other && !done) {
            g.drawString(font, Component.translatable("aldoria.quest.other"), x + 104, y + 102, 0xFFFF8A7A, false);
        }

        action.visible = !done;
        action.active = p.race() != null && (p.canTurnIn(quest) || p.quest() == null);
        action.setMessage(Component.translatable(mine ? "aldoria.quest.turnin" : "aldoria.quest.accept"));
        super.render(g, mouseX, mouseY, partialTick);
    }
}
