package br.aldoria.core;

/** Os sete heróis de Aldoria. */
public enum HeroType {
    ISAURA("isaura", 0xFF9A4A), TOBIAS("tobias", 0xF0D060), NAYELI("nayeli", 0x4AC8E8), BORUN("borun", 0x8FBF6A),
    SEFA("sefa", 0xE0475B), LIRI("liri", 0x9BE05A), VHAROK("vharok", 0xA860E0);

    public final String id;
    public final int color;

    HeroType(String id, int color) {
        this.id = id;
        this.color = color;
    }

    public static HeroType byIndex(int i) {
        return values()[Math.floorMod(i, values().length)];
    }
}
