package com.goralki.mod;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.VillagerModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.CowRenderer;
import net.minecraft.client.renderer.entity.CreeperRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.IronGolemRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.PhantomRenderer;
import net.minecraft.client.renderer.entity.RabbitRenderer;
import net.minecraft.client.renderer.entity.SlimeRenderer;
import net.minecraft.client.renderer.entity.SpiderRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Rabbit;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.monster.Slime;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Client-only: renderers of the Dream creatures. Most use the models of vanilla mobs with their own textures. */
@Mod.EventBusSubscriber(modid = GoralkiMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class DreamClient {
    private static final ModelLayerLocation BARON =
            new ModelLayerLocation(new ResourceLocation(GoralkiMod.MODID, "wafer_baron"), "main");

    private static final ModelLayerLocation KING =
            new ModelLayerLocation(new ResourceLocation(GoralkiMod.MODID, "bitter_king"), "main");

    private static ResourceLocation texture(String name) {
        return new ResourceLocation(GoralkiMod.MODID, "textures/entity/" + name + ".png");
    }

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions e) {
        e.registerLayerDefinition(BARON, BaronModel::createLayer);
        e.registerLayerDefinition(KING, KingRenderer::createLayer);
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        ResourceLocation bunny = texture("wafer_bunny"), cow = texture("milk_cow"), blob = texture("jelly_blob"),
                golem = texture("wafer_golem"), bomber = texture("sugar_bomber"), moth = texture("chocolate_moth"),
                guard = texture("candy_guard");
        e.registerEntityRenderer(DreamMobs.WAFER_BUNNY.get(), ctx -> new RabbitRenderer(ctx) {
            @Override public ResourceLocation getTextureLocation(Rabbit entity) { return bunny; }
        });
        e.registerEntityRenderer(DreamMobs.MILK_COW.get(), ctx -> new CowRenderer(ctx) {
            @Override public ResourceLocation getTextureLocation(Cow entity) { return cow; }
        });
        e.registerEntityRenderer(DreamMobs.JELLY_BLOB.get(), ctx -> new SlimeRenderer(ctx) {
            @Override public ResourceLocation getTextureLocation(Slime entity) { return blob; }
        });
        e.registerEntityRenderer(DreamMobs.WAFER_GOLEM.get(), ctx -> new IronGolemRenderer(ctx) {
            @Override public ResourceLocation getTextureLocation(IronGolem entity) { return golem; }
        });
        e.registerEntityRenderer(DreamMobs.SUGAR_BOMBER.get(), ctx -> new CreeperRenderer(ctx) {
            @Override public ResourceLocation getTextureLocation(Creeper entity) { return bomber; }
        });
        e.registerEntityRenderer(DreamMobs.CHOCOLATE_MOTH.get(), ctx -> new PhantomRenderer(ctx) {
            @Override public ResourceLocation getTextureLocation(Phantom entity) { return moth; }
        });
        e.registerEntityRenderer(DreamMobs.CANDY_GUARD.get(), ctx -> new HumanoidMobRenderer<CandyGuard, HumanoidModel<CandyGuard>>(
                ctx, new HumanoidModel<>(ctx.bakeLayer(ModelLayers.ZOMBIE)), 0.5F) {
            @Override public ResourceLocation getTextureLocation(CandyGuard entity) { return guard; }
        });
        e.registerEntityRenderer(DreamMobs.MINI_BARON.get(), ctx -> new BaronRenderer<MiniBaron>(ctx, 0.7F));
        e.registerEntityRenderer(DreamMobs.WAFER_BARON.get(), ctx -> new BaronRenderer<WaferBaron>(ctx, 1.2F));
        ResourceLocation crawler = texture("cocoa_crawler"), knight = texture("bitter_knight");
        e.registerEntityRenderer(DreamMobs.COCOA_CRAWLER.get(), ctx -> new SpiderRenderer<CocoaCrawler>(ctx) {
            @Override public ResourceLocation getTextureLocation(CocoaCrawler entity) { return crawler; }
        });
        e.registerEntityRenderer(DreamMobs.BITTER_KNIGHT.get(), ctx -> new HumanoidMobRenderer<BitterKnight, HumanoidModel<BitterKnight>>(
                ctx, new HumanoidModel<>(ctx.bakeLayer(ModelLayers.ZOMBIE)), 0.5F) {
            @Override public ResourceLocation getTextureLocation(BitterKnight entity) { return knight; }
        });
        e.registerEntityRenderer(DreamMobs.BITTER_KING.get(), KingRenderer::new);
        e.registerEntityRenderer(DreamMobs.LAB_GUARD.get(), ctx -> new LabGuardRenderer(ctx, "lab_guard", 1.0F));
        e.registerEntityRenderer(DreamMobs.LAB_CAPTAIN.get(), ctx -> new LabGuardRenderer(ctx, "lab_captain", 1.1F));
        e.registerEntityRenderer(DreamMobs.JELLY_FOLK.get(), JellyFolkRenderer::new);
        e.registerEntityRenderer(DreamMobs.SUGAR_SHARD.get(), ThrownItemRenderer::new);
    }

    private static class BaronRenderer<T extends Mob> extends MobRenderer<T, BaronModel<T>> {
        private static final ResourceLocation TEXTURE = texture("wafer_baron");
        private final float scale;

        BaronRenderer(EntityRendererProvider.Context ctx, float scale) {
            super(ctx, new BaronModel<>(ctx.bakeLayer(BARON)), 0.7F * scale);
            this.scale = scale;
        }

        @Override
        protected void scale(T entity, PoseStack pose, float partialTick) {
            pose.scale(scale, scale, scale);
        }

        @Override
        public ResourceLocation getTextureLocation(T entity) {
            return TEXTURE;
        }
    }

    private static class LabGuardRenderer extends HumanoidMobRenderer<LabGuard, HumanoidModel<LabGuard>> {
        private final ResourceLocation skin;
        private final float size;

        LabGuardRenderer(EntityRendererProvider.Context ctx, String skin, float size) {
            super(ctx, new HumanoidModel<>(ctx.bakeLayer(ModelLayers.ZOMBIE)), 0.5F * size);
            this.skin = texture(skin);
            this.size = size;
        }

        @Override
        protected void scale(LabGuard entity, PoseStack pose, float partialTick) {
            pose.scale(size, size, size);
        }

        @Override
        public ResourceLocation getTextureLocation(LabGuard entity) {
            return skin;
        }
    }

    private static class JellyFolkRenderer extends MobRenderer<JellyFolk, VillagerModel<JellyFolk>> {
        private static final ResourceLocation[] SKINS = java.util.Arrays.stream(JellyFolk.JOBS)
                .map(job -> texture("jelly_folk_" + job)).toArray(ResourceLocation[]::new);

        JellyFolkRenderer(EntityRendererProvider.Context ctx) {
            super(ctx, new VillagerModel<>(ctx.bakeLayer(ModelLayers.WANDERING_TRADER)), 0.4F);
        }

        @Override
        protected void scale(JellyFolk entity, PoseStack pose, float partialTick) {
            pose.scale(0.75F, 0.75F, 0.75F);
        }

        @Override
        public ResourceLocation getTextureLocation(JellyFolk entity) {
            return SKINS[entity.job()];
        }
    }

    /** Hunched, horned and heavy. Uses the animation of the Baron: the parts have the same names. */
    private static class KingRenderer extends MobRenderer<BitterKing, BaronModel<BitterKing>> {
        private static final ResourceLocation TEXTURE = texture("bitter_king");

        KingRenderer(EntityRendererProvider.Context ctx) {
            super(ctx, new BaronModel<>(ctx.bakeLayer(KING)), 1.0F);
        }

        static LayerDefinition createLayer() {
            MeshDefinition mesh = new MeshDefinition();
            PartDefinition root = mesh.getRoot();
            PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                    .texOffs(0, 0).addBox(-10, -18, -6, 20, 18, 12), PartPose.offset(0, 14, 0));
            PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                    .texOffs(0, 30).addBox(-5, -8, -8, 10, 10, 10), PartPose.offset(0, -18, -3));
            head.addOrReplaceChild("horns", CubeListBuilder.create()
                    .texOffs(40, 30).addBox(-9, -13, -4, 4, 9, 4)
                    .texOffs(40, 30).mirror().addBox(5, -13, -4, 4, 9, 4), PartPose.ZERO);
            root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                    .texOffs(64, 0).addBox(-7, -3, -3.5F, 7, 23, 7), PartPose.offset(-10, 0, 0));
            root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                    .texOffs(64, 0).mirror().addBox(0, -3, -3.5F, 7, 23, 7), PartPose.offset(10, 0, 0));
            root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                    .texOffs(64, 32).addBox(-3.5F, 0, -3.5F, 7, 10, 7), PartPose.offset(-5, 14, 0));
            root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                    .texOffs(64, 32).mirror().addBox(-3.5F, 0, -3.5F, 7, 10, 7), PartPose.offset(5, 14, 0));
            return LayerDefinition.create(mesh, 128, 64);
        }

        @Override
        protected void scale(BitterKing entity, PoseStack pose, float partialTick) {
            pose.scale(1.25F, 1.25F, 1.25F);
        }

        @Override
        public ResourceLocation getTextureLocation(BitterKing entity) {
            return TEXTURE;
        }
    }

    /** A puffed-up Góralek in its wrapper with a crown of cream. */
    private static class BaronModel<T extends Mob> extends EntityModel<T> {
        private final ModelPart root, body, rightArm, leftArm, rightLeg, leftLeg;

        BaronModel(ModelPart root) {
            this.root = root;
            body = root.getChild("body");
            rightArm = root.getChild("right_arm");
            leftArm = root.getChild("left_arm");
            rightLeg = root.getChild("right_leg");
            leftLeg = root.getChild("left_leg");
        }

        static LayerDefinition createLayer() {
            MeshDefinition mesh = new MeshDefinition();
            PartDefinition root = mesh.getRoot();
            PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                    .texOffs(0, 0).addBox(-8, -26, -4, 16, 26, 8), PartPose.offset(0, 14, 0));
            body.addOrReplaceChild("crown", CubeListBuilder.create()
                    .texOffs(50, 0).addBox(-6, -31, -4.5F, 12, 5, 9), PartPose.ZERO);
            root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                    .texOffs(0, 36).addBox(-5, -2, -2.5F, 5, 18, 5), PartPose.offset(-8, -6, 0));
            root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                    .texOffs(0, 36).mirror().addBox(0, -2, -2.5F, 5, 18, 5), PartPose.offset(8, -6, 0));
            root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                    .texOffs(24, 36).addBox(-3, 0, -3, 6, 10, 6), PartPose.offset(-4, 14, 0));
            root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                    .texOffs(24, 36).mirror().addBox(-3, 0, -3, 6, 10, 6), PartPose.offset(4, 14, 0));
            return LayerDefinition.create(mesh, 128, 64);
        }

        @Override
        public void setupAnim(T entity, float limbSwing, float limbAmount, float age, float headYaw, float headPitch) {
            float swing = Mth.cos(limbSwing * 0.6662F);
            rightLeg.xRot = swing * 1.2F * limbAmount;
            leftLeg.xRot = -swing * 1.2F * limbAmount;
            rightArm.xRot = -swing * limbAmount;
            leftArm.xRot = swing * limbAmount;
            float hit = Mth.sin(attackTime * Mth.PI); // both arms come down
            rightArm.xRot -= hit * 2.2F;
            leftArm.xRot -= hit * 2.2F;
            rightArm.zRot = 0.12F + Mth.sin(age * 0.07F) * 0.04F;
            leftArm.zRot = -rightArm.zRot;
            body.zRot = swing * 0.06F * limbAmount;
        }

        @Override
        public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay,
                                   float r, float g, float b, float a) {
            root.render(pose, buffer, light, overlay, r, g, b, a);
        }
    }
}
