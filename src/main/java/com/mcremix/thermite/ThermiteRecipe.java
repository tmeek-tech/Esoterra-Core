package com.mcremix.thermite;

import java.util.List;
import java.util.Optional;

import javax.annotation.Nullable;

import com.mcremix.registry.ModRecipes;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeBuilder.ProcessingRecipeParams;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.items.wrapper.RecipeWrapper;

/**
 * What a charge of thermite burns down to in a {@link ThermiteCrucibleBlock Thermite Crucible} (0.124.0): a metal's
 * oxide stirred with aluminium powder, which, once a burning magnesium ribbon lights it, burns for
 * {@link #getProcessingDuration()} ticks hotter than anything else in the game, the aluminium taking the oxide's oxygen
 * and leaving the metal as a button at the bottom under a crust of alumina, as Hans Goldschmidt first made chromium and
 * manganese free of carbon in 1893. One ingredient, the charge; each charge leaves what the results list.
 * <pre>
 * {
 *   "type": "esoterra_core:thermite",
 *   "ingredients": [{ "item": "esoterra_core:vanadium_thermite" }],
 *   "results": [{ "item": "esoterra_core:vanadium_button" }, { "item": "esoterra_core:alumina" }],
 *   "processingTime": 100      // ticks it burns
 * }
 * </pre>
 */
public class ThermiteRecipe extends ProcessingRecipe<RecipeWrapper> {
	public ThermiteRecipe(ProcessingRecipeParams params) {
		super(ModRecipes.THERMITE, params);
	}

	public static List<ThermiteRecipe> all(@Nullable Level level) {
		return level == null ? List.of() : level.getRecipeManager().getAllRecipesFor(ModRecipes.THERMITE_TYPE.get());
	}

	/** The recipe a charge of {@code stack} burns by, if it is a thermite. */
	public static Optional<ThermiteRecipe> of(@Nullable Level level, ItemStack stack) {
		if (stack.isEmpty())
			return Optional.empty();
		return all(level).stream().filter(r -> !r.getIngredients().isEmpty() && r.getIngredients().get(0).test(stack))
			.findFirst();
	}

	/** What one charge leaves, each a fresh copy: its results, rolled where they have a chance. */
	public List<ItemStack> leaves() {
		return rollResults();
	}

	/** What one charge leaves at most, for JEI and the goggles. */
	public List<ItemStack> leavesAtMost() {
		return getRollableResults().stream().map(ProcessingOutput::getStack).map(ItemStack::copy).toList();
	}

	/** Found by what lies in a crucible with {@link #of}, never as a crafting recipe is. */
	@Override
	public boolean matches(RecipeWrapper inv, Level level) {
		return false;
	}

	@Override
	protected int getMaxInputCount() {
		return 1;
	}

	@Override
	protected int getMaxOutputCount() {
		return 2;
	}

	@Override
	protected boolean canSpecifyDuration() {
		return true;
	}
}
