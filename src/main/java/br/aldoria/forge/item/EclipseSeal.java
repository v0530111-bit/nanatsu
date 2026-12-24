package br.aldoria.forge.item;

import br.aldoria.forge.entity.Regent;
import br.aldoria.forge.registry.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

/** Invoca o Regente sobre o bloco clicado. */
public final class EclipseSeal extends Item {
    public EclipseSeal(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!(context.getLevel() instanceof ServerLevel level) || context.getPlayer() == null) {
            return InteractionResult.SUCCESS;
        }
        BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
        boolean busy = !level.getEntitiesOfClass(Regent.class,
                new net.minecraft.world.phys.AABB(pos).inflate(64)).isEmpty();
        if (busy || ModContent.REGENT.get().spawn(level, pos, MobSpawnType.MOB_SUMMONED) == null) {
            context.getPlayer().displayClientMessage(Component.translatable("aldoria.seal.fail"), true);
            return InteractionResult.FAIL;
        }
        if (!context.getPlayer().getAbilities().instabuild) context.getItemInHand().shrink(1);
        return InteractionResult.CONSUME;
    }
}
