package com.mcremix.rareearths;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import javax.annotation.Nullable;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mcremix.registry.ModRecipes;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeBuilder.ProcessingRecipeParams;
import com.simibubi.create.foundation.fluid.FluidIngredient;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.level.Level;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.items.wrapper.RecipeWrapper;

/**
 * What a bank of {@link SeparationCellBlock separation cells} parts a liquor into (0.129.0, the element goal's eighth
 * stage, card 71's pick). The rare earths are so alike that no one step parts them: each pass of a liquor through a cell
 * of solvent shifts each element only a little, by how readily it goes over into the solvent. So a bank parts them by
 * many cells in a row, the liquor flowing one way and the solvent the other, and each element leaves at the cell where
 * it has piled up: the one most at home in the solvent first, next to where the liquor comes in. Every pass takes
 * {@code amount} of the liquor in; each result comes out at its own {@link #outlet outlet}, counted in cells from the
 * liquor end, and {@code gaps} says how many cells lie between one outlet and the next (two elements a whole number
 * apart in mass part in a cell or two, neighbours like praseodymium and neodymium need four). What would come out past
 * the bank's far end goes on with the spent liquor and is lost, so a short bank parts only the first few.
 * <pre>
 * {
 *   "type": "esoterra_core:separating",
 *   "ingredients": [{ "fluidTag": "...", "amount": 250 }],
 *   "results": [{ "fluid": "esoterra_core:lanthanum_liquor", "amount": 100 }, ...],
 *   "gaps": [0, 1, 4, 0, 1]   // cells between an outlet and the one before (the first: from the liquor end)
 * }
 * </pre>
 */
public class SeparatingRecipe extends ProcessingRecipe<RecipeWrapper> {
	/** The most results one liquor parts into. */
	public static final int MAX_RESULTS = 12;

	private int[] gaps = new int[0];

	public SeparatingRecipe(ProcessingRecipeParams params) {
		super(ModRecipes.SEPARATING, params);
	}

	public static List<SeparatingRecipe> all(@Nullable Level level) {
		return level == null ? List.of() : level.getRecipeManager().getAllRecipesFor(ModRecipes.SEPARATING_TYPE.get());
	}

	/** The recipe a bank parts {@code liquor} by, if any: found by the liquor's fluid, whatever its amount. */
	public static Optional<SeparatingRecipe> of(@Nullable Level level, FluidStack liquor) {
		if (liquor.isEmpty())
			return Optional.empty();
		return all(level).stream().filter(r -> r.takes(liquor)).findFirst();
	}

	/** Whether {@code fluid} is this recipe's liquor, whatever its amount. */
	public boolean takes(FluidStack fluid) {
		if (fluid.isEmpty() || getFluidIngredients().isEmpty())
			return false;
		FluidStack probe = fluid.copy();
		probe.setAmount(Integer.MAX_VALUE / 2);
		return getFluidIngredients().get(0).test(probe);
	}

	/** The liquor taken in each pass, in millibuckets. */
	public int amount() {
		return getFluidIngredients().isEmpty() ? 0 : getFluidIngredients().get(0).getRequiredAmount();
	}

	public FluidIngredient liquor() {
		return getFluidIngredients().get(0);
	}

	/** How many results it parts out, in the order they leave the bank. */
	public int results() {
		return getFluidResults().size();
	}

	/** Result {@code i}, a fresh copy. */
	public FluidStack result(int i) {
		return getFluidResults().get(i).copy();
	}

	/**
	 * The cell result {@code i} comes out at, counted from 1 at the liquor end: each outlet lies its gap and one more
	 * past the one before.
	 */
	public int outlet(int i) {
		int cell = 0;
		for (int k = 0; k <= i && k < results(); k++)
			cell += gap(k) + 1;
		return cell;
	}

	/** Cells between outlet {@code i} and the one before it, or the liquor end for the first. */
	public int gap(int i) {
		return i < gaps.length ? Math.max(0, gaps[i]) : 0;
	}

	/** How many cells a bank needs to part out every result: up to the last outlet. */
	public int cells() {
		return results() == 0 ? 0 : outlet(results() - 1);
	}

	/** The results a bank of {@code length} cells loses to the spent liquor: those whose outlet lies past its end. */
	public List<FluidStack> lost(int length) {
		List<FluidStack> lost = new ArrayList<>();
		for (int i = 0; i < results(); i++)
			if (outlet(i) > length)
				lost.add(result(i));
		return lost;
	}

	/** Found by the liquor in a bank with {@link #of}, never as a crafting recipe is. */
	@Override
	public boolean matches(RecipeWrapper inv, Level level) {
		return false;
	}

	@Override
	protected int getMaxInputCount() {
		return 0;
	}

	@Override
	protected int getMaxOutputCount() {
		return 0;
	}

	@Override
	protected int getMaxFluidInputCount() {
		return 1;
	}

	@Override
	protected int getMaxFluidOutputCount() {
		return MAX_RESULTS;
	}

	@Override
	public void readAdditional(JsonObject json) {
		JsonArray array = GsonHelper.getAsJsonArray(json, "gaps", new JsonArray());
		gaps = new int[array.size()];
		int i = 0;
		for (JsonElement gap : array)
			gaps[i++] = gap.getAsInt();
	}

	@Override
	public void readAdditional(FriendlyByteBuf buffer) {
		gaps = buffer.readVarIntArray();
	}

	@Override
	public void writeAdditional(JsonObject json) {
		JsonArray array = new JsonArray();
		for (int gap : gaps)
			array.add(gap);
		json.add("gaps", array);
	}

	@Override
	public void writeAdditional(FriendlyByteBuf buffer) {
		buffer.writeVarIntArray(gaps);
	}
}
