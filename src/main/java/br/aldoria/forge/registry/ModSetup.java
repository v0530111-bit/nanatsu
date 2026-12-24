package br.aldoria.forge.registry;

import br.aldoria.forge.AldoriaMod;
import br.aldoria.forge.entity.Acolyte;
import br.aldoria.forge.entity.Regent;
import br.aldoria.forge.entity.Shade;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = AldoriaMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ModSetup {
    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent event) {
        event.put(ModContent.HERO.get(), br.aldoria.forge.entity.Hero.attributes().build());
        event.put(ModContent.SHADE.get(), Shade.attributes().build());
        event.put(ModContent.ACOLYTE.get(), Acolyte.attributes().build());
        event.put(ModContent.REGENT.get(), Regent.attributes().build());
    }

    @SubscribeEvent
    public static void spawns(SpawnPlacementRegisterEvent event) {
        event.register(ModContent.SHADE.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(ModContent.ACOLYTE.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
    }
}
