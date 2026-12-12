package com.mcremix.magnets;

import org.patryk3211.powergrid.electricity.electromagnet.recipe.MagnetizingRecipe;

import com.simibubi.create.content.processing.recipe.ProcessingOutput;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;

/**
 * What it takes to magnetize a rare-earth magnet (0.130.0, card 81's pick). Steel takes its magnetism from a modest
 * field; sintered neodymium-iron-boron and samarium-cobalt hold theirs so hard (the coercivity that makes them worth
 * having) that only a field several times stronger turns them, made in factories by a pulse from a bank of
 * capacitors. Power Grid's Electromagnet makes a field of a tenth of its current in amps and works on anything from
 * 2.5 amps; it takes these in hand only from {@link #CURRENT} amps, twice that. Its coil is 15 ohms and is rated for
 * 1.5 kW, and while it works its resistance halves, so from a steady 75 to about 115 volts it magnetizes them without
 * burning out.
 */
public final class StrongField {
	/** The current, in amps, the Electromagnet needs through it to magnetize a rare-earth magnet. */
	public static final int CURRENT = 5;
	/** That current's field, as the Electromagnet counts it (a tenth of its current). */
	public static final float FIELD = CURRENT * 0.1f;

	private StrongField() {}

	/** Whether {@code stack} is a field magnet with all its magnetization, which an Electromagnet has nothing to do to. */
	public static boolean full(ItemStack stack) {
		return stack.getItem() instanceof BlockItem item && item.getBlock() instanceof FieldMagnetBlock
			&& FieldMagnetBlock.magnetization(stack) >= 0.995f;
	}

	/** Whether {@code recipe} makes a rare-earth magnet, and so needs the strong field. */
	public static boolean needs(MagnetizingRecipe recipe) {
		for (ProcessingOutput output : recipe.getRollableResults())
			if (output.getStack().getItem() instanceof BlockItem item && item.getBlock() instanceof FieldMagnetBlock)
				return true;
		return false;
	}
}
