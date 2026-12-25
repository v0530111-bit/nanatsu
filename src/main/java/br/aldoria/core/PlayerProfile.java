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
    private final long[] readyAt = new long[Power.SLOTS];   // tempo do mundo, em ticks
    private final int[] ranks = new int[Power.SLOTS];
    {
        java.util.Arrays.fill(ranks, 1);
    }
    private boolean awakened;        // não é salvo
    private long dodgeReadyAt;       // não é salvo
    public static final int AWAKEN_LEVEL = 10, AWAKEN_MIN_ENERGY = 30, DODGE_COST = 10;
    private static final double AWAKEN_DRAIN = 5;

    private Quest quest;             // missão ativa
    private int questProgress;
    private final java.util.Set<Quest> done = java.util.EnumSet.noneOf(Quest.class);

    public Quest quest() { return quest; }
    public int questProgress() { return questProgress; }
    public boolean completed(Quest q) { return done.contains(q); }
    public int completedCount() { return done.size(); }

    public boolean accept(Quest q) {
        if (race == null || q == null || quest != null || done.contains(q)) return false;
        quest = q;
        questProgress = 0;
        return true;
    }

    /** @return true se contou para a missão ativa */
    public boolean recordKill(String target) {
        if (quest == null || questProgress >= quest.goal || !quest.target.equals(target)) return false;
        questProgress++;
        return true;
    }

    public boolean canTurnIn(Quest q) {
        return q != null && q == quest && questProgress >= q.goal;
    }

    /** Conclui a missão; o XP é entregue por quem chama. */
    public boolean turnIn(Quest q) {
        if (!canTurnIn(q)) return false;
        done.add(q);
        quest = null;
        questProgress = 0;
        return true;
    }

    public void restoreQuests(Quest active, int progress, java.util.Collection<Quest> completed) {
        done.clear();
        done.addAll(completed);
        quest = active != null && !done.contains(active) ? active : null;
        questProgress = quest == null ? 0 : Math.max(0, Math.min(quest.goal, progress));
    }

    public java.util.Set<Quest> completedCopy() { return java.util.Set.copyOf(done); }

    private PlayerClass playerClass;

    public PlayerClass playerClass() { return playerClass; }

    public boolean chooseClass(PlayerClass c) {
        if (race == null || c == null || playerClass != null || level < PlayerClass.LEVEL) return false;
        playerClass = c;
        return true;
    }

    public void restoreClass(PlayerClass c) { playerClass = c; }

    public int dodgeCost() { return playerClass == PlayerClass.WANDERER ? DODGE_COST / 2 : DODGE_COST; }

    public Race race() { return race; }
    public int level() { return level; }
    public long xp() { return xp; }
    public int freePoints() { return freePoints; }
    public int stat(Stat stat) { return stats.getOrDefault(stat, 0); }
    public double energy() { return energy; }
    public long readyAt(int slot) { return readyAt[slot]; }
    public int rank(int slot) { return ranks[slot]; }
    public boolean awakened() { return awakened; }

    /** Um ponto de poder a cada 2 níveis. */
    public int powerPoints() {
        int spent = 0;
        for (int r : ranks) spent += r - 1;
        return Math.max(0, level / 2 - spent);
    }

    public boolean unlocked(int slot) {
        Power p = Power.of(race, slot);
        return p != null && level >= p.unlockLevel();
    }

    public boolean evolve(int slot) {
        if (slot < 0 || slot >= Power.SLOTS || !unlocked(slot) || powerPoints() <= 0
                || ranks[slot] >= Power.MAX_RANK) return false;
        ranks[slot]++;
        return true;
    }

    /** Dano ou cura de um poder, já com evolução, espírito e despertar. */
    public double powerStrength(int slot) {
        Power p = Power.of(race, slot);
        if (p == null) return 0;
        return p.basePower * (1 + 0.25 * (ranks[slot] - 1)) * (1 + 0.02 * stat(Stat.SPIRIT)) * (awakened ? 1.35 : 1)
                * (playerClass == null ? 1 : playerClass.power);
    }

    /** @return false se não puder despertar agora */
    public boolean toggleAwakening() {
        if (awakened) {
            awakened = false;
            return true;
        }
        if (race == null || level < AWAKEN_LEVEL || energy < AWAKEN_MIN_ENERGY) return false;
        awakened = true;
        return true;
    }

    /** Cobra energia de armas. */
    public boolean spendEnergy(double cost) {
        if (race == null || energy < cost) return false;
        energy -= cost;
        return true;
    }

    /** Reaplica a energia salva depois que a classe foi restaurada. */
    public void setSavedEnergy(double value) { energy = Math.max(0, Math.min(maxEnergy(), value)); }

    public void refill() { energy = maxEnergy(); }

    /** Multiplicador de dano das armas especiais. */
    public double weaponScale() {
        return (1 + 0.02 * stat(Stat.SPIRIT)) * (awakened ? 1.35 : 1)
                * (playerClass == null ? 1 : playerClass.power);
    }

    public boolean dodge(long now) {
        if (race == null || now < dodgeReadyAt || energy < dodgeCost()) return false;
        energy -= dodgeCost();
        dodgeReadyAt = now + 20;
        return true;
    }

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
        return race == null ? 1 : race.healthMultiplier * (1 + 0.02 * stat(Stat.VITALITY))
                * (playerClass == null ? 1 : playerClass.health);
    }

    public double damageBonusMultiplier() {
        return race == null ? 1 : race.damageMultiplier * (1 + 0.02 * stat(Stat.STRENGTH)) * (awakened ? 1.35 : 1)
                * (playerClass == null ? 1 : playerClass.damage);
    }

    public double speedBonusMultiplier() {
        return race == null ? 1 : race.speedMultiplier * (1 + 0.003 * stat(Stat.AGILITY)) * (awakened ? 1.15 : 1)
                * (playerClass == null ? 1 : playerClass.speed);
    }

    public double maxEnergy() {
        return race == null ? 0 : race.baseEnergy + 2 * (level - 1) + 4 * stat(Stat.SPIRIT)
                + (playerClass == null ? 0 : playerClass.energy);
    }

    /** Regenera energia; desperto, a energia é drenada até o despertar acabar. */
    public void regenerate(double seconds) {
        if (race == null || seconds <= 0) return;
        if (awakened) {
            energy = Math.max(0, energy - AWAKEN_DRAIN * seconds);
            if (energy == 0) awakened = false;
            return;
        }
        double perSecond = race.energyPerSecond * (1 + 0.02 * stat(Stat.SPIRIT));
        energy = Math.min(maxEnergy(), energy + perSecond * seconds);
    }

    public enum UseResult { OK, NO_RACE, LOCKED, COOLDOWN, NO_ENERGY }

    /** Cobra energia e inicia a recarga, somente se o uso for válido. */
    public UseResult usePower(int slot, long now) {
        if (race == null) return UseResult.NO_RACE;
        if (slot < 0 || slot >= Power.SLOTS || !unlocked(slot)) return UseResult.LOCKED;
        Power p = Power.of(race, slot);
        if (now < readyAt[slot]) return UseResult.COOLDOWN;
        if (energy < p.cost) return UseResult.NO_ENERGY;
        energy -= p.cost;
        readyAt[slot] = now + p.cooldownTicks;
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
                        double energy, long[] savedReadyAt, int[] savedRanks) {
        this.race = race;
        playerClass = null;
        this.level = Math.max(1, Math.min(MAX_LEVEL, level));
        this.xp = Math.max(0, xp);
        this.freePoints = Math.max(0, freePoints);
        stats.clear();
        saved.forEach((s, v) -> stats.put(s, Math.max(0, Math.min(MAX_STAT, v))));
        awakened = false;
        for (int i = 0; i < Power.SLOTS; i++) {
            readyAt[i] = i < savedReadyAt.length ? Math.max(0, savedReadyAt[i]) : 0;
            ranks[i] = i < savedRanks.length ? Math.max(1, Math.min(Power.MAX_RANK, savedRanks[i])) : 1;
        }
        this.energy = Math.max(0, Math.min(maxEnergy(), energy));
        restoreQuests(null, 0, java.util.List.of());
    }

    /** Usado só pelo cliente para espelhar o servidor. */
    public void mirrorAwakened(boolean value) { awakened = value; }

    public void copyFrom(PlayerProfile o) {
        restore(o.race, o.level, o.xp, o.freePoints, o.stats, o.energy, o.readyAt.clone(), o.ranks.clone());
        restoreQuests(o.quest, o.questProgress, o.done);
        playerClass = o.playerClass;
        energy = Math.min(maxEnergy(), o.energy);
        dodgeReadyAt = 0;
    }

    public int[] ranksCopy() { return ranks.clone(); }
    public long[] readyAtCopy() { return readyAt.clone(); }

    public void reset() {
        restore(null, 1, 0, 0, Map.of(), 0, new long[0], new int[0]);
    }
}
