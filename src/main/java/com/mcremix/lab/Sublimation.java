package com.mcremix.lab;

import java.util.List;

import org.joml.Vector3f;

import com.mcremix.registry.ModTags;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

/**
 * Iodine sublimes (0.123.0, the element goal's third stage; cards 20 and 34, Claude's picks): a basin recipe whose
 * results include anything tagged {@code esoterra_core:sublimes}, iodine out of kelp liquor heated with sulfuric acid,
 * gives it off as a violet vapour, which only sets back into crystals on something cool. A coil condenser fitted to the
 * basin's side with water through it is that: the crystals go into the basin as any result does, and the condenser
 * warms {@link #VAPOUR_PER_ITEM} mB of vapour's worth of its water for each, as it does running vapour back down
 * ({@link BasinReflux}). With no condenser, or one with no water or no room for what it warms, the batch still runs, but
 * its iodine drifts off over the basin in violet wisps and is lost, as the first iodine was seen in 1811: a violet
 * vapour off seaweed ash and too much acid.
 */
public final class Sublimation {
	/** mB of vapour a crystal's worth is to the condenser that catches it. */
	public static final int VAPOUR_PER_ITEM = 100;
	/** Iodine's violet, as the vapour looks. */
	public static final DustParticleOptions VIOLET = new DustParticleOptions(new Vector3f(0.56f, 0.24f, 0.72f), 1.4f);

	private Sublimation() {}

	/**
	 * What a basin's recipe rolled, as it goes into the basin: as it was, if nothing in it sublimes or a coil condenser
	 * fitted to the basin catches it; otherwise without what sublimes, which drifts off. {@code test} is Create's dry run
	 * of a recipe, which changes nothing in the world.
	 */
	public static List<ItemStack> rolled(BasinBlockEntity basin, List<ItemStack> rolled, boolean test) {
		int count = 0;
		for (ItemStack stack : rolled)
			if (sublimes(stack))
				count += stack.getCount();
		if (count == 0 || !(basin.getLevel() instanceof ServerLevel level))
			return rolled;
		int vapour = count * VAPOUR_PER_ITEM;
		CoilCondenserBlockEntity condenser = BasinReflux.condenser(basin);
		if (condenser != null && condenser.condensable(vapour) >= vapour) {
			if (!test) {
				condenser.condense(vapour);
				BlockPos at = condenser.getBlockPos();
				level.sendParticles(VIOLET, at.getX() + .5, at.getY() + .45, at.getZ() + .5, 4, .12, .2, .12, 0);
			}
			return rolled;
		}
		if (!test) {
			BlockPos at = basin.getBlockPos();
			level.sendParticles(VIOLET, at.getX() + .5, at.getY() + 1.1, at.getZ() + .5, 10 + 4 * count, .3, .25, .3, 0);
			level.playSound(null, at, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.25f, 1.4f);
		}
		return rolled.stream().filter(stack -> !sublimes(stack)).toList();
	}

	/** Whether {@code stack} goes off as a vapour when a basin makes it: its {@code esoterra_core:sublimes} tag. */
	public static boolean sublimes(ItemStack stack) {
		return !stack.isEmpty() && stack.is(ModTags.Items.SUBLIMES);
	}
}
