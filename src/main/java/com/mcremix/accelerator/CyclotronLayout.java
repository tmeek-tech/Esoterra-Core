package com.mcremix.accelerator;

import java.util.function.Supplier;

import com.mcremix.assembly.Blueprint;
import com.mcremix.registry.ModAccelerator;
import com.simibubi.create.AllBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The cyclotron's magnet (0.135.0, Taran: "make the cyclotron composed of several multiblock components instead of
 * being one closed box"; since 0.140.0 bigger and open, Taran's pick of "a bigger, open magnet", seven across and four
 * tall). Drawn facing north, the way its beam leaves: an iron yoke, a plate below and a plate above, cut at the corners,
 * held apart by four return posts on the cut corners, the upper plate stepped up in a tier and a cap over the pole;
 * round each plate's pole a ring of coils, set in from the plates' edge so they show whole; and between the rings, in
 * a gap opened wide so it shows, the dee chamber, its ports running out to the yoke's edge: the beam's out of the
 * front, an RF cavity's into each side, and two vacuum pumps' at the back, with a viewport either side of the beam's.
 * Four red lamps stand on the tier's cut corners, and they and the viewports light up while the beam runs. The ion
 * injector stands on its top, over the middle.
 * <p>
 * The rest of the cyclotron stands round it, each a multiblock of its own: two {@link RfCavityLayout RF cavities} against
 * its sides, the {@link IonInjectorLayout ion injector} on top, two {@link TurbomolecularPumpBlock turbomolecular pumps}
 * on its back ports (none on the moon) and, at the end of a beamline from its front, the {@link TargetStationLayout
 * target station}. Its heart, in the middle of the upper plate's back, is the magnet's Power Grid device, with its two
 * terminals on its back, and the cyclotron's controller ({@link CyclotronBlockEntity}). Pixel sizes are across the
 * whole magnet as drawn facing north; tools/shape_cyclotron.py draws it to the same numbers.
 */
public final class CyclotronLayout {
	public static final Footprint MAGNET = new Footprint(7, 4)
		// the yoke's plates, cut at the corners, and over the upper one its tier and the pole's cap
		.solid(0, 0, 24, 112, 8, 88).solid(24, 0, 0, 88, 8, 112).solid(12, 0, 12, 100, 8, 100)
		.solid(0, 40, 24, 112, 48, 88).solid(24, 40, 0, 88, 48, 112).solid(12, 40, 12, 100, 48, 100)
		.solid(14, 48, 36, 98, 56, 76).solid(36, 48, 14, 76, 56, 98).solid(25, 48, 25, 87, 56, 87)
		.solid(30, 56, 42, 82, 64, 70).solid(42, 56, 30, 70, 64, 82).solid(36, 56, 36, 76, 64, 76)
		// the coils' rings, below and above the dee chamber, and the chamber between them
		.solid(6, 8, 34, 106, 17, 78).solid(34, 8, 6, 78, 17, 106).solid(20, 8, 20, 92, 17, 92)
		.solid(6, 31, 34, 106, 40, 78).solid(34, 31, 6, 78, 40, 106).solid(20, 31, 20, 92, 40, 92)
		.solid(12, 17, 36, 100, 31, 76).solid(36, 17, 12, 76, 31, 100).solid(24, 17, 24, 88, 31, 88)
		// the return posts on the cut corners
		.solid(8, 8, 8, 20, 40, 20).solid(92, 8, 8, 104, 40, 20).solid(8, 8, 92, 20, 40, 104)
		.solid(92, 8, 92, 104, 40, 104)
		// the dee chamber's ports, a tube out to a flange at the edge: the beam's out of the front, the RF cavities'
		// at the sides, the pumps' at the back
		.solid(50, 18, 0, 62, 30, 2).solid(52, 20, 2, 60, 28, 12)
		.solid(0, 18, 50, 2, 30, 62).solid(2, 20, 52, 12, 28, 60)
		.solid(110, 18, 50, 112, 30, 62).solid(100, 20, 52, 110, 28, 60)
		.solid(34, 18, 110, 46, 30, 112).solid(36, 20, 100, 44, 28, 110)
		.solid(66, 18, 110, 78, 30, 112).solid(68, 20, 100, 76, 28, 110);
	public static final int PARTS = MAGNET.parts();
	/** The heart, the middle of the upper plate's back, with the magnet's terminals on its back. */
	public static final int HEART = MAGNET.part(3, 2, 6);
	/** The dee chamber, in the middle of everything. */
	public static final int DEE = MAGNET.part(3, 1, 3);
	/** The block the beam's port is in, in the middle of the front, which a beamline starts from. */
	public static final int PORT = MAGNET.part(3, 1, 0);

	/** Where the beam leaves, from the lowest north-west corner as drawn facing north: the block before the port. */
	public static final BlockPos EXTRACTION = new BlockPos(3, 1, -1);
	/** Where each RF cavity's stem comes in: the block beside each side port, west then east. */
	public static final BlockPos[] STEMS = { new BlockPos(-1, 1, 3), new BlockPos(7, 1, 3) };
	/** Where the two turbomolecular pumps go, on the back ports. */
	public static final BlockPos[] PUMPS = { new BlockPos(2, 1, 7), new BlockPos(4, 1, 7) };
	/** Where the ion injector's foot stands, on the middle of the top. */
	public static final BlockPos INJECTOR = new BlockPos(3, 4, 3);

	/** The dee chamber's viewports, either side of the beam port on its front: their glass's middles, and half sizes. */
	public static final float[] VIEWPORT_X = { 42, 70 };
	public static final float VIEWPORT_Y = 24, VIEWPORT_Z = 11, VIEWPORT_HALF = 3;
	/**
	 * The coils' rings, eight-sided, seen from above: their straight sides from 34 to 78, out at 6 and 106, clear of the
	 * ports between 48 and 64.
	 */
	public static final float RING_NEAR = 6, RING_FAR = 106, RING_SIDE_FROM = 34, RING_SIDE_TO = 78;
	public static final float PORTS_FROM = 48, PORTS_TO = 64;
	public static final float LOW_RING_FROM = 8, LOW_RING_TO = 17, HIGH_RING_FROM = 31, HIGH_RING_TO = 40;

	/** The beam-on lamps on the tier's cut corners: the blocks they stand in, as drawn facing north. */
	private static final int[] LAMPS = { MAGNET.part(1, 3, 1), MAGNET.part(5, 3, 1), MAGNET.part(1, 3, 5),
		MAGNET.part(5, 3, 5) };
	/** The blocks with the dee chamber's viewports, front left and front right. */
	private static final int[] VIEWPORTS = { MAGNET.part(2, 1, 0), MAGNET.part(4, 1, 0) };

	/**
	 * What it is built from: plate steel (Create's industrial iron, in any form) for the yoke, poles and posts (95
	 * blocks), sixteen magnet coils and the dee chamber in the middle, with the gap round it, and round the top's three
	 * by three, left open. Copper coils bend the light beams; superconducting coils any beam, kept cold by liquid
	 * helium. It fits any way round; whichever way it was built, it faces its builder, and its beam leaves out
	 * of its front.
	 */
	public static final Blueprint COPPER = blueprint("cyclotron", false);
	public static final Blueprint SUPERCONDUCTING = blueprint("superconducting_cyclotron", true);

	private CyclotronLayout() {}

	private static Blueprint blueprint(String name, boolean superconducting) {
		Supplier<Block> coil = superconducting ? () -> ModAccelerator.SUPERCONDUCTING_MAGNET_COIL.get()
			: () -> ModAccelerator.COPPER_MAGNET_COIL.get();
		return Blueprint.builder(name)
			.layer("IIIIIII/IIIIIII/IICCCII/IICICII/IICCCII/IIIIIII/IIIIIII")
			.layer("I.....I/......./......./...D.../......./......./I.....I")
			.layer("IIIIIII/IIIIIII/IICCCII/IICICII/IICCCII/IIIIIII/IIIIIII")
			.layer("......./......./..III../..III../..III../......./.......")
			.where('I', () -> AllBlocks.INDUSTRIAL_IRON_BLOCK.get())
			.where('C', coil)
			.where('D', () -> ModAccelerator.DEE_CHAMBER.get())
			.geometry(MAGNET::offset)
			.formed(new Blueprint.Formed() {
				@Override
				public BlockState state(int part, Direction facing) {
					return partState(part, facing, superconducting);
				}

				@Override
				public int part(BlockState state) {
					return superconducting(state) == superconducting ? CyclotronLayout.part(state) : -1;
				}

				@Override
				public Direction facing(BlockState state) {
					return CyclotronLayout.facing(state);
				}
			})
			.heart(HEART)
			.icon(superconducting ? () -> ModAccelerator.SUPERCONDUCTING_CYCLOTRON_ITEM.get()
				: () -> ModAccelerator.CYCLOTRON_ITEM.get())
			.build();
	}

	/** The blueprint a formed block of either kind belongs to. */
	public static Blueprint blueprint(BlockState state) {
		return superconducting(state) ? SUPERCONDUCTING : COPPER;
	}

	/** Whether {@code state} is a block of a magnet, its heart or a part. */
	public static boolean isMagnet(BlockState state) {
		return state.is(ModAccelerator.CYCLOTRON.get()) || state.is(ModAccelerator.CYCLOTRON_PART.get());
	}

	/** Which part of its magnet a block is, or -1 if it is none. */
	public static int part(BlockState state) {
		if (state.is(ModAccelerator.CYCLOTRON.get()))
			return HEART;
		if (state.is(ModAccelerator.CYCLOTRON_PART.get()))
			return state.getValue(CyclotronPartBlock.PART);
		return -1;
	}

	public static Direction facing(BlockState state) {
		return state.hasProperty(FormedPartBlock.FACING) ? state.getValue(FormedPartBlock.FACING) : Direction.NORTH;
	}

	/** Whether a magnet block is one wound with superconducting coils. */
	public static boolean superconducting(BlockState state) {
		return state.hasProperty(CyclotronBlock.SUPERCONDUCTING) && state.getValue(CyclotronBlock.SUPERCONDUCTING);
	}

	/** The state of each of a magnet's blocks, faced {@code facing}, in part order. */
	public static BlockState partState(int part, Direction facing, boolean superconducting) {
		if (part == HEART)
			return ModAccelerator.CYCLOTRON.getDefaultState().setValue(CyclotronBlock.HORIZONTAL_FACING, facing)
				.setValue(CyclotronBlock.SUPERCONDUCTING, superconducting);
		return ModAccelerator.CYCLOTRON_PART.getDefaultState().setValue(CyclotronPartBlock.PART, part)
			.setValue(FormedPartBlock.FACING, facing).setValue(CyclotronBlock.SUPERCONDUCTING, superconducting);
	}

	/** Sets a whole magnet down formed, with no questions asked, as a structure or a test would; returns its heart. */
	public static BlockPos build(net.minecraft.world.level.Level level, BlockPos origin, Direction facing,
		boolean superconducting) {
		return (superconducting ? SUPERCONDUCTING : COPPER).build(level, origin, facing);
	}

	/** The parts that glow while the beam runs: those with the dee chamber's viewports and the four lamps. */
	public static boolean glows(int part) {
		for (int lit : VIEWPORTS)
			if (part == lit)
				return true;
		for (int lit : LAMPS)
			if (part == lit)
				return true;
		return false;
	}
}
