package com.mcremix.accelerator;

import javax.annotation.Nullable;

import com.mcremix.element.Element;
import com.mcremix.element.PeriodicTable;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * A cyclotron's target (0.134.0, card 136's pick): a titanium wheel with an element deposited round its rim, which
 * turns in the target chamber so the beam never burns through one spot. A minute of beam wears it a point, and after
 * about six hours it is bare titanium again, to be coated anew. The bare wheel is one too, with no element.
 */
public class TargetWheelItem extends Item {
	@Nullable
	private final String element;

	public TargetWheelItem(Properties properties, @Nullable String element) {
		super(properties);
		this.element = element;
	}

	/** The element round its rim, or null for a bare wheel. */
	@Nullable
	public Element element() {
		return element == null ? null : PeriodicTable.byId(element);
	}

	/** The element a wheel stack is coated with, or null. */
	@Nullable
	public static Element element(ItemStack stack) {
		return stack.getItem() instanceof TargetWheelItem wheel ? wheel.element() : null;
	}

	@Override
	public boolean isEnchantable(ItemStack stack) {
		return false;
	}

	@Override
	public boolean isBookEnchantable(ItemStack stack, ItemStack book) {
		return false;
	}

	@Override
	public boolean isValidRepairItem(ItemStack stack, ItemStack repair) {
		return false;
	}

	/** Nor are two worn wheels put together in a crafting grid: a worn wheel is coated anew once it is bare. */
	@Override
	public boolean isRepairable(ItemStack stack) {
		return false;
	}
}
