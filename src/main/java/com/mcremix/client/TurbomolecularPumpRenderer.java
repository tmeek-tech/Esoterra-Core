package com.mcremix.client;

import com.mcremix.accelerator.TurbomolecularPumpBlockEntity;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;

import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.state.BlockState;

/** A turbomolecular pump's half shaft at its back, turning, when Flywheel draws nothing, and in Ponder (0.135.0). */
public class TurbomolecularPumpRenderer extends KineticBlockEntityRenderer<TurbomolecularPumpBlockEntity> {
	public TurbomolecularPumpRenderer(BlockEntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	protected SuperByteBuffer getRotatedModel(TurbomolecularPumpBlockEntity be, BlockState state) {
		return CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, state,
			state.getValue(HorizontalKineticBlock.HORIZONTAL_FACING).getOpposite());
	}
}
