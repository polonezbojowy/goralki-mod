package com.goralki.mod;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** The sky of the Dream: a lollipop sun, a bitten biscuit moon, a donut planet, a rainbow and cotton candy clouds. */
public class DreamSky extends DimensionSpecialEffects {
    private static final ResourceLocation SUN = texture("sun"), MOON = texture("moon"), DONUT = texture("donut"), CLOUD = texture("cloud");
    private static final int[] RAINBOW = {0xFF5C7A, 0xFFA04D, 0xFFE066, 0x7EE08A, 0x6CC4FF, 0xB48CFF};
    private static final int[] STARS = {0xFFFFFF, 0xFF9CD0, 0x9CE8FF, 0xFFE58A, 0xC8A0FF};

    public DreamSky() {
        super(Float.NaN, true, SkyType.NORMAL, false, false);
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation(GoralkiMod.MODID, "textures/environment/" + name + ".png");
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 fog, float brightness) {
        // never black: the nights are purple
        double night = 1.0D - brightness;
        return fog.scale(brightness * 0.86D + 0.14D).add(0.11D * night, 0.05D * night, 0.17D * night);
    }

    @Override
    public boolean isFoggyAt(int x, int y) {
        return false;
    }

    @Override
    public float[] getSunriseColor(float time, float partialTick) {
        return null; // the whole sky changes its color instead
    }

    @Override
    public boolean renderClouds(ClientLevel level, int ticks, float partialTick, PoseStack pose, double x, double y, double z, Matrix4f projection) {
        return true; // they are a part of the sky
    }

    @Override
    public boolean renderSky(ClientLevel level, int ticks, float partialTick, PoseStack pose, Camera camera, Matrix4f projection,
                             boolean foggy, Runnable setupFog) {
        setupFog.run();
        if (foggy || camera.getFluidInCamera() != net.minecraft.world.level.material.FogType.NONE) return true;

        float day = Mth.clamp(Mth.cos(level.getTimeOfDay(partialTick) * Mth.TWO_PI) * 2.0F + 0.5F, 0.0F, 1.0F);
        float dusk = Mth.clamp(1.0F - Math.abs(Mth.cos(level.getTimeOfDay(partialTick) * Mth.TWO_PI)) * 2.6F, 0.0F, 1.0F);
        float clear = 1.0F - level.getRainLevel(partialTick) * 0.8F;
        Vec3 biome = level.getSkyColor(camera.getPosition(), partialTick);
        float time = ticks + partialTick;

        FogRenderer.levelFogColor();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.disableCull();
        dome(pose.last().pose(), biome, day, dusk);

        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        stars(pose, level, time, partialTick, (1.0F - day * 0.85F) * clear);
        RenderSystem.defaultBlendFunc();
        rainbow(pose.last().pose(), 0.38F * day * clear);

        // the donut does not move
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(148.0F));
        pose.mulPose(Axis.XP.rotationDegrees(38.0F));
        pose.mulPose(Axis.ZP.rotationDegrees(24.0F));
        picture(pose.last().pose(), DONUT, 21.0F, (0.55F + 0.35F * (1.0F - day)) * clear);
        pose.popPose();

        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-90.0F));
        pose.mulPose(Axis.XP.rotationDegrees(level.getTimeOfDay(partialTick) * 360.0F));
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(time * 0.15F)); // the lollipop turns slowly
        picture(pose.last().pose(), SUN, 27.0F, clear);
        pose.popPose();
        pose.mulPose(Axis.XP.rotationDegrees(180.0F));
        picture(pose.last().pose(), MOON, 20.0F, clear);
        pose.popPose();

        clouds(pose, time, day, clear);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
        return true;
    }

    private static float mix(float a, float b, float t) {
        return a + (b - a) * t;
    }

    /** From the color of the fog at the horizon over pink to the color of the biome above. */
    private static void dome(Matrix4f m, Vec3 biome, float day, float dusk) {
        float[] fog = RenderSystem.getShaderFogColor();
        float[][] rows = {
                {-20, fog[0], fog[1], fog[2]},
                {2, fog[0], fog[1], fog[2]},
                {16, mix(0.30F, 1.0F, day), mix(0.14F, 0.72F, day), mix(0.42F, 0.86F, day)},
                {45, mix(0.13F, (float) biome.x * 0.5F + 0.42F, day), mix(0.07F, (float) biome.y * 0.55F + 0.28F, day), mix(0.27F, (float) biome.z * 0.4F + 0.58F, day)},
                {90, mix(0.05F, 0.46F, day), mix(0.03F, 0.48F, day), mix(0.14F, 0.95F, day)}};
        for (int i = 1; i < 4; i++) { // orange evenings
            rows[i][1] = mix(rows[i][1], 1.0F, dusk * (0.65F - 0.15F * i));
            rows[i][2] = mix(rows[i][2], 0.55F, dusk * (0.55F - 0.12F * i));
        }
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int r = 0; r < rows.length - 1; r++) {
            for (int i = 0; i < 24; i++) {
                corner(b, m, rows[r], i);
                corner(b, m, rows[r], i + 1);
                corner(b, m, rows[r + 1], i + 1);
                corner(b, m, rows[r + 1], i);
            }
        }
        BufferUploader.drawWithShader(b.end());
    }

    private static void corner(BufferBuilder b, Matrix4f m, float[] row, int step) {
        float up = row[0] * Mth.DEG_TO_RAD, a = step * Mth.TWO_PI / 24;
        b.vertex(m, Mth.cos(a) * Mth.cos(up) * 100, Mth.sin(up) * 100, Mth.sin(a) * Mth.cos(up) * 100)
                .color(row[1], row[2], row[3], 1.0F).endVertex();
    }

    private static void stars(PoseStack pose, ClientLevel level, float time, float partialTick, float alpha) {
        if (alpha <= 0.02F) return;
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-90.0F));
        pose.mulPose(Axis.XP.rotationDegrees(level.getTimeOfDay(partialTick) * 360.0F));
        Matrix4f m = pose.last().pose();
        RandomSource random = RandomSource.create(1892L);
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i < 700; i++) {
            Vec3 d = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize();
            Vec3 side = d.cross(Math.abs(d.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
            Vec3 up = d.cross(side);
            double size = 0.16 + random.nextDouble() * random.nextDouble() * 0.55;
            int color = STARS[random.nextInt(STARS.length)];
            int a = (int) (255 * alpha * (0.55F + 0.45F * Mth.sin(time * (0.02F + (i % 7) * 0.01F) + i)));
            Vec3 at = d.scale(99);
            Vec3[] corners = {at.add(side.scale(size)), at.add(up.scale(size)), at.subtract(side.scale(size)), at.subtract(up.scale(size))};
            for (Vec3 c : corners) {
                b.vertex(m, (float) c.x, (float) c.y, (float) c.z).color(color >> 16 & 255, color >> 8 & 255, color & 255, Math.max(0, a)).endVertex();
            }
        }
        BufferUploader.drawWithShader(b.end());
        pose.popPose();
    }

    /** A leaning arch from horizon to horizon in the north. */
    private static void rainbow(Matrix4f m, float alpha) {
        if (alpha <= 0.02F) return;
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int c = 0; c < RAINBOW.length; c++) {
            float outer = 62 - c * 2.4F, inner = outer - 2.4F;
            for (int i = 0; i < 40; i++) {
                float a0 = Mth.PI * i / 40, a1 = Mth.PI * (i + 1) / 40;
                float fade0 = alpha * Math.min(1, Mth.sin(a0) * 2.2F), fade1 = alpha * Math.min(1, Mth.sin(a1) * 2.2F);
                arch(b, m, outer, a0, RAINBOW[c], fade0);
                arch(b, m, outer, a1, RAINBOW[c], fade1);
                arch(b, m, inner, a1, RAINBOW[c], fade1);
                arch(b, m, inner, a0, RAINBOW[c], fade0);
            }
        }
        BufferUploader.drawWithShader(b.end());
    }

    private static void arch(BufferBuilder b, Matrix4f m, float radius, float angle, int color, float alpha) {
        b.vertex(m, Mth.cos(angle) * radius, Mth.sin(angle) * radius - 4, -72)
                .color(color >> 16 & 255, color >> 8 & 255, color & 255, (int) (alpha * 255)).endVertex();
    }

    /** A square picture straight above, turned by the pose. */
    private static void picture(Matrix4f m, ResourceLocation texture, float size, float alpha) {
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, texture);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, alpha);
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        b.vertex(m, -size, 98, -size).uv(0, 0).endVertex();
        b.vertex(m, size, 98, -size).uv(1, 0).endVertex();
        b.vertex(m, size, 98, size).uv(1, 1).endVertex();
        b.vertex(m, -size, 98, size).uv(0, 1).endVertex();
        BufferUploader.drawWithShader(b.end());
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static void clouds(PoseStack pose, float time, float day, float clear) {
        RandomSource random = RandomSource.create(77L);
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, CLOUD);
        for (int i = 0; i < 26; i++) {
            float around = random.nextFloat() * 360 + time * (0.006F + random.nextFloat() * 0.008F);
            float height = 11 + random.nextFloat() * random.nextFloat() * 42;
            float size = 9 + random.nextFloat() * 13;
            int tint = random.nextInt(3); // pink, blue or vanilla
            float light = mix(0.42F, 1.0F, day);
            float[] c = tint == 0 ? new float[]{1.0F, 0.74F, 0.88F} : tint == 1 ? new float[]{0.74F, 0.9F, 1.0F} : new float[]{1.0F, 0.96F, 0.85F};
            RenderSystem.setShaderColor(c[0] * light, c[1] * light, c[2] * light, 0.82F * (0.5F + 0.5F * clear));
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(around));
            pose.mulPose(Axis.XP.rotationDegrees(-height));
            Matrix4f m = pose.last().pose();
            BufferBuilder b = Tesselator.getInstance().getBuilder();
            b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
            // looking towards +z after the turn
            b.vertex(m, -size, -size * 0.5F, 95).uv(0, 1).endVertex();
            b.vertex(m, size, -size * 0.5F, 95).uv(1, 1).endVertex();
            b.vertex(m, size, size * 0.5F, 95).uv(1, 0).endVertex();
            b.vertex(m, -size, size * 0.5F, 95).uv(0, 0).endVertex();
            BufferUploader.drawWithShader(b.end());
            pose.popPose();
        }
    }
}
