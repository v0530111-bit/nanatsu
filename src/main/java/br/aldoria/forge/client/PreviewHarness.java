package br.aldoria.forge.client;

import br.aldoria.core.PlayerProfile;
import br.aldoria.core.Race;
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
            case 340 -> {
                screen = new AldoriaScreen();
                mc.setScreen(screen);
            }
            case 400, 460, 520, 580 -> {
                int tab = (ticks - 400) / 60;
                shot(mc, "aba" + (tab + 1));
                if (tab < 3) screen.showTab(tab + 1);
            }
            case 620 -> {
                LOG.info("ALDORIA_TEST DONE falhas={}", failures);
                mc.stop();
            }
            default -> { }
        }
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
