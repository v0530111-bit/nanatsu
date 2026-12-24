package br.aldoria.forge;

import br.aldoria.core.HeroType;
import br.aldoria.core.PlayerProfile;
import br.aldoria.forge.entity.Hero;
import br.aldoria.core.Power;
import br.aldoria.core.Race;
import br.aldoria.core.Stat;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** /aldoria: controles provisórios até existir a interface (etapa 11). */
final class AldoriaCommands {

    static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        var root = Commands.literal("aldoria");

        for (Race race : Race.values()) {
            root.then(Commands.literal("raca").then(Commands.literal(race.id)
                    .executes(ctx -> choose(ctx, race))));
        }
        for (br.aldoria.core.PlayerClass c : br.aldoria.core.PlayerClass.values()) {
            root.then(Commands.literal("classe").then(Commands.literal(c.id)
                    .executes(ctx -> report(ctx, Actions.chooseClass(ctx.getSource().getPlayerOrException(), c)))));
        }
        for (String place : new String[] {"abismo", "veu", "mundo"}) {
            root.then(Commands.literal("viajar").requires(s -> s.hasPermission(2))
                    .then(Commands.literal(place).executes(ctx -> {
                        Travel.to(ctx.getSource().getPlayerOrException(), place);
                        return 1;
                    })));
        }
        for (Stat stat : Stat.values()) {
            root.then(Commands.literal("atributo").then(Commands.literal(stat.id)
                    .then(Commands.argument("pontos", IntegerArgumentType.integer(1, PlayerProfile.MAX_STAT))
                            .executes(ctx -> spend(ctx, stat)))));
        }
        root.then(Commands.literal("status").executes(AldoriaCommands::status));
        for (int i = 0; i < Power.SLOTS; i++) {
            int slot = i;
            root.then(Commands.literal("poder").then(Commands.literal(Integer.toString(i + 1))
                    .executes(ctx -> report(ctx, Actions.power(ctx.getSource().getPlayerOrException(), slot)))));
        }
        root.then(Commands.literal("despertar")
                .executes(ctx -> report(ctx, Actions.awaken(ctx.getSource().getPlayerOrException()))));

        for (HeroType hero : HeroType.values()) {
            root.then(Commands.literal("heroi").requires(s -> s.hasPermission(2))
                    .then(Commands.literal(hero.id).executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                        Hero.spawn(player.serverLevel(), hero, player.blockPosition().relative(player.getDirection(), 3));
                        return 1;
                    })));
        }

        // Somente operadores: para testes
        root.then(Commands.literal("xp").requires(s -> s.hasPermission(2))
                .then(Commands.argument("valor", IntegerArgumentType.integer(1))
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            GameEvents.grantXp(player, profile(player), IntegerArgumentType.getInteger(ctx, "valor"));
                            return 1;
                        })));
        root.then(Commands.literal("reiniciar").requires(s -> s.hasPermission(2))
                .executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    PlayerProfile p = profile(player);
                    p.reset();
                    RaceEffects.applyAttributes(player, p);
                    Actions.sync(player, p);
                    return 1;
                }));
        dispatcher.register(root);
    }

    private static PlayerProfile profile(ServerPlayer player) {
        return player.getCapability(ProfileProvider.PROFILE)
                .orElseThrow(() -> new IllegalStateException("perfil ausente"));
    }

    private static int choose(CommandContext<CommandSourceStack> ctx, Race race) throws CommandSyntaxException {
        return report(ctx, Actions.choose(ctx.getSource().getPlayerOrException(), race));
    }

    private static int spend(CommandContext<CommandSourceStack> ctx, Stat stat) throws CommandSyntaxException {
        return report(ctx, Actions.spend(ctx.getSource().getPlayerOrException(), stat,
                IntegerArgumentType.getInteger(ctx, "pontos")));
    }

    private static int status(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        PlayerProfile p = profile(ctx.getSource().getPlayerOrException());
        if (p.race() == null) return fail(ctx, "aldoria.race.none");
        ok(ctx, Component.translatable("aldoria.status", p.race().id, p.level(), p.xp(),
                PlayerProfile.xpToNext(p.level()), (int) p.energy(), (int) p.maxEnergy(), p.combatPower()));
        return ok(ctx, Component.translatable("aldoria.status.stats", p.stat(Stat.STRENGTH),
                p.stat(Stat.VITALITY), p.stat(Stat.AGILITY), p.stat(Stat.SPIRIT), p.freePoints()));
    }

    private static int report(CommandContext<CommandSourceStack> ctx, Actions.Result result) {
        if (result.success()) return ok(ctx, result.message());
        ctx.getSource().sendFailure(result.message());
        return 0;
    }

    private static int ok(CommandContext<CommandSourceStack> ctx, Component message) {
        ctx.getSource().sendSuccess(() -> message, false);
        return 1;
    }

    private static int fail(CommandContext<CommandSourceStack> ctx, String key) {
        ctx.getSource().sendFailure(Component.translatable(key));
        return 0;
    }
}
