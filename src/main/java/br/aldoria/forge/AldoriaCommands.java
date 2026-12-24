package br.aldoria.forge;

import br.aldoria.core.PlayerProfile;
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
        for (Stat stat : Stat.values()) {
            root.then(Commands.literal("atributo").then(Commands.literal(stat.id)
                    .then(Commands.argument("pontos", IntegerArgumentType.integer(1, PlayerProfile.MAX_STAT))
                            .executes(ctx -> spend(ctx, stat)))));
        }
        root.then(Commands.literal("status").executes(AldoriaCommands::status));
        root.then(Commands.literal("habilidade").executes(AldoriaCommands::ability));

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
                    return 1;
                }));
        dispatcher.register(root);
    }

    private static PlayerProfile profile(ServerPlayer player) {
        return player.getCapability(ProfileProvider.PROFILE)
                .orElseThrow(() -> new IllegalStateException("perfil ausente"));
    }

    private static int choose(CommandContext<CommandSourceStack> ctx, Race race) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        PlayerProfile p = profile(player);
        if (!p.chooseRace(race)) return fail(ctx, "aldoria.race.already");
        RaceEffects.applyAttributes(player, p);
        player.setHealth(player.getMaxHealth());
        return ok(ctx, Component.translatable("aldoria.race.chosen", race.id));
    }

    private static int spend(CommandContext<CommandSourceStack> ctx, Stat stat) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        PlayerProfile p = profile(player);
        if (!p.spend(stat, IntegerArgumentType.getInteger(ctx, "pontos"))) return fail(ctx, "aldoria.stat.fail");
        RaceEffects.applyAttributes(player, p);
        return ok(ctx, Component.translatable("aldoria.stat.ok", stat.id, p.stat(stat), p.freePoints()));
    }

    private static int status(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        PlayerProfile p = profile(ctx.getSource().getPlayerOrException());
        if (p.race() == null) return fail(ctx, "aldoria.race.none");
        ok(ctx, Component.translatable("aldoria.status", p.race().id, p.level(), p.xp(),
                PlayerProfile.xpToNext(p.level()), (int) p.energy(), (int) p.maxEnergy(), p.combatPower()));
        return ok(ctx, Component.translatable("aldoria.status.stats", p.stat(Stat.STRENGTH),
                p.stat(Stat.VITALITY), p.stat(Stat.AGILITY), p.stat(Stat.SPIRIT), p.freePoints()));
    }

    private static int ability(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        if (!player.isAlive() || player.isSpectator()) return 0;
        PlayerProfile p = profile(player);
        // tempo do mundo principal: igual em todas as dimensões
        long now = player.server.overworld().getGameTime();
        return switch (p.useAbility(now)) {
            case OK -> {
                RaceEffects.ability(player, p.race());
                yield ok(ctx, Component.translatable("aldoria.ability.ok", (int) p.energy()));
            }
            case NO_RACE -> fail(ctx, "aldoria.race.none");
            case NO_ENERGY -> fail(ctx, "aldoria.ability.energy");
            case COOLDOWN -> {
                ctx.getSource().sendFailure(Component.translatable("aldoria.ability.cooldown",
                        (p.abilityReadyAt() - now + 19) / 20));
                yield 0;
            }
        };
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
