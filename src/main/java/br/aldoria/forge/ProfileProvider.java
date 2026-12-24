package br.aldoria.forge;

import br.aldoria.core.PlayerProfile;
import br.aldoria.core.Quest;
import java.util.Arrays;
import java.util.Objects;
import java.util.stream.Collectors;
import br.aldoria.core.Race;
import br.aldoria.core.Stat;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.common.util.LazyOptional;

/** Anexa o PlayerProfile ao jogador e o salva em NBT. */
public final class ProfileProvider implements ICapabilitySerializable<CompoundTag> {
    public static final Capability<PlayerProfile> PROFILE =
            CapabilityManager.get(new CapabilityToken<PlayerProfile>() {});

    private final PlayerProfile profile = new PlayerProfile();
    private LazyOptional<PlayerProfile> optional = LazyOptional.of(() -> profile);

    static void register(RegisterCapabilitiesEvent event) {
        event.register(PlayerProfile.class);
    }

    void invalidate() {
        optional.invalidate();
        // o Forge invalida e depois reativa o jogador ao trocar de dimensão: precisa de um novo acesso
        optional = LazyOptional.of(() -> profile);
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, Direction side) {
        return PROFILE.orEmpty(capability, optional);
    }

    @Override
    public CompoundTag serializeNBT() {
        return save(profile);
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        load(profile, tag);
    }

    public static CompoundTag save(PlayerProfile profile) {
        CompoundTag tag = new CompoundTag();
        if (profile.race() != null) tag.putString("race", profile.race().id);
        tag.putInt("level", profile.level());
        tag.putLong("xp", profile.xp());
        tag.putInt("points", profile.freePoints());
        tag.putDouble("energy", profile.energy());
        tag.putLongArray("cooldowns", profile.readyAtCopy());
        tag.putIntArray("ranks", profile.ranksCopy());
        if (profile.quest() != null) tag.putString("quest", profile.quest().id());
        if (profile.playerClass() != null) tag.putString("class", profile.playerClass().id);
        tag.putInt("questProgress", profile.questProgress());
        tag.putString("done", profile.completedCopy().stream().map(Quest::id).collect(Collectors.joining(",")));
        for (Stat stat : Stat.values()) tag.putInt(stat.id, profile.stat(stat));
        return tag;
    }

    public static void load(PlayerProfile profile, CompoundTag tag) {
        Map<Stat, Integer> stats = new EnumMap<>(Stat.class);
        for (Stat stat : Stat.values()) stats.put(stat, tag.getInt(stat.id));
        profile.restore(Race.byId(tag.getString("race")), tag.getInt("level"), tag.getLong("xp"),
                tag.getInt("points"), stats, tag.getDouble("energy"), tag.getLongArray("cooldowns"), tag.getIntArray("ranks"));
        profile.restoreClass(br.aldoria.core.PlayerClass.byId(tag.getString("class")));
        profile.setSavedEnergy(tag.getDouble("energy"));
        profile.restoreQuests(Quest.byId(tag.getString("quest")), tag.getInt("questProgress"),
                Arrays.stream(tag.getString("done").split(",")).map(Quest::byId).filter(Objects::nonNull).toList());
    }
}
