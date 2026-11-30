package com.mcremix.oil;

import com.mcremix.registry.ModOil;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The gasoline engine (0.55.0, Taran: "Can you add gasoline engines"), a V6 as Create would build one since 0.60.0 (it
 * was a boxer twin): two banks of three cylinders leaning out of its front and back with a brass piston pumping in
 * each, a belt to its cams at its left, a brass flywheel on its shaft at its right and its filler on top. A redstone
 * signal from any side switches it on and off. Fuel goes into its top or bottom, or by bucket. See
 * {@link GasolineEngineBlockEntity}.
 */
public class GasolineEngineBlock extends FuelEngineBlock<GasolineEngineBlockEntity> {
	public GasolineEngineBlock(Properties properties) {
		super(properties, box(1, 0, 1, 15, 16, 15));
	}

	@Override
	public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from,
		boolean moving) {
		super.neighborChanged(state, level, pos, block, from, moving);
		if (!level.isClientSide)
			withBlockEntityDo(level, pos, be -> be.setPowered(level.hasNeighborSignal(pos)));
	}

	@Override
	public Class<GasolineEngineBlockEntity> getBlockEntityClass() {
		return GasolineEngineBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends GasolineEngineBlockEntity> getBlockEntityType() {
		return ModOil.GASOLINE_ENGINE_BE.get();
	}
}
