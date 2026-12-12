package com.mcremix.accelerator;

import java.util.List;

import javax.annotation.Nullable;

import com.mcremix.element.Element;
import com.mcremix.element.PeriodicTable;
import com.mcremix.registry.ModAccelerator;

import net.minecraft.world.item.ItemStack;

/**
 * The elements only a cyclotron makes (0.134.0): astatine, francium, and mendelevium to oganesson, each a few atoms at
 * a time, kept one to an Atom Trap. Their order is their atomic numbers'.
 */
public final class AtomTraps {
	/** Their ids, lightest first. */
	public static final List<String> ELEMENTS = List.of("astatine", "francium", "mendelevium", "nobelium", "lawrencium",
		"rutherfordium", "dubnium", "seaborgium", "bohrium", "hassium", "meitnerium", "darmstadtium", "roentgenium",
		"copernicium", "nihonium", "flerovium", "moscovium", "livermorium", "tennessine", "oganesson");

	private AtomTraps() {}

	/** The element a trap holds, or null for an empty one or anything else. */
	@Nullable
	public static Element element(ItemStack stack) {
		return stack.getItem() instanceof AtomTrapItem trap ? trap.element() : null;
	}

	/** A trap holding an atom of {@code element}, or nothing if no trap holds that element. */
	public static ItemStack trap(@Nullable Element element) {
		if (element == null || !ModAccelerator.TRAPS.containsKey(element.id()))
			return ItemStack.EMPTY;
		return new ItemStack(ModAccelerator.TRAPS.get(element.id()).get());
	}

	/** The element by id, as the trap items are named. */
	public static Element of(String id) {
		return PeriodicTable.byId(id);
	}
}
