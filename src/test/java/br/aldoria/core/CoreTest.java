package br.aldoria.core;

public final class CoreTest {
    private static int checks;

    private static void check(boolean ok, String what) {
        checks++;
        if (!ok) throw new AssertionError(what);
    }

    public static void main(String[] args) {
        PlayerProfile p = new PlayerProfile();
        check(p.usePower(0, 0) == PlayerProfile.UseResult.NO_RACE, "sem raça não usa habilidade");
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

        check(p.usePower(1, 1000) == PlayerProfile.UseResult.LOCKED, "poder 2 bloqueado");
        check(p.usePower(0, 1000) == PlayerProfile.UseResult.OK, "usa poder");
        check(p.usePower(0, 1001) == PlayerProfile.UseResult.COOLDOWN, "respeita recarga");
        check(p.usePower(0, 1300) == PlayerProfile.UseResult.OK, "recarga termina");
        check(p.usePower(0, 1600) == PlayerProfile.UseResult.NO_ENERGY, "energia limita");
        p.regenerate(10_000);
        check(p.energy() == p.maxEnergy(), "regeneração respeita o máximo");
        check(!p.toggleAwakening(), "despertar exige nível");
        check(p.powerPoints() == 1 && p.evolve(0) && p.rank(0) == 2 && !p.evolve(0), "evolução");
        check(p.dodge(0) && !p.dodge(1), "esquiva tem recarga");
        p.addXp(1_000_000);
        p.regenerate(10_000);
        long normal = p.combatPower();
        check(p.toggleAwakening() && p.combatPower() > normal, "despertar fortalece");
        p.regenerate(10_000);
        check(!p.awakened(), "despertar acaba sem energia");
        for (Race r : Race.values())
            for (int i = 0; i < Power.SLOTS; i++) check(Power.of(r, i) != null, "poder " + r + " " + i);

        p.refill();
        check(p.spendEnergy(10) && !p.spendEnergy(1_000_000), "energia das armas");

        PlayerProfile copy = new PlayerProfile();
        copy.copyFrom(p);
        check(copy.race() == Race.GIANT && copy.combatPower() == p.combatPower(), "cópia na morte");

        p.addXp(Long.MAX_VALUE / 4);
        check(p.level() == PlayerProfile.MAX_LEVEL && p.xp() == 0, "nível máximo");
        check(p.addXp(10) == 0, "sem XP após o máximo");
        for (Race r : Race.values()) check(Race.byId(r.id) == r, "id de raça " + r);
        check(p.accept(Quest.FORGE) && !p.accept(Quest.BELLS), "uma missão por vez");
        check(!p.recordKill("spider") && !p.turnIn(Quest.FORGE), "missão incompleta");
        for (int i = 0; i < 5; i++) check(p.recordKill("zombie"), "conta alvo");
        check(!p.recordKill("zombie") && p.turnIn(Quest.FORGE) && !p.accept(Quest.FORGE), "entrega única");
        PlayerProfile after = new PlayerProfile();
        after.copyFrom(p);
        check(after.completed(Quest.FORGE), "missões sobrevivem à morte");
        for (HeroType h : HeroType.values()) check(Quest.of(h) != null, "missão de " + h);
        check(p.chooseClass(PlayerClass.MAGE) && !p.chooseClass(PlayerClass.WARRIOR), "classe definitiva");
        p.refill();
        PlayerProfile mage = new PlayerProfile();
        mage.copyFrom(p);
        check(mage.playerClass() == PlayerClass.MAGE && mage.energy() == p.energy(), "classe e energia na morte");
        p.reset();
        check(p.playerClass() == null, "reinício limpa classe");
        check(p.completedCount() == 0, "reinício limpa missões");
        check(p.race() == null && p.level() == 1, "reinício");
        System.out.println("OK: " + checks + " verificacoes");
    }
}
