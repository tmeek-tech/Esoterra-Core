package com.mcremix.element;

import java.util.List;

import com.mcremix.McRemix;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.material.Fluid;

/**
 * An element of the periodic table (0.118.0): its atomic number, symbol and IUPAC name as this mod spells it
 * (aluminium, sulfur, caesium), the colour tooltips draw it in, its state at room temperature, its family, its group
 * (0 for the two rows under the table, lanthanum to lutetium and actinium to lawrencium, as tools/elements.py lays the
 * table out for the quest book) and its electrons shell by shell, from the innermost, as a Bohr model draws them.
 * <p>
 * What is this element on its own, as items and fluids, is the item and fluid tag {@code esoterra_core:elements/<id>}
 * ({@link Elements}): an item joins an element by joining its tag, and its tooltip then draws the element's Bohr model.
 */
public record Element(int number, String symbol, String id, int colour, State state, Category category, int group,
	List<Integer> shells) {

	public enum State {
		SOLID, LIQUID, GAS
	}

	public enum Category {
		ALKALI_METAL, ALKALINE_EARTH_METAL, TRANSITION_METAL, POST_TRANSITION_METAL, METALLOID, NONMETAL, HALOGEN,
		NOBLE_GAS, LANTHANIDE, ACTINIDE
	}

	public Element {
		shells = List.copyOf(shells);
	}

	/** The table's row: how far the element's number has come, which for palladium is not how many shells it fills. */
	public int period() {
		int[] lasts = { 2, 10, 18, 36, 54, 86, 118 };
		for (int i = 0; i < lasts.length; i++)
			if (number <= lasts[i])
				return i + 1;
		throw new IllegalStateException("no period for " + number);
	}

	/** The electrons in the outermost shell, the ones that take part in bonds. */
	public int valence() {
		return shells.get(shells.size() - 1);
	}

	/** Hydrogen, nitrogen, oxygen, fluorine, chlorine, bromine and iodine, which on their own go about in pairs. */
	public boolean diatomic() {
		return switch (number) {
			case 1, 7, 8, 9, 17, 35, 53 -> true;
			default -> false;
		};
	}

	/**
	 * The bonds between a diatomic element's two atoms, each a pair of electrons shared: one for hydrogen and the
	 * halogens, two for oxygen and three for nitrogen, each filling its outer shell.
	 */
	public int bondOrder() {
		return number == 1 ? 1 : 8 - valence();
	}

	public String descriptionId() {
		return "element." + McRemix.ID + "." + id;
	}

	public Component displayName() {
		return Component.translatable(descriptionId());
	}

	/** The items that are this element on its own: ingots, nuggets, sheets, blocks, buckets of its melt. */
	public TagKey<Item> itemTag() {
		return TagKey.create(Registries.ITEM, McRemix.asResource("elements/" + id));
	}

	/** The fluids that are this element on its own: its melt, its gas, its liquid. */
	public TagKey<Fluid> fluidTag() {
		return TagKey.create(Registries.FLUID, McRemix.asResource("elements/" + id));
	}
}
