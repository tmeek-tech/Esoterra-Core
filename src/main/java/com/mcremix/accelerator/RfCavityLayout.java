package com.mcremix.accelerator;

import com.mcremix.assembly.Blueprint;
import com.mcremix.registry.ModAccelerator;
import com.simibubi.create.AllBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/**
 * An RF cavity (0.135.0, card 143's pick): the copper resonator that drives one of a cyclotron's dees, an eight-sided
 * tank three blocks across and three tall standing against the magnet's side, its stem running into the magnet's side
 * port, with the RF amplifier that drives it in a cabinet at the foot of its back. Two stand against a magnet, one each
 * side. Drawn facing north, toward the magnet; its parts are numbered {@code x + 3z + 9y}.
 */
public final class RfCavityLayout {
	public static final Footprint CAVITY = new Footprint(3, 3)
		// the tank, eight-sided, lying along the stem's line with its axis at the stem's height, and its two saddles
		.solid(5, 14, 4, 43, 34, 36).solid(14, 5, 4, 34, 43, 36).solid(8, 8, 4, 40, 40, 36)
		.solid(9, 0, 9, 39, 8, 13).solid(9, 0, 27, 39, 8, 31)
		// the stem and its flange, against the magnet's side port's; the tuning drive on top
		.solid(20, 20, 2, 28, 28, 4).solid(18, 18, 0, 30, 30, 2).solid(18, 42, 12, 30, 46, 24).solid(20, 46, 14, 28, 48, 22)
		// the amplifier's cabinet at the back
		.solid(10, 0, 36, 38, 30, 48);
	public static final int PARTS = CAVITY.parts();
	/** The heart: the RF amplifier, at the foot of the back, with the terminals on its back. */
	public static final int HEART = CAVITY.part(1, 0, 2);
	/** The stem's block, the front middle, against the magnet's side port. */
	public static final int STEM = CAVITY.part(1, 1, 0);

	/**
	 * What it is built from: thirteen of Create's copper casings round an open middle, the corners left open, and the RF
	 * amplifier in the back of the foot. It forms facing away from the amplifier, toward the magnet.
	 */
	public static final Blueprint BLUEPRINT = Blueprint.builder("rf_cavity")
		.layer(".C./CCC/.A.")
		.layer(".C./C.C/.C.")
		.layer(".C./CCC/.C.")
		.where('C', () -> AllBlocks.COPPER_CASING.get())
		.where('A', () -> ModAccelerator.RF_AMPLIFIER.get())
		.geometry(CAVITY::offset)
		.formed(new Blueprint.Formed() {
			@Override
			public BlockState state(int part, Direction facing) {
				return partState(part, facing);
			}

			@Override
			public int part(BlockState state) {
				if (state.is(ModAccelerator.RF_CAVITY.get()))
					return HEART;
				return state.is(ModAccelerator.RF_CAVITY_PART.get()) ? state.getValue(RfCavityPartBlock.PART) : -1;
			}

			@Override
			public Direction facing(BlockState state) {
				return state.getValue(FormedPartBlock.FACING);
			}
		})
		.heart(HEART)
		.icon(() -> ModAccelerator.RF_CAVITY_ITEM.get())
		.build();

	private RfCavityLayout() {}

	public static BlockState partState(int part, Direction facing) {
		if (part == HEART)
			return ModAccelerator.RF_CAVITY.getDefaultState().setValue(RfCavityBlock.HORIZONTAL_FACING, facing);
		return ModAccelerator.RF_CAVITY_PART.getDefaultState().setValue(RfCavityPartBlock.PART, part)
			.setValue(FormedPartBlock.FACING, facing);
	}

	/** Sets a whole cavity down formed, as a structure or a test would, its stem's block at {@code stem}; returns its
	 * heart. */
	public static BlockPos buildAt(net.minecraft.world.level.Level level, BlockPos stem, Direction facing) {
		return BLUEPRINT.build(level, CAVITY.origin(stem, STEM, facing), facing);
	}
}
