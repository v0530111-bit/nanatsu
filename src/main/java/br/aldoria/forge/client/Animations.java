package br.aldoria.forge.client;

import br.aldoria.forge.AldoriaMod;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Animações de combate do jogador, em primeira e terceira pessoa. */
@Mod.EventBusSubscriber(modid = AldoriaMod.MODID, value = Dist.CLIENT)
public final class Animations {
    private record Anim(String type, long start, long length) {}
    private static final Map<Integer, Anim> ACTIVE = new HashMap<>();

    static void start(int entity, String type, int ticks) {
        ACTIVE.put(entity, new Anim(type, Util.getMillis(), ticks * 50L));
    }

    static boolean playing(int entity) {
        return current(entity) != null;
    }

    static void clear() {
        ACTIVE.clear();
    }

    private static Anim current(int entity) {
        Anim a = ACTIVE.get(entity);
        if (a != null && Util.getMillis() - a.start >= a.length) {
            ACTIVE.remove(entity);
            return null;
        }
        return a;
    }

    /** 0 no início e no fim, 1 no meio. */
    private static float wave(Anim a) {
        return Mth.sin((float) Math.PI * Math.min(1f, (Util.getMillis() - a.start) / (float) a.length));
    }

    private static final HumanoidModel.ArmPose COMBAT = HumanoidModel.ArmPose.create("ALDORIA_COMBAT", false,
            (model, entity, arm) -> {
                Anim a = current(entity.getId());
                if (a == null) return;
                float w = wave(a);
                ModelPart main = arm == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
                ModelPart other = arm == HumanoidArm.RIGHT ? model.leftArm : model.rightArm;
                switch (a.type) {
                    case "cast" -> {          // estocada para a frente
                        main.xRot = -1.6f * w;
                        main.yRot = -0.1f;
                        other.xRot = 0.5f * w;
                    }
                    case "raise" -> {         // arma erguida ao céu
                        main.xRot = -3.0f * w;
                        other.xRot = -1.2f * w;
                    }
                    default -> {              // golpe no chão com as duas mãos
                        main.xRot = other.xRot = -2.8f + 2.4f * Math.min(1f, (1 - w) + 0.2f);
                        model.body.xRot = 0.3f * w;
                    }
                }
            });

    public static final IClientItemExtensions ITEM_POSES = new IClientItemExtensions() {
        @Override
        public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
            return hand == InteractionHand.MAIN_HAND && current(entity.getId()) != null ? COMBAT : null;
        }
    };

    @SubscribeEvent
    public static void firstPerson(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || event.getHand() != InteractionHand.MAIN_HAND) return;
        Anim a = current(mc.player.getId());
        if (a == null) return;
        float w = wave(a);
        var pose = event.getPoseStack();
        switch (a.type) {
            case "cast" -> {
                pose.translate(-0.15f * w, 0.08f * w, -0.35f * w);
                pose.mulPose(Axis.XP.rotationDegrees(-30 * w));
            }
            case "raise" -> {
                pose.translate(0, 0.3f * w, -0.1f * w);
                pose.mulPose(Axis.XP.rotationDegrees(18 * w));
            }
            default -> {
                pose.translate(-0.2f * w, -0.25f * w, -0.2f * w);
                pose.mulPose(Axis.XP.rotationDegrees(-55 * w));
            }
        }
    }
}
