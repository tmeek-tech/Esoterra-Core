package com.mcremix.client;

import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

import com.mcremix.McRemix;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RegisterDimensionSpecialEffectsEvent;

/**
 * The moon's sky (the design, "Sky"): black day and night, with stars always out, sharp and steady; the sun a hard
 * white disc with no glow round it; and Earth hanging still above the southern horizon, full at the moon's midnight and
 * new at its noon, lit on the side the sun is on. No clouds, no rain, and no colour at sunrise or sunset.
 */
public class MoonSky extends DimensionSpecialEffects {
	public static final ResourceLocation ID = McRemix.asResource("moon");
	private static final ResourceLocation SUN = McRemix.asResource("textures/environment/moon_sun.png");
	private static final ResourceLocation EARTH = McRemix.asResource("textures/environment/earth_phases.png");
	/** How high Earth stands over the southern horizon, in degrees. */
	private static final float EARTH_ELEVATION = 35;

	@Nullable
	private VertexBuffer stars;

	public MoonSky() {
		super(Float.NaN, true, SkyType.NORMAL, false, false);
	}

	public static void register(RegisterDimensionSpecialEffectsEvent event) {
		event.register(ID, new MoonSky());
	}

	@Override
	public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) {
		return Vec3.ZERO;
	}

	@Override
	public boolean isFoggyAt(int x, int y) {
		return false;
	}

	@Override
	@Nullable
	public float[] getSunriseColor(float timeOfDay, float partialTicks) {
		return null;
	}

	@Override
	public boolean renderClouds(ClientLevel level, int ticks, float partialTick, PoseStack poseStack, double camX,
		double camY, double camZ, Matrix4f projection) {
		return true;
	}

	@Override
	public boolean renderSnowAndRain(ClientLevel level, int ticks, float partialTick, LightTexture lightTexture,
		double camX, double camY, double camZ) {
		return true;
	}

	@Override
	public boolean tickRain(ClientLevel level, int ticks, Camera camera) {
		return true;
	}

	@Override
	public boolean renderSky(ClientLevel level, int ticks, float partialTick, PoseStack poseStack, Camera camera,
		Matrix4f projection, boolean isFoggy, Runnable setupFog) {
		float timeOfDay = level.getTimeOfDay(partialTick);
		FogRenderer.setupNoFog();
		RenderSystem.depthMask(false);
		RenderSystem.enableBlend();

		// stars and sun turn with the day, as at home
		poseStack.pushPose();
		poseStack.mulPose(Axis.YP.rotationDegrees(-90.0F));
		poseStack.mulPose(Axis.XP.rotationDegrees(timeOfDay * 360.0F));
		RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE,
			GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
		RenderSystem.setShaderColor(1, 1, 1, 1);
		VertexBuffer starBuffer = stars();
		starBuffer.bind();
		starBuffer.drawWithShader(poseStack.last().pose(), projection, GameRenderer.getPositionColorShader());
		VertexBuffer.unbind();
		poseStack.popPose();

		// Earth stays where it is, over the southern horizon
		poseStack.pushPose();
		poseStack.mulPose(Axis.XP.rotationDegrees(90 - EARTH_ELEVATION));
		RenderSystem.defaultBlendFunc();
		int frame = earthPhase(timeOfDay);
		float u0 = (frame % 4) / 4f, v0 = (frame / 4) / 2f, u1 = u0 + 0.25f, v1 = v0 + 0.5f;
		quad(poseStack.last().pose(), EARTH, 26, u0, v0, u1, v1);
		poseStack.popPose();

		poseStack.pushPose();
		poseStack.mulPose(Axis.YP.rotationDegrees(-90.0F));
		poseStack.mulPose(Axis.XP.rotationDegrees(timeOfDay * 360.0F));
		RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE,
			GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
		quad(poseStack.last().pose(), SUN, 22, 0, 0, 1, 1);
		poseStack.popPose();

		RenderSystem.setShaderColor(1, 1, 1, 1);
		RenderSystem.disableBlend();
		RenderSystem.defaultBlendFunc();
		RenderSystem.depthMask(true);
		setupFog.run();
		return true;
	}

	/**
	 * Which of Earth's eight looks to show: full (0) at the moon's midnight, new (4) at its noon, lit on the east side
	 * in the morning (1 to 3) and the west in the afternoon (5 to 7).
	 */
	static int earthPhase(float timeOfDay) {
		float fromMidnight = Math.abs(timeOfDay - 0.5f) * 2;
		int k = Math.round(fromMidnight * 4);
		boolean morning = timeOfDay > 0.5f;
		return k == 0 || k == 4 || morning ? k : 8 - k;
	}

	private static void quad(Matrix4f pose, ResourceLocation texture, float size, float u0, float v0, float u1,
		float v1) {
		RenderSystem.setShader(GameRenderer::getPositionTexShader);
		RenderSystem.setShaderTexture(0, texture);
		BufferBuilder builder = Tesselator.getInstance().getBuilder();
		builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
		builder.vertex(pose, -size, 100.0F, -size).uv(u0, v0).endVertex();
		builder.vertex(pose, size, 100.0F, -size).uv(u1, v0).endVertex();
		builder.vertex(pose, size, 100.0F, size).uv(u1, v1).endVertex();
		builder.vertex(pose, -size, 100.0F, size).uv(u0, v1).endVertex();
		BufferUploader.drawWithShader(builder.end());
	}

	private VertexBuffer stars() {
		if (stars != null)
			return stars;
		BufferBuilder builder = Tesselator.getInstance().getBuilder();
		RenderSystem.setShader(GameRenderer::getPositionColorShader);
		stars = new VertexBuffer(VertexBuffer.Usage.STATIC);
		BufferBuilder.RenderedBuffer buffer = drawStars(builder);
		stars.bind();
		stars.upload(buffer);
		VertexBuffer.unbind();
		return stars;
	}

	/** Vanilla's stars, but more of them, brighter and of a few colours, as they look with no air in the way. */
	private static BufferBuilder.RenderedBuffer drawStars(BufferBuilder builder) {
		RandomSource random = RandomSource.create(4246L);
		builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
		for (int i = 0; i < 4000; ++i) {
			double x = random.nextFloat() * 2.0F - 1.0F, y = random.nextFloat() * 2.0F - 1.0F,
				z = random.nextFloat() * 2.0F - 1.0F;
			double size = 0.08F + random.nextFloat() * random.nextFloat() * 0.2F;
			double length = x * x + y * y + z * z;
			float bright = 0.45f + random.nextFloat() * 0.55f;
			float tint = random.nextFloat();
			float r = bright * (tint < 0.15f ? 0.8f : 1), g = bright * (tint > 0.9f ? 0.9f : 1),
				b = bright * (tint > 0.9f ? 0.75f : 1);
			if (length >= 1.0D || length <= 0.01D)
				continue;
			length = 1.0D / Math.sqrt(length);
			x *= length;
			y *= length;
			z *= length;
			double px = x * 100.0D, py = y * 100.0D, pz = z * 100.0D;
			double yaw = Math.atan2(x, z), sinYaw = Math.sin(yaw), cosYaw = Math.cos(yaw);
			double pitch = Math.atan2(Math.sqrt(x * x + z * z), y), sinPitch = Math.sin(pitch), cosPitch = Math.cos(pitch);
			double spin = random.nextDouble() * Math.PI * 2.0D, sinSpin = Math.sin(spin), cosSpin = Math.cos(spin);
			for (int j = 0; j < 4; ++j) {
				double a = ((j & 2) - 1) * size, c = ((j + 1 & 2) - 1) * size;
				double d = a * cosSpin - c * sinSpin, e = c * cosSpin + a * sinSpin;
				double f = d * sinPitch, h = -d * cosPitch;
				double vx = h * sinYaw - e * cosYaw, vz = e * sinYaw + h * cosYaw;
				builder.vertex(px + vx, py + f, pz + vz).color(r, g, b, 1.0f).endVertex();
			}
		}
		return builder.end();
	}
}
