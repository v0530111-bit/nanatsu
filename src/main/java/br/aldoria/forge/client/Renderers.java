package br.aldoria.forge.client;

import br.aldoria.core.HeroType;
import br.aldoria.forge.AldoriaMod;
import br.aldoria.forge.entity.Hero;
import net.minecraft.util.Mth;
import br.aldoria.forge.entity.LanceProjectile;
import br.aldoria.forge.entity.Shade;
import br.aldoria.forge.registry.ModContent;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = AldoriaMod.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class Renderers {
    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModContent.SHADE.get(), c -> new Humanoid<>(c, "sombra", 1f));
        event.registerEntityRenderer(ModContent.ACOLYTE.get(), c -> new Humanoid<>(c, "acolito", 1f));
        event.registerEntityRenderer(ModContent.REGENT.get(), c -> new Humanoid<>(c, "regente", 1.65f));
        event.registerEntityRenderer(ModContent.LANCE.get(), Lance::new);
        event.registerEntityRenderer(ModContent.HERO.get(), Heroes::new);
    }

    private static final class Humanoid<T extends Shade> extends HumanoidMobRenderer<T, HumanoidModel<T>> {
        private final ResourceLocation texture;
        private final float size;

        Humanoid(EntityRendererProvider.Context context, String name, float size) {
            super(context, new HumanoidModel<T>(context.bakeLayer(ModelLayers.ZOMBIE)) {
                @Override
                public void setupAnim(T mob, float swing, float amount, float age, float yaw, float pitch) {
                    super.setupAnim(mob, swing, amount, age, yaw, pitch);
                    if (!mob.casting()) return;
                    float shake = Mth.sin(age * 0.7f) * 0.12f;
                    rightArm.xRot = leftArm.xRot = -2.7f + shake;
                    rightArm.zRot = 0.35f;
                    leftArm.zRot = -0.35f;
                }
            }, 0.5f * size);
            this.texture = new ResourceLocation(AldoriaMod.MODID, "textures/entity/" + name + ".png");
            this.size = size;
        }

        @Override
        protected void scale(T entity, PoseStack pose, float partialTick) {
            pose.scale(size, size, size);
        }

        @Override
        public ResourceLocation getTextureLocation(T entity) {
            return texture;
        }
    }

    private static final class Heroes extends HumanoidMobRenderer<Hero, HumanoidModel<Hero>> {
        Heroes(EntityRendererProvider.Context context) {
            super(context, new HumanoidModel<Hero>(context.bakeLayer(ModelLayers.ZOMBIE)) {
                @Override
                public void setupAnim(Hero hero, float swing, float amount, float age, float yaw, float pitch) {
                    super.setupAnim(hero, swing, amount, age, yaw, pitch);
                    rightArm.zRot += 0.06f + Mth.sin(age * 0.08f) * 0.04f;   // respiração
                    leftArm.zRot -= 0.06f + Mth.sin(age * 0.08f) * 0.04f;
                }
            }, 0.5f);
        }

        @Override
        protected void scale(Hero hero, PoseStack pose, float partialTick) {
            float s = hero.heroType() == HeroType.BORUN ? 1.4f : hero.heroType() == HeroType.LIRI ? 0.75f : 1f;
            pose.scale(s, s, s);
        }

        @Override
        public ResourceLocation getTextureLocation(Hero hero) {
            return new ResourceLocation(AldoriaMod.MODID, "textures/entity/" + hero.heroType().id + ".png");
        }
    }

    private static final class Lance extends EntityRenderer<LanceProjectile> {
        Lance(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public void render(LanceProjectile lance, float yaw, float partialTick, PoseStack pose,
                           MultiBufferSource buffers, int light) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees((lance.tickCount + partialTick) * 40));
            pose.mulPose(Axis.ZP.rotationDegrees(90));
            Minecraft.getInstance().getItemRenderer().renderStatic(new ItemStack(ModContent.VESPER.get()),
                    ItemDisplayContext.NONE, 0xF000F0, OverlayTexture.NO_OVERLAY, pose, buffers,
                    lance.level(), lance.getId());
            pose.popPose();
        }

        @Override
        public ResourceLocation getTextureLocation(LanceProjectile lance) {
            return InventoryMenu.BLOCK_ATLAS;
        }
    }
}
