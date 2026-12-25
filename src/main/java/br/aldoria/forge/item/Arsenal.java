package br.aldoria.forge.item;

import br.aldoria.core.PlayerProfile;
import br.aldoria.forge.combat.Combat;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Recarga própria de cada habilidade de arma (a de um botão não trava a do outro). */
public final class Arsenal {
    private static final Map<String, Long> READY = new HashMap<>();

    /** Cobra energia e inicia a recarga. @return o perfil, ou null se não puder usar agora */
    public static PlayerProfile use(ServerPlayer player, String ability, int cost, int cooldown) {
        String key = player.getUUID() + ":" + ability;
        long now = player.level().getGameTime();
        long left = READY.getOrDefault(key, 0L) - now;
        if (left > 0 && left <= cooldown) {
            player.displayClientMessage(Component.translatable("aldoria.weapon.cooldown", (left + 19) / 20), true);
            return null;
        }
        PlayerProfile profile = Combat.pay(player, cost);
        if (profile != null) READY.put(key, now + cooldown);
        return profile;
    }

    public static void forget(UUID player) {
        READY.keySet().removeIf(k -> k.startsWith(player.toString()));
    }
}
