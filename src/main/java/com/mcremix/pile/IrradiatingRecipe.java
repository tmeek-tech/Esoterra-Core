package com.mcremix.pile;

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
 * What a graphite pile's neutrons make of a target pushed through one of its channels (0.132.0, card 111's pick): each
 * neutron a target takes turns one of its atoms into the next element up, so in time a can of bismuth holds polonium,
 * one of plutonium americium and curium, and one of curium, in the thickest flux of all, the elements past it. A target
 * is done once it has taken {@link #fluence()} MJ worth of neutrons, counted as the power a fresh slug would make where
 * it lies, and it takes none where that power is under {@link #minFlux()} kW: curium's next steps go only in the hot
 * middle of a big pile running hard.
 * <pre>
 * {
 *   "type": "esoterra_core:irradiating",
 *   "ingredients": [{ "item": "esoterra_core:bismuth_target" }],
 *   "results": [{ "item": "esoterra_core:irradiated_bismuth_target" }],
 *   "fluence": 40,      // MJ
 *   "min_flux": 0       // kW
 * }
 * </pre>
 */
public class IrradiatingRecipe extends ProcessingRecipe<RecipeWrapper> {
	private double fluence = 40;
	private double minFlux;

	public IrradiatingRecipe(ProcessingRecipeParams params) {
		super(ModRecipes.IRRADIATING, params);
	}

	public static List<IrradiatingRecipe> all(@Nullable Level level) {
		return level == null ? List.of() : level.getRecipeManager().getAllRecipesFor(ModRecipes.IRRADIATING_TYPE.get());
	}

	/** The recipe a target of {@code stack} is irradiated by, if it is one. */
	public static Optional<IrradiatingRecipe> of(@Nullable Level level, ItemStack stack) {
		if (stack.isEmpty())
			return Optional.empty();
		return all(level).stream().filter(r -> !r.getIngredients().isEmpty() && r.getIngredients().get(0).test(stack))
			.findFirst();
	}

	/** Whether {@code stack} is what some target becomes. */
	public static boolean made(@Nullable Level level, ItemStack stack) {
		return !stack.isEmpty() && all(level).stream().anyMatch(r -> ItemStack.isSameItem(r.result(), stack));
	}

	/** What a target becomes, a fresh copy. */
	public ItemStack result() {
		return getRollableResults().isEmpty() ? ItemStack.EMPTY : getRollableResults().get(0).getStack().copy();
	}

	/** MJ of neutrons it takes, as a fresh slug's power where it lies. */
	public double fluence() {
		return fluence;
	}

	/** kJ of the same. */
	public double kilojoules() {
		return fluence * 1000;
	}

	/** The least a fresh slug's power where it lies, kW, for it to take any. */
	public double minFlux() {
		return minFlux;
	}

	/** Found by what lies in a channel with {@link #of}, never as a crafting recipe is. */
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
		fluence = GsonHelper.getAsDouble(json, "fluence", 40);
		minFlux = GsonHelper.getAsDouble(json, "min_flux", 0);
	}

	@Override
	public void readAdditional(FriendlyByteBuf buffer) {
		fluence = buffer.readDouble();
		minFlux = buffer.readDouble();
	}

	@Override
	public void writeAdditional(JsonObject json) {
		json.addProperty("fluence", fluence);
		json.addProperty("min_flux", minFlux);
	}

	@Override
	public void writeAdditional(FriendlyByteBuf buffer) {
		buffer.writeDouble(fluence);
		buffer.writeDouble(minFlux);
	}
}
