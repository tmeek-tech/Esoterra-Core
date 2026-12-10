package com.mcremix.electrolysis;

import com.mcremix.registry.ModRecipes;
import com.simibubi.create.content.processing.basin.BasinRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeBuilder;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeBuilder.ProcessingRecipeParams;

import net.minecraft.core.NonNullList;
import net.minecraftforge.fluids.FluidStack;

/**
 * What a liquid leaves behind boiled away in a basin over heat with nothing working it, as salt water leaves salt. The
 * water goes off as steam. Since 0.122.0 a liquid can leave a liquid too, as salt water leaves bittern beside its salt;
 * with no room for it in the basin, that runs off and the boiling goes on ({@link #dry}).
 * <pre>
 * {
 *   "type": "esoterra_core:boiling",
 *   "heatRequirement": "heated",
 *   "ingredients": [{ "fluid": "esoterra_core:salt_water", "amount": 500 }],
 *   "results": [{ "item": "esoterra_core:salt" }, { "fluid": "esoterra_core:bittern", "amount": 25 }],
 *   "processingTime": 200      // ticks a batch takes to boil down
 * }
 * </pre>
 */
public class BoilingRecipe extends BasinRecipe {
	/** This recipe with its liquids run off, made when first asked for. */
	private BoilingRecipe dry;

	public BoilingRecipe(ProcessingRecipeParams params) {
		super(ModRecipes.BOILING, params);
	}

	/**
	 * This recipe as a basin with no room for what it leaves as liquid boils it (card 26's pick, 0.122.0): the same, but
	 * the liquid runs off, so a basin full of bittern still boils its salt. It has this recipe's id, so a batch under
	 * way carries on when the basin fills.
	 */
	public BoilingRecipe dry() {
		if (dry == null) {
			if (getFluidResults().isEmpty())
				dry = this;
			else {
				NonNullList<ProcessingOutput> items = NonNullList.create();
				items.addAll(getRollableResults());
				dry = new ProcessingRecipeBuilder<>(BoilingRecipe::new, getId())
					.withItemIngredients(getIngredients())
					.withFluidIngredients(getFluidIngredients())
					.withItemOutputs(items)
					.withFluidOutputs(NonNullList.<FluidStack>create())
					.requiresHeat(getRequiredHeat())
					.duration(getProcessingDuration())
					.build();
				dry.dry = dry;
			}
		}
		return dry;
	}
}
