package br.aldoria.forge.client;

import br.aldoria.core.HeroType;
import br.aldoria.core.PlayerProfile;
import br.aldoria.core.Power;
import br.aldoria.core.Quest;
import br.aldoria.core.Race;
import br.aldoria.forge.Actions;
import br.aldoria.forge.AldoriaMod;
import br.aldoria.forge.ProfileProvider;
import br.aldoria.forge.entity.Hero;
import br.aldoria.forge.entity.Regent;
import br.aldoria.forge.item.VesperLance;
import br.aldoria.forge.net.ActionPacket;
import br.aldoria.forge.net.Network;
import br.aldoria.forge.registry.ModContent;
import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

/** Só para o CI (variável ALDORIA_PREVIEW): roteiro de teste em um mundo real. Fica fora do .jar. */
@Mod.EventBusSubscriber(modid = AldoriaMod.MODID, value = Dist.CLIENT)
public final class PreviewHarness {
    private static final boolean ENABLED = System.getenv("ALDORIA_PREVIEW") != null;
    private static final Logger LOG = LogUtils.getLogger();

    private record Step(int delay, Runnable action) {}
    private static final List<Step> STEPS = new ArrayList<>();
    private static final List<Mob> TARGETS = new ArrayList<>();
    private static boolean creating;
    private static int next, waited, failures;
    private static Hero hero;
    private static Regent regent;

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (!ENABLED || event.phase != TickEvent.Phase.END) return;
        if (!creating) {
            if (mc.getOverlay() != null || mc.screen == null) return;
            creating = true;
            script(mc);
            mc.createWorldOpenFlows().createFreshLevel("teste", new LevelSettings("teste", GameType.SURVIVAL, false,
                    Difficulty.NORMAL, true, new GameRules(), WorldDataConfiguration.DEFAULT),
                    new WorldOptions(1L, false, false), WorldPresets::createNormalWorldDimensions);
            return;
        }
        if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null || next >= STEPS.size()) return;
        if (++waited < STEPS.get(next).delay()) return;
        waited = 0;
        STEPS.get(next++).action.run();
    }

    private static void step(int delay, Runnable action) {
        STEPS.add(new Step(delay, action));
    }

    private static void script(Minecraft mc) {
        PlayerProfile data = ClientProfile.DATA;
        step(60, () -> server((s, p) -> {
            s.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, s);
            s.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, s);
            floor(p.serverLevel(), 0, 199, 0, 14, Blocks.STONE_BRICKS);
            p.serverLevel().setDayTime(6000);
            p.teleportTo(p.serverLevel(), 0.5, 200, 0.5, 0, 8);
        }));

        // todos os 30 poderes, raça por raça
        step(40, () -> server((s, p) -> {
            PlayerProfile profile = profile(p);
            for (Race race : Race.values()) {
                profile.reset();
                profile.chooseRace(race);
                profile.addXp(400000);
                for (int slot = 0; slot < Power.SLOTS; slot++) {
                    profile.refill();
                    check(Actions.power(p, slot).success(), "poder " + Power.of(race, slot).id);
                }
            }
            profile.reset();
            p.removeAllEffects();
            p.teleportTo(p.serverLevel(), 0.5, 200, 0.5, 0, 8);
        }));
        step(100, () -> send(ActionPacket.race(Race.CELESTIAL)));
        step(20, () -> command("aldoria xp 400000"));

        // heróis em fila
        step(40, () -> server((s, p) -> {
            clearMobs(p);
            for (HeroType type : HeroType.values()) {
                int i = type.ordinal();
                Hero h = Hero.spawn(p.serverLevel(), type, new BlockPos(6 - i * 2, 200, 3 + Math.abs(i - 3) / 2));
                h.setNoAi(true);
                h.setYRot(180);
                h.yBodyRot = h.yHeadRot = 180;
                if (type == HeroType.ISAURA) hero = h;
            }
            p.teleportTo(p.serverLevel(), 0.5, 200, -2.5, 0, 6);
        }));
        step(60, () -> {
            mc.gui.getChat().clearMessages(true);
            mc.options.hideGui = true;
        });
        step(10, () -> shot(mc, "print1"));
        step(5, () -> {
            mc.options.hideGui = false;
            server((s, p) -> p.teleportTo(p.serverLevel(), hero.getX(), 200, hero.getZ() - 3, 0, 8));
        });

        // conversa e missão pela rede
        step(30, () -> DialogScreen.open(clientEntity(hero.getId())));
        step(60, () -> shot(mc, "print2"));
        step(5, () -> send(ActionPacket.accept(hero.getId())));
        step(20, () -> {
            check(data.quest() == Quest.FORGE, "aceitar missao");
            mc.setScreen(null);
            server((s, p) -> {
                for (int i = 0; i < 5; i++) {
                    Mob zombie = EntityType.ZOMBIE.create(p.serverLevel());
                    zombie.moveTo(-10, 200, -10 + i);
                    p.serverLevel().addFreshEntity(zombie);
                    zombie.hurt(p.damageSources().playerAttack(p), 1000);
                }
            });
        });
        step(30, () -> {
            check(data.canTurnIn(Quest.FORGE), "progresso da missao");
            send(ActionPacket.turnIn(hero.getId()));
        });
        step(20, () -> {
            check(data.completed(Quest.FORGE), "entregar missao");
            server((s, p) -> check(p.getInventory().countItem(ModContent.BLADE.get()) == 1, "recompensa da missao"));
        });

        // lâmina, martelo, lança, selo e receitas
        step(10, () -> server((s, p) -> {
            clearMobs(p);
            p.teleportTo(p.serverLevel(), 0.5, 200, 0.5, 0, 12);
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModContent.BLADE.get()));
        }));
        step(20, () -> mc.options.keyUse.setDown(true));
        step(3, () -> server((s, p) -> {
            Mob attacker = ModContent.SHADE.get().create(p.serverLevel());
            attacker.moveTo(0.5, 200, 2);
            p.serverLevel().addFreshEntity(attacker);
            float before = p.getHealth();
            p.hurt(p.damageSources().mobAttack(attacker), 6);
            check(p.getHealth() == before, "lamina apara");
            attacker.discard();
        }));
        step(10, () -> {
            mc.options.keyUse.setDown(false);
            server((s, p) -> {
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModContent.HAMMER.get()));
                spawnTargets(p);
            });
        });
        step(20, () -> mc.options.keyUse.setDown(true));
        step(40, () -> mc.options.keyUse.setDown(false));
        step(20, () -> checkTargets("martelo carregado"));
        for (VesperLance.Mode mode : VesperLance.Mode.values()) {
            step(20, () -> server((s, p) -> {
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModContent.VESPER.get()));
                p.getMainHandItem().getOrCreateTag().putInt("mode", mode.ordinal());
                p.getCooldowns().removeCooldown(ModContent.VESPER.get());
                profile(p).refill();
                spawnTargets(p);
            }));
            step(15, () -> mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND));
            step(60, () -> checkTargets("lanca " + mode.id));
        }
        step(5, () -> server((s, p) -> {
            clearMobs(p);
            p.teleportTo(p.serverLevel(), 0.5, 200, 0.5, 0, 50);
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModContent.SEAL.get()));
        }));
        step(20, () -> mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
                new BlockHitResult(new Vec3(0.5, 200, 2.5), Direction.UP, new BlockPos(0, 199, 2), false)));
        step(20, () -> server((s, p) -> {
            var found = p.serverLevel().getEntitiesOfClass(Regent.class, p.getBoundingBox().inflate(20));
            check(!found.isEmpty(), "selo invoca o chefe");
            found.forEach(Entity::discard);
            for (String id : new String[] {"vesper", "lamina_crepusculo", "martelo_abalo", "selo_eclipse"}) {
                check(s.getRecipeManager().byKey(new ResourceLocation("aldoria", id)).isPresent(), "receita " + id);
            }
        }));

        // despertar com asas, visto de frente
        step(10, () -> server((s, p) -> {
            clearMobs(p);
            p.getInventory().clearContent();
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModContent.VESPER.get()));
            profile(p).refill();
            p.serverLevel().setDayTime(13000);
            p.teleportTo(p.serverLevel(), 0.5, 200, 0.5, 0, -4);
        }));
        step(20, () -> {
            mc.gui.getChat().clearMessages(true);
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            server((s, p) -> p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY));
            send(ActionPacket.awaken());
        });
        step(30, () -> {
            mc.getToasts().clear();
            mc.gui.getChat().clearMessages(true);
            mc.gui.setOverlayMessage(net.minecraft.network.chat.Component.empty(), false);
        });
        step(4, () -> shot(mc, "print3"));
        step(5, () -> {
            check(data.awakened(), "despertar");
            send(ActionPacket.awaken());
            mc.options.setCameraType(CameraType.FIRST_PERSON);
        });

        // reinos: constrói as quatro estruturas com o mesmo comando do jogo
        step(10, () -> server((s, p) -> {
            clearMobs(p);
            p.serverLevel().setDayTime(5000);
            p.setGameMode(GameType.SPECTATOR);
            p.teleportTo(p.serverLevel(), 200.5, 190, 200.5, 0, 30);
        }));
        step(80, () -> server((s, p) -> {
            ServerLevel level = p.serverLevel();
            floor(level, 200, 149, 200, 32, Blocks.GRASS_BLOCK);
            build(s, p, "castelo", 200, 206);
            build(s, p, "torre", 220, 198);
            build(s, p, "santuario", 181, 198);
            build(s, p, "masmorra", 200, 222);
        }));
        step(20, () -> server((s, p) -> {
            check(p.serverLevel().getBlockState(new BlockPos(207, 150, 213)).is(Blocks.RED_NETHER_BRICKS)
                    || !p.serverLevel().getBlockState(new BlockPos(207, 150, 206)).isAir(), "castelo construido");
            check(p.serverLevel().getEntitiesOfClass(Hero.class,
                    new net.minecraft.world.phys.AABB(170, 135, 170, 235, 180, 235)).size() >= 4, "herois nas estruturas");
            p.teleportTo(p.serverLevel(), 200.5, 163, 179.5, 0, 24);
        }));
        step(120, () -> mc.options.hideGui = true);
        step(5, () -> mc.getToasts().clear());
        step(5, () -> shot(mc, "print4"));

        step(5, () -> {
            mc.options.hideGui = false;
            AldoriaScreen screen = new AldoriaScreen();
            screen.showTab(5);
            mc.getToasts().clear();
            mc.setScreen(screen);
        });
        step(60, () -> shot(mc, "print5"));
        // classe pelo menu
        step(10, () -> {
            AldoriaScreen screen = new AldoriaScreen();
            mc.setScreen(screen);
        });
        step(40, () -> shot(mc, "print6"));
        step(5, () -> send(ActionPacket.playerClass(br.aldoria.core.PlayerClass.MAGE)));
        step(20, () -> {
            check(data.playerClass() == br.aldoria.core.PlayerClass.MAGE, "escolher classe");
            mc.setScreen(null);
        });

        // vila
        step(10, () -> server((s, p) -> p.teleportTo(p.serverLevel(), 400.5, 180, 400.5, 0, 40)));
        step(80, () -> server((s, p) -> {
            floor(p.serverLevel(), 400, 149, 400, 24, Blocks.GRASS_BLOCK);
            build(s, p, "vila", 400, 400);
        }));
        step(60, () -> server((s, p) -> {
            int villagers = p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.npc.Villager.class,
                    new net.minecraft.world.phys.AABB(370, 130, 370, 430, 190, 430)).size();
            LOG.info("ALDORIA_TEST INFO aldeoes={}", villagers);
            check(villagers >= 1, "vila com aldeoes");
            p.teleportTo(p.serverLevel(), 400.5, 171, 372.5, 0, 34);
        }));
        step(120, () -> {
            mc.gui.getChat().clearMessages(true);
            mc.getToasts().clear();
            mc.options.hideGui = true;
        });
        step(10, () -> shot(mc, "print7"));

        // Abismo e Véu, usando as chaves
        for (String realm : new String[] {"abismo", "veu"}) {
            step(10, () -> {
                mc.options.hideGui = false;
                server((s, p) -> {
                    p.setGameMode(GameType.SURVIVAL);
                    p.setInvulnerable(true);
                    p.getCooldowns().removeCooldown(ModContent.ABYSS_KEY.get());
                    p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(
                            realm.equals("abismo") ? ModContent.ABYSS_KEY.get() : ModContent.VEIL_KEY.get()));
                });
            });
            step(20, () -> mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND));
            step(60, () -> server((s, p) -> {
                check(p.serverLevel().dimension() == br.aldoria.forge.Travel.key(realm), "viajar para " + realm);
                p.setGameMode(GameType.SPECTATOR);
                p.teleportTo(p.serverLevel(), p.getX(), p.getY() + 16, p.getZ(), 30, 22);
            }));
            step(220, () -> {
                mc.getToasts().clear();
                mc.gui.getChat().clearMessages(true);
                mc.options.hideGui = true;
            });
            step(10, () -> shot(mc, realm.equals("abismo") ? "print8" : "print9"));
        }

        // animação de combate em terceira pessoa
        step(10, () -> {
            mc.options.hideGui = false;
            server((s, p) -> {
                p.setGameMode(GameType.SURVIVAL);
                br.aldoria.forge.Travel.to(p, "mundo");
                check(p.getCapability(ProfileProvider.PROFILE).map(d -> d.race() == Race.CELESTIAL
                        && d.playerClass() == br.aldoria.core.PlayerClass.MAGE).orElse(false),
                        "ficha mantida depois de trocar de dimensao");
            });
        });
        step(60, () -> server((s, p) -> {
            floor(p.serverLevel(), 0, 199, 0, 14, Blocks.STONE_BRICKS);
            p.serverLevel().setDayTime(6000);
            p.teleportTo(p.serverLevel(), 0.5, 200, 0.5, 0, 5);
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModContent.VESPER.get()));
            p.getMainHandItem().getOrCreateTag().putInt("mode", VesperLance.Mode.ORBIT.ordinal());
            p.getCooldowns().removeCooldown(ModContent.VESPER.get());
            profile(p).refill();
        }));
        step(40, () -> {
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
        });
        step(11, () -> {
            check(Animations.playing(mc.player.getId()), "animacao de combate");
            mc.getToasts().clear();
            mc.gui.getChat().clearMessages(true);
            shot(mc, "print10");
        });

        // armas novas: as duas habilidades de cada uma
        step(10, () -> server((s, p) -> p.setGameMode(GameType.SURVIVAL)));
        weapon(mc, ModContent.BLADE, true, "lamina onda");
        weapon(mc, ModContent.HAMMER, true, "martelo fissura");
        weapon(mc, ModContent.BOW, true, "arco chuva");
        weapon(mc, ModContent.DAGGERS, false, "adagas investida");
        weapon(mc, ModContent.SCYTHE, false, "foice giro");
        weapon(mc, ModContent.SCYTHE, true, "foice vortice");
        weapon(mc, ModContent.STAFF, false, "cajado onda");
        step(10, () -> server((s, p) -> {
            clearMobs(p);
            profile(p).refill();
            p.setHealth(5);
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModContent.STAFF.get()));
        }));
        step(5, () -> mc.options.keyShift.setDown(true));
        step(10, () -> mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND));
        step(10, () -> {
            mc.options.keyShift.setDown(false);
            server((s, p) -> check(p.getHealth() > 9, "cajado cura"));
        });
        step(10, () -> server((s, p) -> {
            p.setHealth(p.getMaxHealth());
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModContent.BOW.get()));
            profile(p).refill();
            spawnTargets(p);
        }));
        step(20, () -> mc.options.keyUse.setDown(true));
        step(30, () -> mc.options.keyUse.setDown(false));
        step(15, () -> checkTargets("arco flecha"));
        step(5, () -> server((s, p) -> {
            clearMobs(p);
            for (String id : new String[] {"arco_alvorada", "adagas_nevoa", "foice_eclipse", "cajado_mares"}) {
                check(s.getRecipeManager().byKey(new ResourceLocation("aldoria", id)).isPresent(), "receita " + id);
            }
        }));

        // vitrine das armas no menu
        for (int[] view : new int[][] {{0, 11}, {5, 12}}) {
            step(10, () -> {
                AldoriaScreen screen = new AldoriaScreen();
                screen.showTab(4);
                screen.showWeapon(view[0]);
                mc.getToasts().clear();
                mc.setScreen(screen);
            });
            step(40, () -> shot(mc, "print" + view[1]));
        }
        step(10, () -> {
            AldoriaScreen screen = new AldoriaScreen();
            screen.showTab(3);
            mc.setScreen(screen);
        });
        step(40, () -> shot(mc, "print13"));
        step(5, () -> mc.setScreen(null));

        // as armas expostas e um poder de área em ação
        step(10, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        step(10, () -> server((s, p) -> {
            clearMobs(p);
            p.serverLevel().setDayTime(12800);
            var items = java.util.List.of("vesper", "lamina_crepusculo", "martelo_abalo", "arco_alvorada",
                    "adagas_nevoa", "foice_eclipse", "cajado_mares");
            for (int i = 0; i < items.size(); i++) {
                s.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4),
                        "summon minecraft:item_display " + (4.55 - i * 1.35) + " 201.3 4.5 {item:{id:\"aldoria:"
                        + items.get(i) + "\",Count:1b},transformation:{translation:[0f,0f,0f],"
                        + "left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],scale:[0.7f,0.7f,0.7f]}}");
            }
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModContent.SCYTHE.get()));
            p.teleportTo(p.serverLevel(), 0.5, 200, 0.5, 0, 4);
        }));
        step(40, () -> {
            mc.getToasts().clear();
            mc.gui.getChat().clearMessages(true);
        });
        step(1, () -> mc.options.hideGui = true);
        step(5, () -> shot(mc, "print14"));
        step(1, () -> mc.options.hideGui = false);
        // empunhada, em primeira pessoa
        step(10, () -> server((s, p) -> p.setItemInHand(InteractionHand.MAIN_HAND,
                new ItemStack(ModContent.VESPER.get()))));
        step(40, () -> {
            mc.gui.setOverlayMessage(net.minecraft.network.chat.Component.empty(), false);
            shot(mc, "print16");
        });
        step(10, () -> server((s, p) -> {
            s.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4),
                    "kill @e[type=minecraft:item_display]");
            p.serverLevel().setDayTime(18000);
            profile(p).refill();
            spawnTargets(p);
            check(Actions.power(p, 4).success(), "poder de area");
            p.teleportTo(p.serverLevel(), 0.5, 202, -5.5, 0, 20);
        }));
        step(32, () -> {
            mc.getToasts().clear();
            mc.gui.getChat().clearMessages(true);
            mc.gui.setOverlayMessage(net.minecraft.network.chat.Component.empty(), false);
            mc.gui.getChat().clearMessages(true);
            shot(mc, "print15");
        });
        step(60, () -> checkTargets("area fere os inimigos"));

        step(20, () -> {
            LOG.info("ALDORIA_TEST DONE falhas={}", failures);
            mc.stop();
        });
    }

    /** Usa a arma (agachado ou não) em três alvos e confere se algum foi ferido. */
    private static void weapon(Minecraft mc, net.minecraftforge.registries.RegistryObject<net.minecraft.world.item.Item> item,
            boolean sneak, String what) {
        step(10, () -> server((s, p) -> {
            p.getCooldowns().removeCooldown(item.get());
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item.get()));
            profile(p).refill();
            spawnTargets(p);
        }));
        step(5, () -> mc.options.keyShift.setDown(sneak));
        step(15, () -> mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND));
        step(50, () -> {
            mc.options.keyShift.setDown(false);
            checkTargets(what);
        });
    }

    private interface ServerTask {
        void run(MinecraftServer server, ServerPlayer player);
    }

    private static void server(ServerTask task) {
        MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> {
            try {
                task.run(server, server.getPlayerList().getPlayers().get(0));
            } catch (RuntimeException e) {
                failures++;
                LOG.error("ALDORIA_TEST FAIL excecao", e);
            }
        });
    }

    private static int clientEntity(int id) {
        return id;
    }

    private static PlayerProfile profile(ServerPlayer player) {
        return player.getCapability(ProfileProvider.PROFILE).orElseThrow(IllegalStateException::new);
    }

    private static void command(String command) {
        server((s, p) -> s.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4), command));
    }

    private static void build(MinecraftServer server, ServerPlayer player, String id, int x, int z) {
        server.getCommands().performPrefixedCommand(player.createCommandSourceStack().withPermission(4),
                "place feature aldoria:" + id + " " + x + " 150 " + z);
    }

    private static void floor(ServerLevel level, int cx, int y, int cz, int r, net.minecraft.world.level.block.Block block) {
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                level.setBlock(new BlockPos(cx + x, y, cz + z), block.defaultBlockState(), 2);
                if (y < 160) level.setBlock(new BlockPos(cx + x, y - 1, cz + z), Blocks.DIRT.defaultBlockState(), 2);
            }
        }
    }

    private static void clearMobs(ServerPlayer player) {
        player.serverLevel().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(40)).forEach(Mob::discard);
        TARGETS.clear();
    }

    private static void spawnTargets(ServerPlayer player) {
        clearMobs(player);
        player.teleportTo(player.serverLevel(), 0.5, 200, 0.5, 0, 12);
        for (int i = -1; i <= 1; i++) {
            Mob mob = ModContent.SHADE.get().create(player.serverLevel());
            mob.moveTo(0.5 + i * 2.2, 200, i == 0 ? 4.5 : 2.5, 180, 0);
            mob.setNoAi(true);
            player.serverLevel().addFreshEntity(mob);
            TARGETS.add(mob);
        }
    }

    private static void checkTargets(String what) {
        server((s, p) -> check(TARGETS.stream().anyMatch(m -> m.getHealth() < m.getMaxHealth()), what));
    }

    private static void send(ActionPacket packet) {
        Network.toServer(packet);
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), m -> {});
    }

    private static void check(boolean ok, String what) {
        if (!ok) failures++;
        LOG.info("ALDORIA_TEST {} {}", ok ? "PASS" : "FAIL", what);
    }
}
