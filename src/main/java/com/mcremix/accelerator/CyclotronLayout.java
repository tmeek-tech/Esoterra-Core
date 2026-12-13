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
 * being one closed box"; card 147's pick, an eight-sided stack five across and three tall). Drawn facing north, the way
 * its beam leaves: an iron yoke, a plate below and a plate above, cut at the corners, held apart by four return posts
 * on the cut corners; round each plate's pole a ring of coils; and between the rings, where the poles face each other,
 * the dee chamber, its ports running out between the coils to the yoke's edge: the beam's out of the front, an RF
 * cavity's into each side, and two vacuum pumps' at the back. The ion injector stands on its top, over the middle.
 * <p>
 * The rest of the cyclotron stands round it, each a multiblock of its own: two {@link RfCavityLayout RF cavities} against
 * its sides, the {@link IonInjectorLayout ion injector} on top, two {@link TurbomolecularPumpBlock turbomolecular pumps}
 * on its back ports (none on the moon) and, at the end of a beamline from its front, the {@link TargetStationLayout
 * target station}. Its heart, in the middle of the upper plate's back, is the magnet's Power Grid device, with its two
 * terminals on its back, and the cyclotron's controller ({@link CyclotronBlockEntity}). Pixel sizes are across the
 * whole magnet as drawn facing north; tools/gen_accelerator.py draws it to the same numbers.
 */
public final class CyclotronLayout {
	public static final Footprint MAGNET = new Footprint(5, 3)
		// the yoke's plates, cut at the corners, and the upper plate's raised middle over the poles
		.solid(0, 0, 16, 80, 10, 64).solid(16, 0, 0, 64, 10, 80).solid(8, 0, 8, 72, 10, 72)
		.solid(0, 38, 16, 80, 46, 64).solid(16, 38, 0, 64, 46, 80).solid(8, 38, 8, 72, 46, 72)
		.solid(16, 46, 24, 64, 48, 56).solid(24, 46, 16, 56, 48, 64)
		// the coils, poles and the dee chamber between them
		.solid(6, 10, 20, 74, 38, 60).solid(20, 10, 6, 60, 38, 74).solid(12, 10, 12, 68, 38, 68)
		// the return posts on the cut corners
		.solid(4, 10, 4, 14, 38, 14).solid(66, 10, 4, 76, 38, 14).solid(4, 10, 66, 14, 38, 76)
		.solid(66, 10, 66, 76, 38, 76)
		// the dee chamber's ports, a tube out to a flange at the edge: the beam's out of the front, the RF cavities'
		// at the sides, the pumps' at the back
		.solid(34, 18, 0, 46, 30, 2).solid(36, 20, 2, 44, 28, 12)
		.solid(0, 18, 34, 2, 30, 46).solid(2, 20, 36, 12, 28, 44)
		.solid(78, 18, 34, 80, 30, 46).solid(68, 20, 36, 78, 28, 44)
		.solid(18, 18, 78, 30, 30, 80).solid(20, 20, 68, 28, 28, 78)
		.solid(50, 18, 78, 62, 30, 80).solid(52, 20, 68, 60, 28, 78);
	public static final int PARTS = MAGNET.parts();
	/** The heart, the middle of the upper plate's back, with the magnet's terminals on its back. */
	public static final int HEART = MAGNET.part(2, 2, 4);
	/** The dee chamber, in the middle of everything. */
	public static final int DEE = MAGNET.part(2, 1, 2);

	/** Where the beam leaves, from the lowest north-west corner as drawn facing north: the block before the port. */
	public static final BlockPos EXTRACTION = new BlockPos(2, 1, -1);
	/** Where each RF cavity's stem comes in: the block beside each side port, west then east. */
	public static final BlockPos[] STEMS = { new BlockPos(-1, 1, 2), new BlockPos(5, 1, 2) };
	/** Where the two turbomolecular pumps go, on the back ports. */
	public static final BlockPos[] PUMPS = { new BlockPos(1, 1, 5), new BlockPos(3, 1, 5) };
	/** Where the ion injector's foot stands, on the middle of the top. */
	public static final BlockPos INJECTOR = new BlockPos(2, 3, 2);

	/** The dee chamber's viewports, either side of the beam port in its front rim: their middles, and half sizes. */
	public static final float[] VIEWPORT_X = { 25, 55 };
	public static final float VIEWPORT_Y = 24, VIEWPORT_Z = 11, VIEWPORT_HALF = 2;
	/** The coils' rings, eight-sided, seen from above: their straight sides from 20 to 60, out at 6 and 74. */
	public static final float RING_NEAR = 6, RING_FAR = 74, RING_SIDE_FROM = 20, RING_SIDE_TO = 60;
	public static final float LOW_RING_FROM = 10, LOW_RING_TO = 20, HIGH_RING_FROM = 28, HIGH_RING_TO = 38;

	/**
	 * What it is built from: Create's industrial iron for the yoke, poles and posts (38 blocks), sixteen magnet coils and
	 * the dee chamber in the middle. Copper coils bend the light beams; superconducting coils any beam, kept cold by
	 * liquid helium. It fits any way round; whichever way it was built, it faces its builder, and its beam leaves out
	 * of its front.
	 */
	public static final Blueprint COPPER = blueprint("cyclotron", false);
	public static final Blueprint SUPERCONDUCTING = blueprint("superconducting_cyclotron", true);

	private CyclotronLayout() {}

	private static Blueprint blueprint(String name, boolean superconducting) {
		Supplier<Block> coil = superconducting ? () -> ModAccelerator.SUPERCONDUCTING_MAGNET_COIL.get()
			: () -> ModAccelerator.COPPER_MAGNET_COIL.get();
		return Blueprint.builder(name)
			.layer("IIIII/ICCCI/ICICI/ICCCI/IIIII")
			.layer("I...I/...../..D../...../I...I")
			.layer("IIIII/ICCCI/ICICI/ICCCI/IIIII")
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

	/** The parts that glow while the beam runs: those with the dee chamber's viewports, front left and front right. */
	public static boolean glows(int part) {
		return part == MAGNET.part(1, 1, 0) || part == MAGNET.part(3, 1, 0);
	}
}
