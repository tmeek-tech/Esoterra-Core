package com.mcremix.pegmatites;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Lithium as an ingot or a nugget (0.128.0). Dropped in water it fizzes, a piece of the stack gone into lithium
 * hydroxide every {@link #FIZZ_TICKS} ticks ({@link LithiumFizz}); it floats, as the lightest metal there is does, so
 * it can be fished out. Kept dry it keeps.
 */
public class LithiumItem extends Item {
	/** Ticks a piece lasts in water: a second. */
	public static final int FIZZ_TICKS = 20;

	public LithiumItem(Properties properties) {
		super(properties);
	}

	@Override
	public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
		if (entity.level() instanceof ServerLevel level && entity.isInWater()) {
			// it floats: lithium is half as dense as water
			entity.setDeltaMovement(entity.getDeltaMovement().multiply(1, .5, 1).add(0, .02, 0));
			if (entity.tickCount % FIZZ_TICKS == 0) {
				LithiumFizz.fizz(level, entity.position(), 1);
				ItemStack left = stack.copy();
				left.shrink(1);
				if (left.isEmpty())
					entity.discard();
				else
					entity.setItem(left);
			}
		}
		return false;
	}
}
