package br.aldoria.forge.client;

import br.aldoria.core.PlayerProfile;
import br.aldoria.core.Race;
import br.aldoria.forge.entity.Regent;
import br.aldoria.forge.item.VesperLance;
import br.aldoria.forge.registry.ModContent;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.CameraType;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import br.aldoria.forge.AldoriaMod;
import br.aldoria.forge.ProfileProvider;
import br.aldoria.forge.net.ActionPacket;
import br.aldoria.forge.net.Network;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

/** Só para o CI (variável ALDORIA_PREVIEW): testa o mod em um mundo real. Fica fora do .jar. */
@Mod.EventBusSubscriber(modid = AldoriaMod.MODID, value = Dist.CLIENT)
public final class PreviewHarness {
    private static final boolean ENABLED = System.getenv("ALDORIA_PREVIEW") != null;
    private static final Logger LOG = LogUtils.getLogger();
    private static AldoriaScreen screen;
    private static Zombie zombie;
    private static Regent regent;
    private static final List<Mob> TARGETS = new ArrayList<>();
    private static boolean creating;
    private static int ticks, failures;
    private static float healthBefore;

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (!ENABLED || event.phase != TickEvent.Phase.END) return;
        if (!creating) {
            if (mc.getOverlay() != null || mc.screen == null) return;
            creating = true;
            mc.createWorldOpenFlows().createFreshLevel("teste", new LevelSettings("teste", GameType.SURVIVAL, false,
                    Difficulty.NORMAL, true, new GameRules(), WorldDataConfiguration.DEFAULT),
                    new WorldOptions(1L, false, false), WorldPresets::createNormalWorldDimensions);
            return;
        }
        if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) return;
        ticks++;
        PlayerProfile data = ClientProfile.DATA;
        switch (ticks) {
            case 60 -> server(PreviewHarness::arena);
            case 100 -> {
                mc.setScreen(null);
                send(ActionPacket.race(Race.DEMON));
            }
            case 120 -> {
                check(data.race() == Race.DEMON, "escolher raca pela rede");
                server((s, p) -> s.getCommands().performPrefixedCommand(
                        p.createCommandSourceStack().withPermission(4), "aldoria xp 60000"));
            }
            case 150 -> {
                check(data.level() >= 12, "subir de nivel (nivel " + data.level() + ")");
                server((s, p) -> spawnZombie(p));
            }
            case 190 -> send(ActionPacket.power(1));
            case 193 -> shot(mc, "poder_feixe");
            case 210 -> {
                server((s, p) -> check(zombie.getHealth() < healthBefore, "feixe causa dano"));
                check(ClientProfile.cooldownSeconds(1) > 0, "recarga sincronizada");
                server((s, p) -> spawnZombie(p));
            }
            case 250 -> send(ActionPacket.power(0));
            case 253 -> shot(mc, "poder_area");
            case 270 -> {
                server((s, p) -> check(zombie.getHealth() < healthBefore, "poder de area causa dano"));
                send(ActionPacket.evolve(0));
                send(ActionPacket.awaken());
            }
            case 310 -> {
                check(data.rank(0) == 2, "evoluir poder");
                check(data.awakened(), "despertar");
                check(Effects.count() > 0, "aura visivel");
                shot(mc, "hud_desperto");
                send(ActionPacket.dodge());
            }
            case 330 -> server((s, p) -> {
                if (zombie != null) zombie.discard();
                p.teleportTo(p.serverLevel(), 0.5, 200, 0.5, 0, 12);
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModContent.VESPER.get()));
                p.serverLevel().setDayTime(12300);
                spawnTargets(p);
            });
            case 370 -> lance(VesperLance.Mode.COMET);
            case 380 -> use(mc);
            case 420 -> {
                checkTargets("lanca: cometa");
                server((s, p) -> spawnTargets(p));
                lance(VesperLance.Mode.ORBIT);
            }
            case 440 -> use(mc);
            case 460 -> lance(VesperLance.Mode.METEOR);
            case 475 -> {
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                use(mc);
            }
            case 500 -> shot(mc, "print1");
            case 540 -> {
                checkTargets("lanca: orbita e meteoros");
                server((s, p) -> spawnTargets(p));
                lance(VesperLance.Mode.CONSTELLATION);
            }
            case 550 -> use(mc);
            case 600 -> {
                checkTargets("lanca: constelacao");
                server((s, p) -> {
                    clearMobs(p);
                    p.setInvulnerable(true);
                    regent = ModContent.REGENT.get().spawn(p.serverLevel(), new BlockPos(0, 200, 8),
                            MobSpawnType.COMMAND);
                });
            }
            case 610 -> mc.options.setCameraType(CameraType.FIRST_PERSON);
            case 640 -> server((s, p) -> regent.setHealth(regent.getMaxHealth() * 0.5f));
            case 680 -> {
                server((s, p) -> check(regent.phase() == 2, "chefe: fase 2"));
                server((s, p) -> regent.setHealth(regent.getMaxHealth() * 0.25f));
                lance(VesperLance.Mode.ORBIT);
            }
            case 690 -> use(mc);
            case 715 -> server((s, p) -> {
                p.teleportTo(p.serverLevel(), 0.5, 200, 0.5, 0, -6);
                regent.teleportTo(1.5, 200, 7);
                regent.setYRot(180);
                regent.yBodyRot = 180;
            });
            case 725 -> {
                server((s, p) -> check(regent.phase() == 3, "chefe: fase 3"));
                shot(mc, "print2");
            }
            case 740 -> server((s, p) -> {
                regent.invulnerableTime = 0;
                regent.hurt(p.damageSources().playerAttack(p), 100000);
            });
            case 780 -> {
                server((s, p) -> check(!p.serverLevel().getEntitiesOfClass(ItemEntity.class,
                        p.getBoundingBox().inflate(30),
                        e -> e.getItem().is(ModContent.FRAGMENT.get())).isEmpty(), "chefe: recompensa"));
                screen = new AldoriaScreen();
                screen.showTab(4);
                mc.setScreen(screen);
            }
            case 840 -> shot(mc, "print3");
            case 880 -> {
                LOG.info("ALDORIA_TEST DONE falhas={}", failures);
                mc.stop();
            }
            default -> { }
        }
    }

    private static void use(Minecraft mc) {
        mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
    }

    /** Escolhe o modo e zera recarga e energia, só para o teste. */
    private static void lance(VesperLance.Mode mode) {
        server((s, p) -> {
            p.getMainHandItem().getOrCreateTag().putInt("mode", mode.ordinal());
            p.getCooldowns().removeCooldown(ModContent.VESPER.get());
            p.getCapability(ProfileProvider.PROFILE).ifPresent(PlayerProfile::refill);
        });
    }

    private static void clearMobs(ServerPlayer player) {
        player.serverLevel().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(40)).forEach(Mob::discard);
        TARGETS.clear();
    }

    private static void spawnTargets(ServerPlayer player) {
        clearMobs(player);
        for (int i = -1; i <= 1; i++) {
            Mob mob = ModContent.SHADE.get().create(player.serverLevel());
            mob.moveTo(0.5 + i * 2.2, 200, i == 0 ? 5.5 : 2.5, 180, 0);
            mob.setNoAi(true);
            player.serverLevel().addFreshEntity(mob);
            TARGETS.add(mob);
        }
    }

    private static void checkTargets(String what) {
        server((s, p) -> check(TARGETS.stream().anyMatch(m -> m.getHealth() < m.getMaxHealth()), what));
    }

    private interface ServerTask {
        void run(MinecraftServer server, ServerPlayer player);
    }

    private static void server(ServerTask task) {
        MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> task.run(server, server.getPlayerList().getPlayers().get(0)));
    }

    /** Plataforma plana à noite, para o teste não depender do terreno. */
    private static void arena(MinecraftServer server, ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        level.setDayTime(18000);
        for (int x = -10; x <= 10; x++)
            for (int z = -10; z <= 10; z++) level.setBlockAndUpdate(new BlockPos(x, 199, z), Blocks.STONE.defaultBlockState());
        player.teleportTo(level, 0.5, 200, 0.5, 0, 10);
    }

    private static void spawnZombie(ServerPlayer player) {
        if (zombie != null) zombie.discard();
        player.teleportTo(player.serverLevel(), 0.5, 200, 0.5, 0, 10);
        zombie = EntityType.ZOMBIE.create(player.serverLevel());
        zombie.moveTo(0.5, 200, 4.5);
        zombie.setNoAi(true);
        player.serverLevel().addFreshEntity(zombie);
        healthBefore = zombie.getHealth();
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
