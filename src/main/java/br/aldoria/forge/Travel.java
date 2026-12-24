package br.aldoria.forge;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

/** Viagem entre o mundo, o Abismo e o Véu. */
public final class Travel {
    public static ResourceKey<Level> key(String place) {
        return place.equals("mundo") ? Level.OVERWORLD
                : ResourceKey.create(Registries.DIMENSION, new ResourceLocation(AldoriaMod.MODID, place));
    }

    public static boolean to(ServerPlayer player, String place) {
        ServerLevel target = player.server.getLevel(key(place));
        if (target == null) {
            player.displayClientMessage(Component.translatable("aldoria.travel.fail"), true);
            return false;
        }
        int x = player.getBlockX(), z = player.getBlockZ();
        target.getChunk(x >> 4, z >> 4);   // gera o terreno antes de medir a altura
        int y = target.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        BlockPos ground = new BlockPos(x, y - 1, z);
        if (y <= target.getMinBuildHeight() + 1 || !target.getFluidState(ground).isEmpty()) {
            y = Math.max(y, 70);
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    target.setBlockAndUpdate(new BlockPos(x + dx, y - 1, z + dz), Blocks.STONE_BRICKS.defaultBlockState());
                }
            }
        }
        player.teleportTo(target, x + 0.5, y, z + 0.5, player.getYRot(), player.getXRot());
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 4, true, false));
        target.playSound(null, player.blockPosition(), SoundEvents.PORTAL_TRAVEL, SoundSource.PLAYERS, 0.3f, 1.4f);
        return true;
    }
}
