package br.aldoria.core;

/** Raças jogáveis: multiplicadores base e habilidade ativa. */
public enum Race {
    //       id          vida  dano  veloc. energia regen  custo recarga(ticks)
    HUMAN   ("humano",    1.00, 1.00, 1.00,  100,    2.0,   30,   600),
    DEMON   ("demonio",   1.05, 1.15, 1.00,  110,    1.8,   40,   900),
    CELESTIAL("celestial",0.95, 1.00, 1.00,  140,    2.5,   45,   900),
    FAIRY   ("fada",      0.75, 0.90, 1.10,  160,    3.0,   35,   500),
    GIANT   ("gigante",   1.50, 1.20, 0.85,   80,    1.5,   35,   800),
    VAMPIRE ("vampiro",   0.95, 1.05, 1.08,  100,    2.0,   40,   700);

    public final String id;
    public final double healthMultiplier, damageMultiplier, speedMultiplier;
    public final int baseEnergy;
    public final double energyPerSecond;
    public final int abilityCost, abilityCooldownTicks;

    Race(String id, double health, double damage, double speed, int energy, double regen, int cost, int cooldown) {
        this.id = id;
        this.healthMultiplier = health;
        this.damageMultiplier = damage;
        this.speedMultiplier = speed;
        this.baseEnergy = energy;
        this.energyPerSecond = regen;
        this.abilityCost = cost;
        this.abilityCooldownTicks = cooldown;
    }

    public static Race byId(String id) {
        for (Race race : values()) if (race.id.equals(id)) return race;
        return null;
    }
}
