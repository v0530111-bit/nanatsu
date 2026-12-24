package br.aldoria.core;

/** Classes, escolhidas a partir do nível 5. */
public enum PlayerClass {
    //        id          vida  dano  veloc. energia poder
    WARRIOR ("guerreiro", 1.00, 1.15, 1.00,  0,  1.00),
    MAGE    ("mago",      1.00, 1.00, 1.00, 40,  1.20),
    GUARDIAN("guardiao",  1.20, 1.00, 1.00,  0,  1.00),
    WANDERER("andarilho", 1.00, 1.00, 1.08,  0,  1.00);

    public static final int LEVEL = 5;
    public final String id;
    public final double health, damage, speed, power;
    public final int energy;

    PlayerClass(String id, double health, double damage, double speed, int energy, double power) {
        this.id = id;
        this.health = health;
        this.damage = damage;
        this.speed = speed;
        this.energy = energy;
        this.power = power;
    }

    public static PlayerClass byId(String id) {
        for (PlayerClass c : values()) if (c.id.equals(id)) return c;
        return null;
    }
}
