package com.mcremix.client.car;

import java.util.Calendar;

import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import com.mcremix.car.OffRoader;
import com.mcremix.car.physics.CarSpec;
import com.mcremix.client.EngineParts;
import com.mcremix.client.ModPartialModels;
import com.mcremix.oil.EngineFuel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BannerRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.BannerItem;
import net.minecraft.world.item.DyeColor;

/**
 * Draws an off-roader (0.48.0; two-block tyres set wide since 0.50.1, the rover's body since 0.52.1) from the parts in
 * {@link CarModel}: its chassis, engine and body as fitted (the V6's pistons pumping in a well in its hood since
 * 0.61.0), its seats in their colours, and its running gear where its springs hold it: a solid axle at each end,
 * swinging as its wheels ride up and down, with a coil spring and a damper at each corner, the front wheels steering
 * and every wheel turning as it rolls. The awning takes its paint, or a banner laid over it is drawn there as the game
 * draws a banner's cloth, its top to the front, inside a hem of its own colour; lamps light with the engine, the brakes
 * and reverse. Behind the back seats stands vanilla's chest (0.74.0), half a block's size, its lid lifting as a chest's
 * does while anyone has it open.
 */
public class OffRoaderRenderer extends EntityRenderer<OffRoader> {
	private static final CarSpec SPEC = OffRoader.SPEC;
	/** Where the springs and dampers sit across the car, and how high the frame they push on is. */
	private static final float SPRING_X = 0.50f, SHOCK_X = 0.66f, SHOCK_Z = 0.20f, FRAME_Y = 0.02f, AXLE_TOP = 0.08f;
	/** The steering wheel's hub, body frame, its tilt and how far it turns for the front wheels' full lock. */
	private static final float WHEEL_X = (float) OffRoader.SEAT[0][0], WHEEL_Y = 0.43f, WHEEL_Z = 0.16f;
	private static final float WHEEL_TILT = (float) Math.toRadians(28), WHEEL_TURNS = 3.2f;
	/** Where the driveshafts leave the transfer case, and the differentials' place. */
	private static final float SHAFT_Y = -0.14f, DIFF_X = -0.12f, DIFF_Z = 0.16f;
	/** The awning's cloth, as tools/gen_car_model.py draws it: its underside and top, back and front, half its width. */
	private static final float AWNING_LO = 1.52f, AWNING_HI = 1.56f, AWNING_BACK = -1.98f, AWNING_FRONT = 0.52f,
		AWNING_HALF = 0.875f;
	/**
	 * The V6 (0.61.0): the gasoline engine block's, V6_SIZE metres to its block, its crank along the car and its middle
	 * here, as tools/gen_car_model.py builds it.
	 */
	private static final float V6_SIZE = 0.80f, V6_X = 0, V6_Y = 0.37f, V6_Z = 1.15f;
	/** The game's banner cloth, in blocks: 20 by 40 sixteenths, and one thick. */
	private static final float CLOTH_WIDTH = 1.25f, CLOTH_LENGTH = 2.5f, CLOTH_THICK = 0.0625f;

	private final Quaternionf turn = new Quaternionf();
	private final CarModel.Look look = new CarModel.Look();
	/** A banner's cloth, as the game's banners are drawn. */
	private final ModelPart cloth;
	/** Vanilla's chest (0.74.0): its base, lid and latch, as a chest's renderer draws them. */
	private final ModelPart chestBottom, chestLid, chestLock;
	/** Whether chests are presents today, as vanilla's are from the 24th to the 26th of December. */
	private final boolean xmas;

	public OffRoaderRenderer(EntityRendererProvider.Context context) {
		super(context);
		shadowRadius = 2.0f;
		shadowStrength = 0.8f;
		cloth = context.bakeLayer(ModelLayers.BANNER).getChild("flag");
		ModelPart chest = context.bakeLayer(ModelLayers.CHEST);
		chestBottom = chest.getChild("bottom");
		chestLid = chest.getChild("lid");
		chestLock = chest.getChild("lock");
		Calendar today = Calendar.getInstance();
		xmas = today.get(Calendar.MONTH) + 1 == 12 && today.get(Calendar.DATE) >= 24 && today.get(Calendar.DATE) <= 26;
	}

	@Override
	public void render(OffRoader car, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
		if (CarModel.INSTANCE.loaded()) {
			pose.pushPose();
			car.rotationO.slerp(car.rotation, partial, turn);
			pose.mulPose(turn);
			look.light = light;
			look.headlights = car.engineRunning();
			look.brakeLights = car.braking();
			look.reverseLights = car.engineRunning() && car.gear() < 0;
			drawAll(car, partial, pose, buffers.getBuffer(RenderType.entityCutoutNoCull(CarModel.TEXTURE)), false);
			if (car.has(OffRoader.BODY)) {
				chest(car, partial, pose, buffers, light);
				if (!car.bannerPatterns().isEmpty())
					banner(car, pose, buffers, light);
				drawAll(car, partial, pose, buffers.getBuffer(RenderType.entityTranslucent(CarModel.TEXTURE)), true);
			}
			pose.popPose();
		}
		super.render(car, yaw, partial, pose, buffers, light);
	}

	private void drawAll(OffRoader car, float partial, PoseStack pose, VertexConsumer out, boolean glass) {
		CarModel model = CarModel.INSTANCE;
		int paint = OffRoaderPaint.body(car.paint());
		look.tint(paint);
		model.draw("chassis", pose.last(), out, look, glass);
		// its engine is a Gasoline Engine's V6 (since 0.66.0 the block itself, no engine of its own)
		boolean v6 = car.has(OffRoader.ENGINE);
		if (v6) {
			model.draw("gasoline_engine", pose.last(), out, look, glass);
			v6(car.crank(partial), pose, out, glass);
		}
		if (car.has(OffRoader.BODY)) {
			model.draw("body", pose.last(), out, look, glass);
			// the V6 sits down in a well in the hood, its top at the hood's; with no engine in, the hood is closed
			model.draw(v6 ? "hood_open" : "hood", pose.last(), out, look, glass);
			if (car.banner().getItem() instanceof BannerItem banner && !car.bannerPatterns().isEmpty()) {
				look.tint(OffRoaderPaint.cloth(banner.getColor()));
				model.draw("cloth_hem", pose.last(), out, look, glass);
			} else
				model.draw("awning", pose.last(), out, look, glass);
			for (int i = 0; i < OffRoader.SEATS; i++) {
				DyeColor colour = car.seat(i);
				if (colour == null)
					continue;
				pose.pushPose();
				pose.translate(OffRoader.SEAT[i][0], OffRoader.SEAT[i][1], OffRoader.SEAT[i][2]);
				look.tint(OffRoaderPaint.seat(colour));
				model.draw("seat", pose.last(), out, look, glass);
				pose.popPose();
			}
			look.tint(paint);
			float steer = Mth.lerp(partial, car.steerO, car.steer) / (float) SPEC.maxSteer;
			pose.pushPose();
			pose.translate(WHEEL_X, WHEEL_Y, WHEEL_Z);
			pose.mulPose(Axis.XP.rotation(WHEEL_TILT));
			pose.mulPose(Axis.ZP.rotation(-steer * WHEEL_TURNS));
			model.draw("steering_wheel", pose.last(), out, look, glass);
			pose.popPose();
		}
		float[] hub = new float[4];
		for (int i = 0; i < 4; i++)
			hub[i] = (float) SPEC.hardpointY - Mth.lerp(partial, car.hangO[i], car.hang[i]);
		axle(pose, out, glass, hub[0], hub[1], (float) SPEC.frontAxle, "front_axle");
		axle(pose, out, glass, hub[2], hub[3], (float) SPEC.rearAxle, "rear_axle");
		// the driveshafts from the transfer case to each axle's differential, swinging as the axles ride
		shaft(pose, out, glass, 0.30f, (hub[0] + hub[1]) / 2, (float) SPEC.frontAxle - DIFF_Z);
		shaft(pose, out, glass, -0.40f, (hub[2] + hub[3]) / 2, (float) SPEC.rearAxle + DIFF_Z);
		float steer = Mth.lerp(partial, car.steerO, car.steer);
		for (int i = 0; i < 4; i++) {
			if (!car.hasWheel(i))
				continue;
			boolean front = i < 2, left = i % 2 == 0;
			// kept a tick's turn apart, however far round they are
			float roll = Mth.lerp(partial, car.rollO[i], car.roll[i]);
			pose.pushPose();
			pose.translate(left ? SPEC.halfTrack : -SPEC.halfTrack, hub[i], front ? SPEC.frontAxle : SPEC.rearAxle);
			if (front)
				pose.mulPose(Axis.YP.rotation(steer));
			if (!left)
				pose.mulPose(Axis.YP.rotation((float) Math.PI));
			pose.mulPose(Axis.XP.rotation(left ? roll : -roll));
			model.draw("wheel", pose.last(), out, look, glass);
			pose.popPose();
		}
	}

	/**
	 * The V6's moving parts (0.61.0): its shaft with the crank's pulley, flywheel and fan turning about the car's
	 * length, and its pistons and cam pulleys where EngineParts puts the block's, made the car's size.
	 */
	private void v6(float crank, PoseStack pose, VertexConsumer out, boolean glass) {
		CarModel model = CarModel.INSTANCE;
		pose.pushPose();
		pose.translate(V6_X, V6_Y, V6_Z);
		// the block's crank turns about its x, which runs back along the car
		pose.mulPose(Axis.ZP.rotation(-crank));
		model.draw("v6_crank", pose.last(), out, look, glass);
		pose.popPose();
		EngineParts.place(EngineFuel.GASOLINE, Direction.NORTH, crank, 0, Float.POSITIVE_INFINITY, (part, block) -> {
			// the part's place from the block's middle, made the car's size, and turned with the block into the car
			Matrix4f m = new Matrix4f().translation(-.5f, -.5f, -.5f).mul(block).translate(.5f, .5f, .5f);
			m.setTranslation(m.m30() * V6_SIZE, m.m31() * V6_SIZE, m.m32() * V6_SIZE);
			pose.pushPose();
			pose.translate(V6_X, V6_Y, V6_Z);
			pose.mulPose(Axis.YP.rotation(Mth.HALF_PI));
			pose.mulPoseMatrix(m);
			pose.last().normal().mul(new Matrix3f(m));
			pose.mulPose(Axis.YP.rotation(-Mth.HALF_PI));
			model.draw(part == ModPartialModels.GASOLINE_PISTON ? "v6_piston" : "v6_cam", pose.last(), out, look,
				glass);
			pose.popPose();
		});
	}

	/**
	 * Its chest (0.74.0, where a copper drum stood): vanilla's, at {@link OffRoader#CHEST_SCALE} on the shelf behind
	 * the back seats with its latch to the back, and its lid lifted as far as {@link OffRoader#lid} says, eased as a
	 * chest eases it.
	 */
	private void chest(OffRoader car, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
		float shut = 1 - Mth.lerp(partial, car.lidO, car.lid);
		float open = 1 - shut * shut * shut;
		pose.pushPose();
		pose.translate(OffRoader.CHEST_X, OffRoader.CHEST_Y, OffRoader.CHEST_Z);
		// a chest's model faces south, its latch to +z: turned round, it faces the car's back
		pose.mulPose(Axis.YP.rotation((float) Math.PI));
		pose.scale(OffRoader.CHEST_SCALE, OffRoader.CHEST_SCALE, OffRoader.CHEST_SCALE);
		pose.translate(-0.5f, 0, -0.5f);
		chestLid.xRot = -(open * Mth.HALF_PI);
		chestLock.xRot = chestLid.xRot;
		Material material = xmas ? Sheets.CHEST_XMAS_LOCATION : Sheets.CHEST_LOCATION;
		VertexConsumer out = material.buffer(buffers, RenderType::entityCutout);
		chestLid.render(pose, out, light, OverlayTexture.NO_OVERLAY);
		chestLock.render(pose, out, light, OverlayTexture.NO_OVERLAY);
		chestBottom.render(pose, out, light, OverlayTexture.NO_OVERLAY);
		pose.popPose();
	}

	/**
	 * The banner laid over the awning: the game's banner cloth, face up with its top to the front, filling the awning
	 * where its stripes were.
	 */
	private void banner(OffRoader car, PoseStack pose, MultiBufferSource buffers, int light) {
		pose.pushPose();
		// the cloth's face is to -z, a thickness in from it, its top at y 0 and the rest below
		pose.translate(0, AWNING_LO - (AWNING_HI - AWNING_LO), AWNING_FRONT);
		pose.mulPose(Axis.YP.rotation((float) Math.PI));
		pose.mulPose(Axis.XP.rotation((float) Math.PI / 2));
		pose.scale(2 * AWNING_HALF / CLOTH_WIDTH, (AWNING_FRONT - AWNING_BACK) / CLOTH_LENGTH,
			(AWNING_HI - AWNING_LO) / CLOTH_THICK);
		BannerRenderer.renderPatterns(pose, buffers, light, OverlayTexture.NO_OVERLAY, cloth, ModelBakery.BANNER_BASE,
			true, car.bannerPatterns());
		pose.popPose();
	}

	/** An axle between its two hubs, tipped as they stand, with the spring and damper over each end. */
	private void axle(PoseStack pose, VertexConsumer out, boolean glass, float left, float right, float z, String part) {
		CarModel model = CarModel.INSTANCE;
		float mid = (left + right) / 2, tip = (left - right) / (float) (2 * SPEC.halfTrack);
		pose.pushPose();
		pose.translate(0, mid, z);
		pose.mulPose(Axis.ZP.rotation((float) Math.atan(tip)));
		model.draw(part, pose.last(), out, look, glass);
		pose.popPose();
		for (int side = -1; side <= 1; side += 2) {
			// the spring from the axle's top up to the frame, squeezed as the wheel rides up
			float x = side * SPRING_X, base = mid + x * tip + AXLE_TOP;
			stretch(pose, out, glass, "spring", x, base, z, FRAME_Y - base);
			float sx = side * SHOCK_X, sBase = mid + sx * tip + AXLE_TOP * 0.5f;
			stretch(pose, out, glass, "shock", sx, sBase, z + (z > 0 ? -SHOCK_Z : SHOCK_Z), FRAME_Y + 0.1f - sBase);
		}
	}

	/** A driveshaft from the transfer case at {@code fromZ} to a differential at {@code y, toZ}. */
	private void shaft(PoseStack pose, VertexConsumer out, boolean glass, float fromZ, float y, float toZ) {
		float dx = DIFF_X, dy = y - SHAFT_Y, dz = toZ - fromZ;
		float length = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
		pose.pushPose();
		pose.translate(0, SHAFT_Y, fromZ);
		pose.mulPose(Axis.YP.rotation((float) Math.atan2(dx, dz)));
		pose.mulPose(Axis.XP.rotation((float) -Math.asin(dy / length)));
		pose.scale(1, 1, length);
		CarModel.INSTANCE.draw("driveshaft", pose.last(), out, look, glass);
		pose.popPose();
	}

	/** A part a metre tall drawn {@code height} tall, standing at {@code x, y, z}. */
	private void stretch(PoseStack pose, VertexConsumer out, boolean glass, String part, float x, float y, float z,
		float height) {
		if (height <= 0.01f)
			return;
		pose.pushPose();
		pose.translate(x, y, z);
		pose.scale(1, height, 1);
		CarModel.INSTANCE.draw(part, pose.last(), out, look, glass);
		pose.popPose();
	}

	@Override
	public ResourceLocation getTextureLocation(OffRoader car) {
		return CarModel.TEXTURE;
	}
}
