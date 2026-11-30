package com.mcremix.client;

import com.mcremix.blastfurnace.BessemerConverterBlock;
import com.mcremix.blastfurnace.BessemerConverterBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;

import dev.engine_room.flywheel.lib.transform.TransformStack;
import net.createmod.catnip.math.AngleHelper;
import net.createmod.catnip.platform.ForgeCatnipServices;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.AxisDirection;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fluids.FluidStack;

/**
 * The Bessemer converter's vessel tips about its trunnions, the glow of its metal in its mouth, and the drive shaft's
 * end turns where it goes into the cradle (0.53.0). The stream falls from its mouth to where the server says it lands.
 * Drawn here even with Flywheel on: the converter has no visual.
 */
public class BessemerConverterRenderer extends SafeBlockEntityRenderer<BessemerConverterBlockEntity> {
	/** The metal's surface in its mouth, in pixels as the vessel is modelled, mouth to the south. */
	private static final float MOUTH_X0 = 6 / 16f, MOUTH_X1 = 10 / 16f, MOUTH_Z0 = 8.5f / 16, MOUTH_Z1 = 12.5f / 16,
		MOUTH_Y0 = 13.5f / 16, MOUTH_Y1 = 14.5f / 16;

	public BessemerConverterRenderer(BlockEntityRendererProvider.Context context) {}

	@Override
	protected void renderSafe(BessemerConverterBlockEntity be, float partialTicks, PoseStack ms,
		MultiBufferSource buffer, int light, int overlay) {
		BlockState state = be.getBlockState();
		Direction.Axis axis = be.axis();
		VertexConsumer solid = buffer.getBuffer(RenderType.cutoutMipped());

		Direction shaftSide = BessemerConverterBlock.shaftSide(state);
		float shaft = KineticBlockEntityRenderer.getAngleForBe(be, be.getBlockPos(), axis);
		KineticBlockEntityRenderer.kineticRotationTransform(
			CachedBuffers.partialFacing(ModPartialModels.CRUCIBLE_SHAFT_STUB, state, shaftSide), be, axis, shaft, light)
			.renderInto(ms, solid);

		Direction facing = be.facing();
		float tilt = Mth.lerp(partialTicks, be.prevTilt, be.tilt);
		// tipping forwards turns the vessel about the positive axis one way or the other, as the shaft does
		float angle = tilt * (facing == Direction.SOUTH || facing == Direction.WEST ? 1 : -1);
		Direction positive = Direction.get(AxisDirection.POSITIVE, axis);
		CachedBuffers.partialFacing(ModPartialModels.BESSEMER_VESSEL, state, facing).center()
			.rotateDegrees(angle, positive).uncenter().light(light).renderInto(ms, solid);

		FluidStack shown = be.shown();
		if (!shown.isEmpty()) {
			ms.pushPose();
			TransformStack.of(ms).center().rotateDegrees(angle, positive)
				.rotateYDegrees(AngleHelper.horizontalAngle(facing)).uncenter();
			ForgeCatnipServices.FLUID_RENDERER.renderFluidBox(shown, MOUTH_X0, MOUTH_Y0, MOUTH_Z0, MOUTH_X1, MOUTH_Y1,
				MOUTH_Z1, buffer, ms, LightTexture.FULL_BRIGHT, false, true);
			ms.popPose();
		}

		FluidStack pouring = be.getPouring();
		if (pouring.isEmpty())
			return;
		Vec3 lip = be.lipPosition(tilt);
		float bottom = be.getStreamBottom() - be.getBlockPos().getY();
		float r = 1.5f / 16;
		if (bottom < lip.y)
			ForgeCatnipServices.FLUID_RENDERER.renderFluidBox(pouring, (float) lip.x - r, bottom, (float) lip.z - r,
				(float) lip.x + r, (float) lip.y, (float) lip.z + r, buffer, ms, LightTexture.FULL_BRIGHT, true, true);
	}
}
