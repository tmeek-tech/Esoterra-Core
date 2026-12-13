package com.mcremix.accelerator;

import com.mcremix.assembly.Blueprint;
import com.mcremix.registry.ModAccelerator;
import com.mcremix.registry.ModBlocks;
import com.mcremix.registry.ModMetals;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The target station (0.135.0, card 150's pick: the wheel, a separator magnet and the trap port), at the end of the
 * beamline: a low shielded bay three blocks square on a steel plinth. Drawn facing north, the way the beam goes: the
 * beam comes in at the back middle into the target chamber, where it strikes the turning target wheel; what it makes
 * flies on forward between the separator magnet's two coils, which bend the beam's own nuclei aside, into the trap
 * port in the front, where empty Atom Traps wait; filled ones go out of the front. Lead stands at the four corners.
 * Its parts are numbered {@code x + 3z + 9y}.
 */
public final class TargetStationLayout {
	public static final Footprint STATION = new Footprint(3, 2)
		// the plinth, and lead bricks stacked round the corners on it
		.solid(0, 0, 0, 48, 16, 48)
		.solid(1, 16, 1, 15, 30, 15).solid(33, 16, 1, 47, 30, 15).solid(1, 16, 33, 15, 30, 47).solid(33, 16, 33, 47, 30, 47)
		// the separator's yokes, coils, the bridge over its gap and the tube through it
		.solid(2, 16, 18, 14, 30, 30).solid(34, 16, 18, 46, 30, 30).solid(14, 17, 19, 34, 29, 29)
		.solid(14, 27, 18, 34, 30, 30)
		// the target chamber and the wheel's motor at the back, the trap port at the front
		.solid(17, 16, 32, 31, 31, 48).solid(31, 25, 37, 35, 30, 43).solid(17, 16, 2, 31, 26, 16);
	public static final int PARTS = STATION.parts();
	/** The heart: the target chamber, the back middle of the top layer, where the beam comes in. */
	public static final int HEART = STATION.part(1, 1, 2);
	/** Where filled traps go out, from the lowest north-west corner: the block before the trap port. */
	public static final BlockPos PORT = new BlockPos(1, 1, -1);
	/**
	 * The target wheel, lying flat under the target chamber's window: its middle, and its radius, in pixels across the
	 * station as drawn facing north.
	 */
	public static final float WHEEL_X = 24, WHEEL_Y = 29.6f, WHEEL_Z = 40, WHEEL_RADIUS = 4.5f;
	/** The trap port's window, on its front: its middle and half size. */
	public static final float PORT_X = 23.5f, PORT_Y = 21.5f, PORT_Z = 2, PORT_HALF = 2.5f;

	/**
	 * What it is built from: nine steel casings for the plinth, four lead blocks, two copper magnet coils for the
	 * separator and the target chamber. It forms facing away from the target chamber, the way the beam goes.
	 */
	public static final Blueprint BLUEPRINT = Blueprint.builder("target_station")
		.layer("SSS/SSS/SSS")
		.layer("L.L/C.C/LTL")
		.where('S', () -> ModBlocks.STEEL_CASING.get())
		.where('L', () -> ModMetals.LEAD_BLOCK.get())
		.where('C', () -> ModAccelerator.COPPER_MAGNET_COIL.get())
		.where('T', () -> ModAccelerator.TARGET_CHAMBER.get())
		.geometry(STATION::offset)
		.formed(new Blueprint.Formed() {
			@Override
			public BlockState state(int part, Direction facing) {
				return partState(part, facing);
			}

			@Override
			public int part(BlockState state) {
				if (state.is(ModAccelerator.TARGET_STATION.get()))
					return HEART;
				return state.is(ModAccelerator.TARGET_STATION_PART.get())
					? state.getValue(TargetStationPartBlock.PART) : -1;
			}

			@Override
			public Direction facing(BlockState state) {
				return state.getValue(FormedPartBlock.FACING);
			}
		})
		.heart(HEART)
		.icon(() -> ModAccelerator.TARGET_STATION_ITEM.get())
		.build();

	private TargetStationLayout() {}

	public static BlockState partState(int part, Direction facing) {
		if (part == HEART)
			return ModAccelerator.TARGET_STATION.getDefaultState().setValue(FormedPartBlock.FACING, facing);
		return ModAccelerator.TARGET_STATION_PART.getDefaultState().setValue(TargetStationPartBlock.PART, part)
			.setValue(FormedPartBlock.FACING, facing);
	}

	/** Sets a whole station down formed, as a structure or a test would, its target chamber at {@code heart}; returns
	 * the heart. */
	public static BlockPos buildAt(net.minecraft.world.level.Level level, BlockPos heart, Direction facing) {
		return BLUEPRINT.build(level, STATION.origin(heart, HEART, facing), facing);
	}
}
