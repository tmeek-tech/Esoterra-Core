package com.mcremix.accelerator;

import com.mcremix.assembly.Blueprint;
import com.mcremix.registry.ModAccelerator;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The ion injector (0.135.0, card 146's pick: a tower on the magnet's top, injecting down its middle): the ion source,
 * where the beam's atoms are stripped into ions, on a copper magnet coil wound as a solenoid that focuses them down
 * into the middle of the dees. Two blocks tall, one across; standing on a magnet it faces the way the magnet does.
 */
public final class IonInjectorLayout {
	public static final Footprint INJECTOR = new Footprint(1, 2)
		.solid(0.5, 0, 0.5, 15.5, 13.5, 15.5).solid(5, 13.5, 5, 11, 17, 11).solid(2.5, 17, 2.5, 13.5, 27, 13.5)
		.solid(4, 27, 4, 12, 31, 12).solid(5.5, 31, 5.5, 10.5, 32, 10.5);
	public static final int PARTS = INJECTOR.parts();
	/** The heart: the ion source, on top. */
	public static final int HEART = 1;
	/**
	 * The source's window, on its front as drawn facing north: its middle, and half its size, in pixels up from the
	 * injector's foot, as its solids are.
	 */
	public static final float WINDOW_X = 8, WINDOW_Y = 22, WINDOW_Z = 2.5f, WINDOW_HALF = 2;

	public static final Blueprint BLUEPRINT = Blueprint.builder("ion_injector")
		.layer("C")
		.layer("S")
		.where('C', () -> ModAccelerator.COPPER_MAGNET_COIL.get())
		.where('S', () -> ModAccelerator.ION_SOURCE.get())
		.geometry(INJECTOR::offset)
		.formed(new Blueprint.Formed() {
			@Override
			public BlockState state(int part, Direction facing) {
				return partState(part, facing);
			}

			@Override
			public int part(BlockState state) {
				if (state.is(ModAccelerator.ION_INJECTOR.get()))
					return HEART;
				return state.is(ModAccelerator.ION_INJECTOR_PART.get()) ? state.getValue(IonInjectorPartBlock.PART)
					: -1;
			}

			@Override
			public Direction facing(BlockState state) {
				return state.getValue(FormedPartBlock.FACING);
			}
		})
		.prefers(IonInjectorLayout::magnetFacing)
		.heart(HEART)
		.icon(() -> ModAccelerator.ION_INJECTOR_ITEM.get())
		.build();

	private IonInjectorLayout() {}

	/** Standing on a magnet, the way the magnet faces. */
	private static Direction magnetFacing(BlockGetter level, BlockPos origin) {
		BlockState below = level.getBlockState(origin.below());
		return CyclotronLayout.isMagnet(below) ? CyclotronLayout.facing(below) : null;
	}

	public static BlockState partState(int part, Direction facing) {
		if (part == HEART)
			return ModAccelerator.ION_INJECTOR.getDefaultState().setValue(FormedPartBlock.FACING, facing);
		return ModAccelerator.ION_INJECTOR_PART.getDefaultState().setValue(IonInjectorPartBlock.PART, part)
			.setValue(FormedPartBlock.FACING, facing);
	}
}
