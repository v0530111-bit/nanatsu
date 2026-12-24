package br.aldoria.forge;

import br.aldoria.core.HeroType;
import br.aldoria.core.PlayerProfile;
import br.aldoria.core.Quest;
import br.aldoria.forge.entity.Hero;
import br.aldoria.forge.registry.ModContent;
import net.minecraft.advancements.Advancement;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

/** Aceitar e entregar missões, sempre validado no servidor. */
public final class Quests {
    public static void interact(ServerPlayer player, int entityId, boolean turnIn) {
        Entity entity = player.level().getEntity(entityId);
        if (!(entity instanceof Hero hero) || !player.isAlive() || player.distanceTo(hero) > 8) return;
        PlayerProfile p = Actions.profile(player);
        Quest quest = Quest.of(hero.heroType());
        if (turnIn) turnIn(player, p, quest);
        else if (p.accept(quest)) {
            say(player, "aldoria.quest.accepted", quest);
            sound(player);
        } else {
            player.displayClientMessage(Component.translatable(
                    p.race() == null ? "aldoria.race.none" : "aldoria.quest.busy"), true);
        }
        Actions.sync(player, p);
    }

    private static void turnIn(ServerPlayer player, PlayerProfile p, Quest quest) {
        if (!p.turnIn(quest)) return;
        var item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(quest.reward));
        if (item != null) {
            ItemStack stack = new ItemStack(item, quest.rewardCount);
            if (!player.getInventory().add(stack)) player.drop(stack, false);
        }
        GameEvents.grantXp(player, p, quest.xp);
        say(player, "aldoria.quest.done", quest);
        sound(player);
        award(player, "primeira_missao");
        if (p.completedCount() == HeroType.values().length) award(player, "todas_missoes");
    }

    static void kill(ServerPlayer player, PlayerProfile p, Entity victim) {
        var key = ForgeRegistries.ENTITY_TYPES.getKey(victim.getType());
        if (key == null || !p.recordKill(key.getPath())) return;
        player.displayClientMessage(Component.translatable("aldoria.quest.progress",
                p.questProgress(), p.quest().goal), true);
        Actions.sync(player, p);
    }

    public static void award(ServerPlayer player, String id) {
        Advancement advancement = player.server.getAdvancements()
                .getAdvancement(new ResourceLocation(AldoriaMod.MODID, id));
        if (advancement != null) player.getAdvancements().award(advancement, "done");
    }

    private static void say(ServerPlayer player, String key, Quest quest) {
        player.sendSystemMessage(Component.translatable(key,
                Component.translatable("aldoria.quest." + quest.id() + ".title")));
    }

    private static void sound(ServerPlayer player) {
        player.playNotifySound(ModContent.SOUND_QUEST.get(), SoundSource.PLAYERS, 1, 1);
    }
}
