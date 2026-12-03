package com.mcremix.kiln;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

import javax.annotation.Nullable;

import com.google.gson.JsonObject;
import com.mcremix.heat.HeatLevel;
import com.mcremix.registry.ModRecipes;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeBuilder.ProcessingRecipeParams;
import com.simibubi.create.foundation.fluid.FluidIngredient;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.items.wrapper.RecipeWrapper;

/**
 * What the Steel Furnace works from a fluid: a batch of it, held at least as hot as {@link #heat()}, gives the fluids
 * listed, in {@link #getProcessingDuration()} ticks at that heat and half as long for each level hotter. Some run over
 * a catalyst lying in the chamber, the recipe's one item ingredient, which wears away by {@link #catalystLasts()} mB
 * of the fluid run over it rather than by the batch. Some take a second fluid with the first, as naphtha is cracked
 * with steam ({@link #coFeed()}), which waits in a tank of its own. A third fluid, if a recipe gives one, is given off
 * into the byproduct tank, as firing gives off coal's tar, and burns off at the chimney when there is no room for it:
 * cracking naphtha gives off a little butadiene so (0.71.0, {@link #givenOff()}).
 */
public class SteelFurnaceRecipe extends ProcessingRecipe<RecipeWrapper> {
	public static final int DEFAULT_CATALYST_LASTS = 16000;

	private HeatLevel heat = HeatLevel.HOT;
	private int catalystLasts = DEFAULT_CATALYST_LASTS;

	public SteelFurnaceRecipe(ProcessingRecipeParams params) {
		super(ModRecipes.STEEL_FURNACE, params);
	}

	/** The recipe that takes {@code fluid}, if any does. */
	public static Optional<SteelFurnaceRecipe> find(@Nullable Level level, FluidStack fluid) {
		if (level == null || fluid.isEmpty())
			return Optional.empty();
		return level.getRecipeManager().getAllRecipesFor(ModRecipes.STEEL_FURNACE_TYPE.get()).stream()
			.filter(r -> r.feed().test(fluid)).findFirst();
	}

	/** Every recipe that takes {@code fluid} first. */
	public static List<SteelFurnaceRecipe> findAll(@Nullable Level level, FluidStack fluid) {
		if (level == null || fluid.isEmpty())
			return List.of();
		return level.getRecipeManager().getAllRecipesFor(ModRecipes.STEEL_FURNACE_TYPE.get()).stream()
			.filter(r -> r.feed().test(fluid)).toList();
	}

	/**
	 * Of the recipes that take one fluid first, the one a furnace works: one whose catalyst lies in its chamber, else
	 * one that runs over nothing, else the first, which waits for its catalyst. Naphtha over alumina is reformed into
	 * gasoline (0.55.0); with no alumina there, it is cracked with steam.
	 */
	@Nullable
	public static SteelFurnaceRecipe pick(List<SteelFurnaceRecipe> recipes, Predicate<Ingredient> lies) {
		for (SteelFurnaceRecipe r : recipes)
			if (r.catalyst() != null && lies.test(r.catalyst()))
				return r;
		for (SteelFurnaceRecipe r : recipes)
			if (r.catalyst() == null)
				return r;
		return recipes.isEmpty() ? null : recipes.get(0);
	}

	/**
	 * What any of {@code recipes} runs over, by name, as "Alumina or Zinc Catalyst": what a Steel Furnace or hot tube
	 * says it needs when none of it lies there, since ethanol takes either (0.71.0).
	 */
	public static Component catalystNames(List<SteelFurnaceRecipe> recipes) {
		MutableComponent names = null;
		Set<Item> named = new HashSet<>();
		for (SteelFurnaceRecipe r : recipes) {
			if (r.catalyst() == null || r.catalyst().getItems().length == 0)
				continue;
			ItemStack first = r.catalyst().getItems()[0];
			if (named.add(first.getItem()))
				names = names == null ? first.getHoverName().copy()
					: Component.translatable("esoterra_core.goggles.either", names, first.getHoverName());
		}
		return names == null ? Component.empty() : names;
	}

	public FluidIngredient feed() {
		return getFluidIngredients().get(0);
	}

	/** The second fluid it takes with the first, or null if it takes only one. */
	@Nullable
	public FluidIngredient coFeed() {
		return getFluidIngredients().size() > 1 ? getFluidIngredients().get(1) : null;
	}

	/** Whether any recipe takes {@code fluid} as its second fluid. */
	public static boolean anyCoFeed(@Nullable Level level, FluidStack fluid) {
		if (level == null || fluid.isEmpty())
			return false;
		return level.getRecipeManager().getAllRecipesFor(ModRecipes.STEEL_FURNACE_TYPE.get()).stream()
			.anyMatch(r -> r.coFeed() != null && r.coFeed().test(fluid));
	}

	/** What the fluid runs over, or null if it needs nothing. */
	@Nullable
	public Ingredient catalyst() {
		return getIngredients().isEmpty() ? null : getIngredients().get(0);
	}

	public HeatLevel heat() {
		return heat;
	}

	/** The fluids a batch gives into the product tanks: the first two it gives. */
	public List<FluidStack> products() {
		List<FluidStack> results = getFluidResults();
		return results.size() > 2 ? results.subList(0, 2) : results;
	}

	/**
	 * The fluid a batch gives off into the byproduct tank, its third, or empty if it gives two or fewer: cracking
	 * naphtha gives off butadiene (0.71.0). It never holds a batch up, burning off when there is no room for it.
	 */
	public FluidStack givenOff() {
		List<FluidStack> results = getFluidResults();
		return results.size() > 2 ? results.get(2).copy() : FluidStack.EMPTY;
	}

	/** What a batch lays down in the tray, its one item result, or empty if it gives only fluids. */
	public ItemStack deposit() {
		return getRollableResults().isEmpty() ? ItemStack.EMPTY : getRollableResults().get(0).getStack().copy();
	}

	/** How much of the fluid one catalyst item works before it wears away, in mB. */
	public int catalystLasts() {
		return catalystLasts;
	}

	/** Ticks a batch takes at {@code at}: each level above the recipe's own halves the time, as in the Furnace. */
	public int timeAt(HeatLevel at, double speed) {
		int extra = Math.max(0, at.ordinal() - heat.ordinal());
		return Math.max(10, (int) (getProcessingDuration() / (double) (1 << extra) / speed));
	}

	/** Found by its fluid with {@link #find}, never as a crafting recipe is. */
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
		return 1;
	}

	@Override
	protected int getMaxFluidInputCount() {
		return 2;
	}

	/** Its time is how long a batch takes, at the least speed or heat it needs. */
	@Override
	protected boolean canSpecifyDuration() {
		return true;
	}

	/** Two into the product tanks and a third given off ({@link #givenOff()}). */
	@Override
	protected int getMaxFluidOutputCount() {
		return 3;
	}

	@Override
	public void readAdditional(JsonObject json) {
		heat = HeatLevel.byName(GsonHelper.getAsString(json, "heat", "hot"));
		catalystLasts = GsonHelper.getAsInt(json, "catalyst_lasts", DEFAULT_CATALYST_LASTS);
	}

	@Override
	public void readAdditional(FriendlyByteBuf buffer) {
		heat = HeatLevel.byId(buffer.readVarInt());
		catalystLasts = buffer.readVarInt();
	}

	@Override
	public void writeAdditional(JsonObject json) {
		json.addProperty("heat", heat.getSerializedName());
		json.addProperty("catalyst_lasts", catalystLasts);
	}

	@Override
	public void writeAdditional(FriendlyByteBuf buffer) {
		buffer.writeVarInt(heat.ordinal());
		buffer.writeVarInt(catalystLasts);
	}
}
