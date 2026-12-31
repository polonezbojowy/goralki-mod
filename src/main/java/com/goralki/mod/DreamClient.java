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
import net.minecraft.client.model.CodModel;
import net.minecraft.client.model.SheepFurModel;
import net.minecraft.client.model.SheepModel;
import net.minecraft.client.model.SquidModel;
import net.minecraft.client.renderer.entity.BeeRenderer;
import net.minecraft.client.renderer.entity.ChickenRenderer;
import net.minecraft.client.renderer.entity.EndermanRenderer;
import net.minecraft.client.renderer.entity.PigRenderer;
import net.minecraft.client.renderer.entity.SkeletonRenderer;
import net.minecraft.client.renderer.entity.SquidRenderer;
import net.minecraft.client.renderer.entity.ZombieRenderer;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Zombie;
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

        ResourceLocation zombie = texture("marzipan_zombie"), skeleton = texture("candy_skeleton"), mint = texture("mint_bomber"),
                spider = texture("caramel_spider"), wanderer = texture("licorice_wanderer"), chicken = texture("marshmallow_chicken"),
                pig = texture("gingerbread_pig"), bee = texture("caramel_bee"), squid = texture("jelly_squid"), fish = texture("gummy_fish");
        e.registerEntityRenderer(DreamMobs.MARZIPAN_ZOMBIE.get(), ctx -> new ZombieRenderer(ctx) {
            @Override public ResourceLocation getTextureLocation(Zombie entity) { return zombie; }
        });
        e.registerEntityRenderer(DreamMobs.CANDY_SKELETON.get(), ctx -> new SkeletonRenderer(ctx) {
            @Override public ResourceLocation getTextureLocation(AbstractSkeleton entity) { return skeleton; }
        });
        e.registerEntityRenderer(DreamMobs.MINT_BOMBER.get(), ctx -> new CreeperRenderer(ctx) {
            @Override public ResourceLocation getTextureLocation(Creeper entity) { return mint; }
        });
        e.registerEntityRenderer(DreamMobs.CARAMEL_SPIDER.get(), ctx -> new SpiderRenderer<CandyCreatures.CaramelSpider>(ctx) {
            @Override public ResourceLocation getTextureLocation(CandyCreatures.CaramelSpider entity) { return spider; }
        });
        e.registerEntityRenderer(DreamMobs.LICORICE_WANDERER.get(), ctx -> new EndermanRenderer(ctx) {
            @Override public ResourceLocation getTextureLocation(EnderMan entity) { return wanderer; }
        });
        e.registerEntityRenderer(DreamMobs.MARSHMALLOW_CHICKEN.get(), ctx -> new ChickenRenderer(ctx) {
            @Override public ResourceLocation getTextureLocation(Chicken entity) { return chicken; }
        });
        e.registerEntityRenderer(DreamMobs.GINGERBREAD_PIG.get(), ctx -> new PigRenderer(ctx) {
            @Override public ResourceLocation getTextureLocation(Pig entity) { return pig; }
        });
        e.registerEntityRenderer(DreamMobs.COTTON_SHEEP.get(), CottonSheepRenderer::new);
        e.registerEntityRenderer(DreamMobs.CARAMEL_BEE.get(), ctx -> new BeeRenderer(ctx) {
            @Override public ResourceLocation getTextureLocation(Bee entity) { return bee; }
        });
        e.registerEntityRenderer(DreamMobs.JELLY_SQUID.get(), ctx -> new SquidRenderer<CandyCreatures.JellySquid>(ctx,
                new SquidModel<>(ctx.bakeLayer(ModelLayers.SQUID))) {
            @Override public ResourceLocation getTextureLocation(CandyCreatures.JellySquid entity) { return squid; }
        });
        e.registerEntityRenderer(DreamMobs.GUMMY_FISH.get(), ctx -> new MobRenderer<CandyCreatures.GummyFish, CodModel<CandyCreatures.GummyFish>>(
                ctx, new CodModel<>(ctx.bakeLayer(ModelLayers.COD)), 0.3F) {
            @Override public ResourceLocation getTextureLocation(CandyCreatures.GummyFish entity) { return fish; }
            @Override
            protected void setupRotations(CandyCreatures.GummyFish entity, PoseStack pose, float age, float yaw, float partialTick) {
                super.setupRotations(entity, pose, age, yaw, partialTick);
                pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(4.3F * Mth.sin(0.6F * age)));
                if (!entity.isInWater()) { // lies on its side
                    pose.translate(0.1F, 0.1F, -0.1F);
                    pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(90.0F));
                }
            }
        });
    }

    /** The sky of the Dream, see DreamSky. */
    @SubscribeEvent
    public static void sky(net.minecraftforge.client.event.RegisterDimensionSpecialEffectsEvent e) {
        e.register(GoralkiMod.DREAM.location(), new DreamSky());
    }

    @SubscribeEvent
    public static void setup(net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent e) {
        e.enqueueWork(() -> {
            net.minecraft.client.renderer.ItemBlockRenderTypes.setRenderLayer(CandyBlocks.MILK.get(), net.minecraft.client.renderer.RenderType.translucent());
            net.minecraft.client.renderer.ItemBlockRenderTypes.setRenderLayer(CandyBlocks.FLOWING_MILK.get(), net.minecraft.client.renderer.RenderType.translucent());
            milkLook();
        });
    }

    /**
     * Milk has the fluid type of water, so that swimming, boats, fish and everything else works. Only its look is
     * different, and the game asks the fluid type for it: this puts a small detour in front of the look of water.
     */
    private static void milkLook() {
        net.minecraftforge.fluids.FluidType type = net.minecraftforge.common.ForgeMod.WATER_TYPE.get();
        if (!(type.getRenderPropertiesInternal() instanceof net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions water)) return;
        ResourceLocation still = new ResourceLocation(GoralkiMod.MODID, "block/milk_still");
        ResourceLocation flow = new ResourceLocation(GoralkiMod.MODID, "block/milk_flow");
        try {
            net.minecraftforge.fml.util.ObfuscationReflectionHelper.setPrivateValue(net.minecraftforge.fluids.FluidType.class, type,
                    new MilkLook(water, still, flow), "renderProperties");
        } catch (RuntimeException e) { // then it looks like white water
            com.mojang.logging.LogUtils.getLogger().warn("Milk keeps the look of water", e);
        }
    }

    private record MilkLook(net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions water, ResourceLocation still,
                            ResourceLocation flow) implements net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions {
        private static boolean isMilk(net.minecraft.world.level.material.FluidState state) {
            return state.is(CandyBlocks.MILK.get()) || state.is(CandyBlocks.FLOWING_MILK.get());
        }

        @Override public int getTintColor() { return water.getTintColor(); }
        @Override public ResourceLocation getStillTexture() { return water.getStillTexture(); }
        @Override public ResourceLocation getFlowingTexture() { return water.getFlowingTexture(); }
        @Override public ResourceLocation getOverlayTexture() { return water.getOverlayTexture(); }
        @Override public ResourceLocation getRenderOverlayTexture(net.minecraft.client.Minecraft mc) { return water.getRenderOverlayTexture(mc); }

        @Override
        public int getTintColor(net.minecraft.world.level.material.FluidState state, net.minecraft.world.level.BlockAndTintGetter level, net.minecraft.core.BlockPos pos) {
            return water.getTintColor(state, level, pos);
        }

        @Override
        public ResourceLocation getStillTexture(net.minecraft.world.level.material.FluidState state, net.minecraft.world.level.BlockAndTintGetter level, net.minecraft.core.BlockPos pos) {
            return isMilk(state) ? still : water.getStillTexture(state, level, pos);
        }

        @Override
        public ResourceLocation getFlowingTexture(net.minecraft.world.level.material.FluidState state, net.minecraft.world.level.BlockAndTintGetter level, net.minecraft.core.BlockPos pos) {
            return isMilk(state) ? flow : water.getFlowingTexture(state, level, pos);
        }

        @Override
        public ResourceLocation getOverlayTexture(net.minecraft.world.level.material.FluidState state, net.minecraft.world.level.BlockAndTintGetter level, net.minecraft.core.BlockPos pos) {
            return isMilk(state) ? null : water.getOverlayTexture(state, level, pos);
        }
    }

    /** Grass has the color of its biome. */
    @SubscribeEvent
    public static void blockColors(net.minecraftforge.client.event.RegisterColorHandlersEvent.Block e) {
        e.register((state, level, pos, tint) -> level == null || pos == null ? GRASS_ITEM
                : net.minecraft.client.renderer.BiomeColors.getAverageGrassColor(level, pos),
                CandyBlocks.SUGAR_GRASS_BLOCK.get(), CandyBlocks.SUGAR_GRASS.get());
    }

    private static final int GRASS_ITEM = 0xF3AACF;

    @SubscribeEvent
    public static void itemColors(net.minecraftforge.client.event.RegisterColorHandlersEvent.Item e) {
        e.register((stack, tint) -> GRASS_ITEM, CandyBlocks.SUGAR_GRASS_BLOCK.get(), CandyBlocks.SUGAR_GRASS.get());
    }

    /** The coat is a layer of its own, so that shearing takes it away. */
    private static class CottonSheepRenderer extends MobRenderer<CandyCreatures.CottonSheep, SheepModel<CandyCreatures.CottonSheep>> {
        private static final ResourceLocation SKIN = texture("cotton_sheep"), FUR = texture("cotton_sheep_fur");

        CottonSheepRenderer(EntityRendererProvider.Context ctx) {
            super(ctx, new SheepModel<>(ctx.bakeLayer(ModelLayers.SHEEP)), 0.7F);
            SheepFurModel<CandyCreatures.CottonSheep> fur = new SheepFurModel<>(ctx.bakeLayer(ModelLayers.SHEEP_FUR));
            addLayer(new net.minecraft.client.renderer.entity.layers.RenderLayer<>(this) {
                @Override
                public void render(PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffers, int light, CandyCreatures.CottonSheep sheep,
                                   float limbSwing, float limbAmount, float partialTick, float age, float headYaw, float headPitch) {
                    if (sheep.isSheared() || sheep.isInvisible()) return;
                    coloredCutoutModelCopyLayerRender(getParentModel(), fur, FUR, pose, buffers, light, sheep, limbSwing, limbAmount,
                            age, headYaw, headPitch, partialTick, 1.0F, 1.0F, 1.0F);
                }
            });
        }

        @Override
        public ResourceLocation getTextureLocation(CandyCreatures.CottonSheep entity) {
            return SKIN;
        }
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
