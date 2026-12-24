package br.aldoria.core;

import java.util.EnumMap;
import java.util.Map;

/** Estado de RPG de um jogador. Não depende do Minecraft. */
public final class PlayerProfile {
    public static final int MAX_LEVEL = 100;
    public static final int POINTS_PER_LEVEL = 3;
    public static final int MAX_STAT = 100;

    private Race race;               // null = ainda não escolheu
    private int level = 1;
    private long xp;
    private int freePoints;
    private final Map<Stat, Integer> stats = new EnumMap<>(Stat.class);
    private double energy;
    private long abilityReadyAt;     // tempo do mundo, em ticks

    public Race race() { return race; }
    public int level() { return level; }
    public long xp() { return xp; }
    public int freePoints() { return freePoints; }
    public int stat(Stat stat) { return stats.getOrDefault(stat, 0); }
    public double energy() { return energy; }
    public long abilityReadyAt() { return abilityReadyAt; }

    /** A raça só pode ser escolhida uma vez. */
    public boolean chooseRace(Race chosen) {
        if (race != null || chosen == null) return false;
        race = chosen;
        energy = maxEnergy();
        return true;
    }

    public static long xpToNext(int level) {
        return Math.round(50 * Math.pow(level, 1.6)) + 50;
    }

    /** @return quantos níveis foram ganhos */
    public int addXp(long amount) {
        if (amount <= 0 || level >= MAX_LEVEL) return 0;
        xp += amount;
        int gained = 0;
        while (level < MAX_LEVEL && xp >= xpToNext(level)) {
            xp -= xpToNext(level);
            level++;
            gained++;
            freePoints += POINTS_PER_LEVEL;
        }
        if (level >= MAX_LEVEL) xp = 0;
        return gained;
    }

    public boolean spend(Stat stat, int points) {
        if (stat == null || points <= 0 || points > freePoints || points > MAX_STAT - stat(stat)) return false;
        freePoints -= points;
        stats.merge(stat, points, Integer::sum);
        return true;
    }

    public double healthBonusMultiplier() {
        return race == null ? 1 : race.healthMultiplier * (1 + 0.02 * stat(Stat.VITALITY));
    }

    public double damageBonusMultiplier() {
        return race == null ? 1 : race.damageMultiplier * (1 + 0.02 * stat(Stat.STRENGTH));
    }

    public double speedBonusMultiplier() {
        return race == null ? 1 : race.speedMultiplier * (1 + 0.003 * stat(Stat.AGILITY));
    }

    public double maxEnergy() {
        return race == null ? 0 : race.baseEnergy + 2 * (level - 1) + 4 * stat(Stat.SPIRIT);
    }

    public void regenerate(double seconds) {
        if (race == null || seconds <= 0) return;
        double perSecond = race.energyPerSecond * (1 + 0.02 * stat(Stat.SPIRIT));
        energy = Math.min(maxEnergy(), energy + perSecond * seconds);
    }

    public enum UseResult { OK, NO_RACE, COOLDOWN, NO_ENERGY }

    /** Cobra energia e inicia a recarga, somente se o uso for válido. */
    public UseResult useAbility(long now) {
        if (race == null) return UseResult.NO_RACE;
        if (now < abilityReadyAt) return UseResult.COOLDOWN;
        if (energy < race.abilityCost) return UseResult.NO_ENERGY;
        energy -= race.abilityCost;
        abilityReadyAt = now + race.abilityCooldownTicks;
        return UseResult.OK;
    }

    public long combatPower() {
        if (race == null) return 0;
        double base = 100 + 25 * (level - 1);
        for (Stat s : Stat.values()) base += 12 * stat(s);
        return Math.round(base * healthBonusMultiplier() * damageBonusMultiplier() * speedBonusMultiplier());
    }

    /** Restaura dados salvos, limitando valores inválidos. */
    public void restore(Race race, int level, long xp, int freePoints, Map<Stat, Integer> saved,
                        double energy, long abilityReadyAt) {
        this.race = race;
        this.level = Math.max(1, Math.min(MAX_LEVEL, level));
        this.xp = Math.max(0, xp);
        this.freePoints = Math.max(0, freePoints);
        stats.clear();
        saved.forEach((s, v) -> stats.put(s, Math.max(0, Math.min(MAX_STAT, v))));
        this.energy = Math.max(0, Math.min(maxEnergy(), energy));
        this.abilityReadyAt = Math.max(0, abilityReadyAt);
    }

    public void copyFrom(PlayerProfile o) {
        restore(o.race, o.level, o.xp, o.freePoints, o.stats, o.energy, o.abilityReadyAt);
    }

    public void reset() {
        restore(null, 1, 0, 0, Map.of(), 0, 0);
    }
}
