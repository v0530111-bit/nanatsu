package br.aldoria.forge.client;

import br.aldoria.core.PlayerProfile;
import br.aldoria.forge.ProfileProvider;
import net.minecraft.Util;
import net.minecraft.nbt.CompoundTag;

/** Espelho local do perfil, só para desenhar. */
public final class ClientProfile {
    static final PlayerProfile DATA = new PlayerProfile();
    private static long readyAtMillis;

    public static void accept(CompoundTag tag, long cooldownTicks) {
        if (tag == null) return;
        ProfileProvider.load(DATA, tag);
        readyAtMillis = Util.getMillis() + cooldownTicks * 50;
    }

    static double cooldownSeconds() {
        return Math.max(0, readyAtMillis - Util.getMillis()) / 1000.0;
    }
}
