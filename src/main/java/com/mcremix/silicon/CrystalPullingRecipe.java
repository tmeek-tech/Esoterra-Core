package com.mcremix.silicon;

import java.util.List;
import java.util.Optional;

import javax.annotation.Nullable;

import com.google.gson.JsonObject;
import com.mcremix.heat.HeatLevel;
import com.mcremix.machines.KindSlots;
import com.mcremix.registry.ModRecipes;
import com.mcremix.registry.ModRefineryUses;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeBuilder.ProcessingRecipeParams;
import com.simibubi.create.foundation.fluid.FluidIngredient;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.wrapper.RecipeWrapper;

/**
 * What a Crystal Puller grows (0.116.0, Taran's ask: "a more realistic recipe chain for silicon wafers", and the card's
 * pick, the Czochralski process): its items, polysilicon, a dopant and a quartz crucible, are melted together at
 * {@link #heat()} and drawn up out of the melt as one crystal, the boule, its gas flowing over the melt as it grows.
 * Drawing it takes {@link #getProcessingDuration()} ticks at {@link #maxSpeed()} RPM and longer slower; faster than that
 * the crystal loses its structure and is melted back to start again ({@link CrystalPullerBlockEntity}).
 * <pre>
 * {
 *   "type": "esoterra_core:crystal_pulling",
 *   "ingredients": [{ "item": "esoterra_core:polysilicon" }, { "item": "esoterra_core:polysilicon" },
 *                   { "item": "esoterra_core:boron_oxide" }, { "item": "esoterra_core:quartz_crucible" },
 *                   { "fluid": "esoterra_core:argon", "amount": 250 }],
 *   "results": [{ "item": "esoterra_core:p_type_boule" }],   // then, if it has one, what goes back in for the
 *                                                          // next charge at its chance: a carbon crucible (kept())
 *   "processingTime": 1200,   // ticks to draw it at max_speed
 *   "heat": "blazing",        // the least heat under the puller that keeps the charge molten
 *   "max_speed": 16           // RPM; faster melts the crystal back
 * }
 * </pre>
 */
public class CrystalPullingRecipe extends ProcessingRecipe<RecipeWrapper> {
	public static final int DEFAULT_MAX_SPEED = 16;

	private HeatLevel heat = HeatLevel.BLAZING;
	private int maxSpeed = DEFAULT_MAX_SPEED;
	/** {@link #inCarbon()}, once worked out. */
	private Boolean inCarbon;

	public CrystalPullingRecipe(ProcessingRecipeParams params) {
		super(ModRecipes.CRYSTAL_PULLING, params);
	}

	public static List<CrystalPullingRecipe> all(@Nullable Level level) {
		if (level == null)
			return List.of();
		return level.getRecipeManager().getAllRecipesFor(ModRecipes.CRYSTAL_PULLING_TYPE.get());
	}

	@Nullable
	public static CrystalPullingRecipe byId(@Nullable Level level, @Nullable ResourceLocation id) {
		if (level == null || id == null)
			return null;
		return level.getRecipeManager().byKey(id).filter(r -> r instanceof CrystalPullingRecipe)
			.map(r -> (CrystalPullingRecipe) r).orElse(null);
	}

	/** The first recipe {@code slots} hold a whole charge for, if any: every item it takes, each counted once. */
	public static Optional<CrystalPullingRecipe> charged(@Nullable Level level, IItemHandler slots) {
		return all(level).stream().filter(r -> KindSlots.takeFrom(r.getIngredients(), slots, true)).findFirst();
	}

	/**
	 * Of the recipes {@code slots} hold part of a charge for, the one they are fewest items short of, for the goggles
	 * to say what is missing; null if they hold nothing any recipe takes.
	 */
	@Nullable
	public static CrystalPullingRecipe nearest(@Nullable Level level, IItemHandler slots) {
		CrystalPullingRecipe nearest = null;
		int fewest = Integer.MAX_VALUE;
		for (CrystalPullingRecipe recipe : all(level)) {
			if (!KindSlots.sharesAny(recipe.getIngredients(), slots))
				continue;
			int lacking = KindSlots.unmet(recipe.getIngredients(), slots).size();
			if (lacking < fewest) {
				nearest = recipe;
				fewest = lacking;
			}
		}
		return nearest;
	}

	/** Whether any recipe takes {@code stack} into its charge. */
	public static boolean takes(@Nullable Level level, ItemStack stack) {
		return !stack.isEmpty() && all(level).stream().anyMatch(r -> KindSlots.anyTakes(r.getIngredients(), stack));
	}

	/** Whether any recipe draws its crystal under {@code fluid}. */
	public static boolean takesGas(@Nullable Level level, FluidStack fluid) {
		return !fluid.isEmpty() && all(level).stream().anyMatch(r -> r.gas() != null && r.gas().test(fluid));
	}

	/** The gas that flows over the melt while the crystal is drawn, or null if it needs none. */
	@Nullable
	public FluidIngredient gas() {
		return getFluidIngredients().isEmpty() ? null : getFluidIngredients().get(0);
	}

	/** How many mB of its gas a whole pull takes, spread over the pull. */
	public int gasAmount() {
		FluidIngredient gas = gas();
		return gas == null ? 0 : gas.getRequiredAmount();
	}

	/** The boule it grows. */
	public ItemStack boule() {
		return getRollableResults().get(0).getStack().copy();
	}

	/**
	 * What a pull gives back besides its boule, each at its chance (0.125.0): a carbon crucible, which molten germanium
	 * neither wets nor eats, goes back in for the next charge four pulls in five, where quartz cracks as it cools.
	 */
	public List<ProcessingOutput> kept() {
		List<ProcessingOutput> results = getRollableResults();
		return results.size() > 1 ? results.subList(1, results.size()) : List.of();
	}

	/**
	 * Whether its charge melts in a carbon crucible, as germanium's does, not a quartz one: the puller draws it so.
	 * Worked out once, as the renderer asks every frame.
	 */
	public boolean inCarbon() {
		if (inCarbon == null) {
			ItemStack carbon = ModRefineryUses.CARBON_CRUCIBLE.asStack();
			inCarbon = getIngredients().stream().anyMatch(ingredient -> ingredient.test(carbon));
		}
		return inCarbon;
	}

	/** The least heat under the puller that keeps its charge molten. */
	public HeatLevel heat() {
		return heat;
	}

	/** The fastest its shaft may turn, in RPM: faster, the crystal loses its structure and is melted back. */
	public int maxSpeed() {
		return maxSpeed;
	}

	/** How much of the pull a tick at {@code rpm} draws: all of it in {@link #getProcessingDuration()} at its top speed. */
	public float progressAt(float rpm) {
		return Math.min(rpm, maxSpeed) / maxSpeed / Math.max(1, getProcessingDuration());
	}

	/** Found by its charge with {@link #charged}, never as a crafting recipe is. */
	@Override
	public boolean matches(RecipeWrapper inv, Level level) {
		return false;
	}

	@Override
	protected int getMaxInputCount() {
		return 8;
	}

	/** Its boule, and what comes back for the next charge ({@link #kept()}). */
	@Override
	protected int getMaxOutputCount() {
		return 2;
	}

	@Override
	protected int getMaxFluidInputCount() {
		return 1;
	}

	@Override
	protected boolean canSpecifyDuration() {
		return true;
	}

	@Override
	public void readAdditional(JsonObject json) {
		heat = HeatLevel.byName(GsonHelper.getAsString(json, "heat", "blazing"));
		// a top speed of nothing could never be pulled at
		maxSpeed = Math.max(1, GsonHelper.getAsInt(json, "max_speed", DEFAULT_MAX_SPEED));
	}

	@Override
	public void readAdditional(FriendlyByteBuf buffer) {
		heat = HeatLevel.byId(buffer.readVarInt());
		maxSpeed = buffer.readVarInt();
	}

	@Override
	public void writeAdditional(JsonObject json) {
		json.addProperty("heat", heat.getSerializedName());
		json.addProperty("max_speed", maxSpeed);
	}

	@Override
	public void writeAdditional(FriendlyByteBuf buffer) {
		buffer.writeVarInt(heat.ordinal());
		buffer.writeVarInt(maxSpeed);
	}
}
