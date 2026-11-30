package com.mcremix.client;

import org.joml.Matrix3f;

import com.mcremix.oil.FuelEngineBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.content.kinetics.base.SingleAxisRotatingVisual;

import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.api.visualization.VisualizationManager;
import dev.engine_room.flywheel.lib.model.Models;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/**
 * An engine's shaft and flywheel, turning: the diesel engine's heavy steel wheel, or the gasoline V6's brass one
 * (0.61.0; 0.55.0's twin had a finned fan). Each is modelled upright, with the wheel at the top, and turns on the
 * engine's right, looking out of its front, whichever way it faces, as its body is modelled for. Its other moving parts
 * follow the shaft ({@link EngineParts}), drawn here where Flywheel isn't drawing them ({@link FuelEngineVisual}), as
 * in Ponder.
 */
public class FuelEngineRenderer<T extends FuelEngineBlockEntity> extends KineticBlockEntityRenderer<T> {
	public FuelEngineRenderer(BlockEntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	protected RenderType getRenderType(T be, BlockState state) {
		return RenderType.cutoutMipped();
	}

	@Override
	protected void renderSafe(T be, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light,
		int overlay) {
		super.renderSafe(be, partialTicks, ms, buffer, light, overlay);
		if (VisualizationManager.supportsVisualization(be.getLevel()))
			return;
		BlockState state = be.getBlockState();
		VertexConsumer vb = buffer.getBuffer(getRenderType(be, state));
		EngineParts.place(be, getAngleForBe(be, be.getBlockPos(), getRotationAxisOf(be)), partialTicks,
			(model, pose) -> CachedBuffers.partial(model, state)
				.transform(pose, new Matrix3f(pose))
				.light(light)
				.renderInto(ms, vb));
	}

	@Override
	protected SuperByteBuffer getRotatedModel(T be, BlockState state) {
		return CachedBuffers.partialFacingVertical(flywheel(be), state, flywheelSide(state));
	}

	/** Its wheel and shaft, by the kind of engine. */
	static PartialModel flywheel(FuelEngineBlockEntity be) {
		return switch (be.kind()) {
			case DIESEL -> ModPartialModels.DIESEL_FLYWHEEL;
			case GASOLINE -> ModPartialModels.GASOLINE_FLYWHEEL;
		};
	}

	/** The side its wheel turns on: its right, looking out of its front. */
	static Direction flywheelSide(BlockState state) {
		return state.getValue(HorizontalKineticBlock.HORIZONTAL_FACING).getClockWise();
	}

	/**
	 * Flywheel's instance turns its model's top toward the positive end of the engine's axis; for a wheel on the
	 * negative side, its bottom goes there instead.
	 */
	public static <T extends FuelEngineBlockEntity> SingleAxisRotatingVisual<T> visual(VisualizationContext context,
		T be, float partialTick) {
		boolean positive = flywheelSide(be.getBlockState()).getAxisDirection() == Direction.AxisDirection.POSITIVE;
		return new FuelEngineVisual<>(context, be, partialTick, positive ? Direction.UP : Direction.DOWN,
			Models.partial(flywheel(be)));
	}
}
