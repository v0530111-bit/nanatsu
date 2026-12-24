package br.aldoria.core;

/** Atributos que o jogador melhora com pontos. */
public enum Stat {
    STRENGTH("forca"), VITALITY("vitalidade"), AGILITY("agilidade"), SPIRIT("espirito");

    public final String id;
    Stat(String id) { this.id = id; }

    public static Stat byId(String id) {
        for (Stat stat : values()) if (stat.id.equals(id)) return stat;
        return null;
    }
}
