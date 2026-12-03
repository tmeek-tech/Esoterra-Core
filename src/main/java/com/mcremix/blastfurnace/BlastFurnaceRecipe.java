package com.mcremix.blastfurnace;

import java.util.Optional;

import javax.annotation.Nullable;

import com.mcremix.fluids.MoltenMetal;
import com.mcremix.registry.ModRecipes;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeBuilder.ProcessingRecipeParams;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.items.wrapper.RecipeWrapper;

/**
 * An ore a blast furnace smelts (0.53.0): charged at its top, it runs down into the hearth as molten pig iron. Each
 * ingot's worth it gives counts as an ore for the blast, flux and slag it takes, so a block of raw iron is nine.
 * <pre>
 * {
 *   "type": "esoterra_core:blast_furnace",
 *   "ingredients": [{ "item": "esoterra_core:hematite" }],
 *   "results": [{ "fluid": "esoterra_core:molten_pig_iron", "amount": 90 }]
 * }
 * </pre>
 */
public class BlastFurnaceRecipe extends ProcessingRecipe<RecipeWrapper> {
	public BlastFurnaceRecipe(ProcessingRecipeParams params) {
		super(ModRecipes.BLAST_FURNACE, params);
	}

	/** The recipe that smelts {@code stack}, if any does. */
	public static Optional<BlastFurnaceRecipe> find(@Nullable Level level, ItemStack stack) {
		if (level == null || stack.isEmpty())
			return Optional.empty();
		return level.getRecipeManager().getAllRecipesFor(ModRecipes.BLAST_FURNACE_TYPE.get()).stream()
			.filter(r -> r.input().test(stack)).findFirst();
	}

	public Ingredient input() {
		return getIngredients().get(0);
	}

	/** What one gives the hearth. */
	public FluidStack result() {
		return getFluidResults().get(0).copy();
	}

	/** How many ores it counts as: an ingot's worth of iron each, one at the least. */
	public int ores() {
		return ores(result().getAmount());
	}

	public static int ores(int iron) {
		return Math.max(1, (iron + MoltenMetal.INGOT - 1) / MoltenMetal.INGOT);
	}

	@Override
	public boolean matches(RecipeWrapper inv, Level level) {
		return input().test(inv.getItem(0));
	}

	@Override
	protected int getMaxInputCount() {
		return 1;
	}

	@Override
	protected int getMaxOutputCount() {
		return 0;
	}

	@Override
	protected int getMaxFluidOutputCount() {
		return 1;
	}
}
