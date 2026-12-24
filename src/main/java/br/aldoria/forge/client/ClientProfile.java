package br.aldoria.forge.client;

import br.aldoria.core.PlayerProfile;
import br.aldoria.core.Power;
import br.aldoria.forge.ProfileProvider;
import net.minecraft.Util;
import net.minecraft.nbt.CompoundTag;

/** Espelho local do perfil, só para desenhar. */
public final class ClientProfile {
    static final PlayerProfile DATA = new PlayerProfile();
    private static final long[] READY_AT = new long[Power.SLOTS];

    public static void accept(CompoundTag tag, long[] cooldownTicks, boolean awakened) {
        if (tag == null) return;
        ProfileProvider.load(DATA, tag);
        DATA.mirrorAwakened(awakened);
        for (int i = 0; i < Power.SLOTS && i < cooldownTicks.length; i++) {
            READY_AT[i] = Util.getMillis() + cooldownTicks[i] * 50;
        }
    }

    static double cooldownSeconds(int slot) {
        return Math.max(0, READY_AT[slot] - Util.getMillis()) / 1000.0;
    }
}
