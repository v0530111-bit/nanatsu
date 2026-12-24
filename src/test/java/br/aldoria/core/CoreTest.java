package br.aldoria.core;

public final class CoreTest {
    private static int checks;

    private static void check(boolean ok, String what) {
        checks++;
        if (!ok) throw new AssertionError(what);
    }

    public static void main(String[] args) {
        PlayerProfile p = new PlayerProfile();
        check(p.useAbility(0) == PlayerProfile.UseResult.NO_RACE, "sem raça não usa habilidade");
        check(p.combatPower() == 0, "sem raça não tem poder");
        check(p.chooseRace(Race.GIANT), "escolhe raça");
        check(!p.chooseRace(Race.FAIRY), "raça é definitiva");
        check(p.energy() == 80, "energia inicial");

        check(p.addXp(99) == 0 && p.level() == 1, "XP insuficiente");
        check(p.addXp(1) == 1 && p.level() == 2 && p.xp() == 0, "sobe ao nível 2");
        check(p.freePoints() == 3, "ganha pontos");
        check(!p.spend(Stat.STRENGTH, 4), "não gasta mais do que tem");
        check(!p.spend(Stat.STRENGTH, -1), "rejeita negativo");
        long before = p.combatPower();
        check(p.spend(Stat.STRENGTH, 3) && p.combatPower() > before, "força aumenta poder");

        check(p.useAbility(1000) == PlayerProfile.UseResult.OK, "usa habilidade");
        check(p.useAbility(1001) == PlayerProfile.UseResult.COOLDOWN, "respeita recarga");
        check(p.useAbility(1800) == PlayerProfile.UseResult.OK, "recarga termina");
        check(p.useAbility(2600) == PlayerProfile.UseResult.NO_ENERGY, "energia limita");
        p.regenerate(10_000);
        check(p.energy() == p.maxEnergy(), "regeneração respeita o máximo");

        PlayerProfile copy = new PlayerProfile();
        copy.copyFrom(p);
        check(copy.race() == Race.GIANT && copy.combatPower() == p.combatPower(), "cópia na morte");

        p.addXp(Long.MAX_VALUE / 4);
        check(p.level() == PlayerProfile.MAX_LEVEL && p.xp() == 0, "nível máximo");
        check(p.addXp(10) == 0, "sem XP após o máximo");
        for (Race r : Race.values()) check(Race.byId(r.id) == r, "id de raça " + r);
        p.reset();
        check(p.race() == null && p.level() == 1, "reinício");
        System.out.println("OK: " + checks + " verificacoes");
    }
}
