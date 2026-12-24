package br.aldoria.core;

/** Uma missão por herói: derrotar alvos em troca de XP e item. */
public enum Quest {
    FORGE(HeroType.ISAURA, "zombie", 5, 150, "aldoria:lamina_crepusculo", 1),
    BELLS(HeroType.TOBIAS, "skeleton", 5, 200, "minecraft:amethyst_shard", 8),
    TIDES(HeroType.NAYELI, "spider", 5, 200, "minecraft:diamond", 3),
    TOWER(HeroType.BORUN, "sombra", 4, 300, "aldoria:martelo_abalo", 1),
    MAPS(HeroType.SEFA, "acolito", 3, 350, "aldoria:selo_eclipse", 1),
    HIVE(HeroType.LIRI, "sombra", 8, 400, "aldoria:vesper", 1),
    VERDICT(HeroType.VHAROK, "regente", 1, 2000, "minecraft:netherite_ingot", 2);

    public final HeroType giver;
    public final String target, reward;
    public final int goal, xp, rewardCount;

    Quest(HeroType giver, String target, int goal, int xp, String reward, int rewardCount) {
        this.giver = giver;
        this.target = target;
        this.goal = goal;
        this.xp = xp;
        this.reward = reward;
        this.rewardCount = rewardCount;
    }

    public static Quest of(HeroType hero) {
        for (Quest q : values()) if (q.giver == hero) return q;
        return null;
    }

    public String id() {
        return giver.id;
    }

    public static Quest byId(String id) {
        for (Quest q : values()) if (q.id().equals(id)) return q;
        return null;
    }
}
