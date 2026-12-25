package br.aldoria.core;

/** Poderes: cinco por raça, liberados por nível. */
public enum Power {
    //          id              raça         slot kind        custo recarga base
    RESOLVE   ("determinacao",  Race.HUMAN,     0, Kind.BUFF,  30,  600,  0),
    CRESCENT  ("corte",         Race.HUMAN,     1, Kind.BEAM,  25,  100,  9),
    WARCRY    ("grito",         Race.HUMAN,     2, Kind.BURST, 45,  300, 10),

    DARKPULSE ("pulso",         Race.DEMON,     0, Kind.BURST, 40,  300,  8),
    PITCHLANCE("lanca",         Race.DEMON,     1, Kind.BEAM,  30,  120, 10),
    ABYSSSTEP ("passo",         Race.DEMON,     2, Kind.DASH,  35,  160, 12),

    GRACE     ("graca",         Race.CELESTIAL, 0, Kind.HEAL,  45,  600,  8),
    DAWNRAY   ("alvorecer",     Race.CELESTIAL, 1, Kind.BEAM,  35,  140, 10),
    LIGHTSEAL ("selo",          Race.CELESTIAL, 2, Kind.BURST, 55,  400, 11),

    POLLEN    ("polen",         Race.FAIRY,     0, Kind.LEAP,  30,  200,  0),
    THORNS    ("espinhos",      Race.FAIRY,     1, Kind.BEAM,  25,   80,  6),
    GARDEN    ("jardim",        Race.FAIRY,     2, Kind.HEAL,  60,  700, 10),

    QUAKE     ("tremor",        Race.GIANT,     0, Kind.BURST, 35,  300,  7),
    BOULDER   ("rocha",         Race.GIANT,     1, Kind.BEAM,  30,  160, 12),
    STONESKIN ("pedra",         Race.GIANT,     2, Kind.BUFF,  40,  800,  0),

    THIRST    ("sede",          Race.VAMPIRE,   0, Kind.BUFF,  40,  700,  0),
    REDCLAW   ("garra",         Race.VAMPIRE,   1, Kind.BEAM,  30,  120,  8),
    MIST      ("nevoa",         Race.VAMPIRE,   2, Kind.DASH,  35,  240,  7),

    STEELRAIN ("chuva_aco",     Race.HUMAN,     3, Kind.RAIN,   55, 360,  8),
    BANNER    ("estandarte",    Race.HUMAN,     4, Kind.FIELD,  70, 900,  4),
    RIFTS     ("fendas",        Race.DEMON,     3, Kind.VOLLEY, 45, 240,  8),
    CATACLYSM ("cataclismo",    Race.DEMON,     4, Kind.RAIN,   70, 800, 12),
    PRISM     ("prisma",        Race.CELESTIAL, 3, Kind.VOLLEY, 45, 240,  8),
    SANCTUM   ("solo_sagrado",  Race.CELESTIAL, 4, Kind.FIELD,  70, 900,  4),
    PETALS    ("enxame",        Race.FAIRY,     3, Kind.VOLLEY, 40, 200,  7),
    CYCLONE   ("ciclone",       Race.FAIRY,     4, Kind.FIELD,  65, 600,  4),
    ROCKFALL  ("desabamento",   Race.GIANT,     3, Kind.RAIN,   55, 360, 10),
    SPLIT     ("terra_partida", Race.GIANT,     4, Kind.FIELD,  65, 600,  5),
    BATS      ("revoada",       Race.VAMPIRE,   3, Kind.VOLLEY, 45, 240,  7),
    BLOODMOON ("lua_sangrenta", Race.VAMPIRE,   4, Kind.FIELD,  70, 900,  4);

    public enum Kind { BUFF, BURST, BEAM, DASH, HEAL, LEAP, RAIN, VOLLEY, FIELD }

    public static final int SLOTS = 5, MAX_RANK = 5;
    private static final int[] UNLOCK = {1, 5, 12, 18, 25};

    public final String id;
    public final Race race;
    public final int slot, cost, cooldownTicks;
    public final double basePower;
    public final Kind kind;

    Power(String id, Race race, int slot, Kind kind, int cost, int cooldown, double basePower) {
        this.id = id;
        this.race = race;
        this.slot = slot;
        this.kind = kind;
        this.cost = cost;
        this.cooldownTicks = cooldown;
        this.basePower = basePower;
    }

    public int unlockLevel() { return UNLOCK[slot]; }

    public static Power of(Race race, int slot) {
        for (Power p : values()) if (p.race == race && p.slot == slot) return p;
        return null;
    }
}
