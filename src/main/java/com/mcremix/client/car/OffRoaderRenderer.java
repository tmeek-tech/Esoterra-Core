package com.mcremix.client.car;

import org.joml.Quaternionf;

import com.mcremix.car.OffRoader;
import com.mcremix.car.physics.CarSpec;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.DyeColor;

/**
 * Draws an off-roader (0.48.0) from the parts in {@link CarModel}: its chassis, engine and body as fitted, its seats in
 * their colours, and its running gear where its springs hold it: a solid axle at each end, swinging as its wheels ride
 * up and down, with a coil spring and a damper at each corner, the front wheels steering and every wheel turning as it
 * rolls. The body takes its paint; lamps light with the engine, the brakes and reverse.
 */
public class OffRoaderRenderer extends EntityRenderer<OffRoader> {
	private static final CarSpec SPEC = OffRoader.SPEC;
	/** Where the springs and dampers sit across the car, and how high the frame they push on is. */
	private static final float SPRING_X = 0.50f, SHOCK_X = 0.60f, SHOCK_Z = 0.16f, FRAME_Y = 0.02f, AXLE_TOP = 0.07f;
	/** The steering wheel's hub, body frame, its tilt and how far it turns for the front wheels' full lock. */
	private static final float WHEEL_X = (float) OffRoader.SEAT[0][0], WHEEL_Y = 0.43f, WHEEL_Z = 0.16f;
	private static final float WHEEL_TILT = (float) Math.toRadians(28), WHEEL_TURNS = 3.2f;
	/** The spare on the tailgate; where the driveshafts leave the transfer case, and the differentials' place. */
	private static final float SPARE_Y = 0.30f, SPARE_Z = -2.28f, SHAFT_Y = -0.14f, DIFF_X = -0.12f, DIFF_Z = 0.15f;

	private final Quaternionf turn = new Quaternionf();
	private final CarModel.Look look = new CarModel.Look();

	public OffRoaderRenderer(EntityRendererProvider.Context context) {
		super(context);
		shadowRadius = 1.3f;
		shadowStrength = 0.8f;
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
			if (car.has(OffRoader.BODY))
				drawAll(car, partial, pose, buffers.getBuffer(RenderType.entityTranslucent(CarModel.TEXTURE)), true);
			pose.popPose();
		}
		super.render(car, yaw, partial, pose, buffers, light);
	}

	private void drawAll(OffRoader car, float partial, PoseStack pose, VertexConsumer out, boolean glass) {
		CarModel model = CarModel.INSTANCE;
		int paint = OffRoaderPaint.body(car.paint());
		look.tint(paint);
		model.draw("chassis", pose.last(), out, look, glass);
		if (car.has(OffRoader.ENGINE))
			model.draw("engine", pose.last(), out, look, glass);
		if (car.has(OffRoader.BODY)) {
			model.draw("body", pose.last(), out, look, glass);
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
			// the spare, on the tailgate
			pose.pushPose();
			pose.translate(0, SPARE_Y, SPARE_Z);
			pose.mulPose(Axis.YP.rotation((float) (-Math.PI / 2)));
			model.draw("wheel", pose.last(), out, look, glass);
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
