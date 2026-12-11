package com.mcremix.hardmetals;

import java.util.List;
import java.util.Optional;

import javax.annotation.Nullable;

import com.google.gson.JsonObject;
import com.mcremix.registry.ModRecipes;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeBuilder.ProcessingRecipeParams;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.items.wrapper.RecipeWrapper;

/**
 * What a {@link SinteringClampBlock Sintering Clamp} makes of a bar of pressed metal powder (0.127.0, the element goal's
 * sixth stage, card 56's pick): a current run through the bar itself heats it white-hot from within, as tungsten and
 * molybdenum have been sintered since William Coolidge's ductile tungsten of 1910, since no furnace melts them. The bar
 * takes {@link #energy()} joules, and only while the clamp draws at least {@link #minPower()} watts: below that its heat
 * leaks away as fast as it comes, and the bar only glows.
 * <pre>
 * {
 *   "type": "esoterra_core:sintering",
 *   "ingredients": [{ "item": "esoterra_core:pressed_tungsten_bar" }],
 *   "results": [{ "item": "esoterra_core:tungsten_bar" }],
 *   "energy": 120000,       // joules the bar takes
 *   "min_power": 2000       // watts it needs at least
 * }
 * </pre>
 */
public class SinteringRecipe extends ProcessingRecipe<RecipeWrapper> {
	private int energy = 60000;
	private int minPower = 1000;

	public SinteringRecipe(ProcessingRecipeParams params) {
		super(ModRecipes.SINTERING, params);
	}

	public static List<SinteringRecipe> all(@Nullable Level level) {
		return level == null ? List.of() : level.getRecipeManager().getAllRecipesFor(ModRecipes.SINTERING_TYPE.get());
	}

	/** The recipe a bar of {@code stack} sinters by, if any. */
	public static Optional<SinteringRecipe> of(@Nullable Level level, ItemStack stack) {
		if (stack.isEmpty())
			return Optional.empty();
		return all(level).stream().filter(r -> !r.getIngredients().isEmpty() && r.getIngredients().get(0).test(stack))
			.findFirst();
	}

	/** Joules the bar takes to sinter through. */
	public int energy() {
		return energy;
	}

	/** Watts the clamp has to draw for the bar to sinter at all. */
	public int minPower() {
		return minPower;
	}

	/** The sintered bar, a fresh copy. */
	public ItemStack result() {
		return getRollableResults().isEmpty() ? ItemStack.EMPTY : getRollableResults().get(0).getStack().copy();
	}

	/** Found by what is clamped with {@link #of}, never as a crafting recipe is. */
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
	public void readAdditional(JsonObject json) {
		energy = GsonHelper.getAsInt(json, "energy", energy);
		minPower = GsonHelper.getAsInt(json, "min_power", minPower);
	}

	@Override
	public void readAdditional(FriendlyByteBuf buffer) {
		energy = buffer.readVarInt();
		minPower = buffer.readVarInt();
	}

	@Override
	public void writeAdditional(JsonObject json) {
		json.addProperty("energy", energy);
		json.addProperty("min_power", minPower);
	}

	@Override
	public void writeAdditional(FriendlyByteBuf buffer) {
		buffer.writeVarInt(energy);
		buffer.writeVarInt(minPower);
	}
}
