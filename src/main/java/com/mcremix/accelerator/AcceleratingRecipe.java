package com.mcremix.accelerator;

import java.util.List;
import java.util.Optional;

import javax.annotation.Nullable;

import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.mcremix.element.Element;
import com.mcremix.element.PeriodicTable;
import com.mcremix.registry.ModRecipes;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeBuilder.ProcessingRecipeParams;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.items.wrapper.RecipeWrapper;

/**
 * What a cyclotron's beam makes of a target (0.134.0, the element goal's last stage, on the design's table of pairs):
 * nuclei of the beam's element, sped up until they hit the target wheel's hard enough to fuse, now and then make one
 * atom of the element their numbers add up to, caught in an empty Atom Trap. It takes {@link #minutes()} of beam an
 * atom, longer as the odds were longer (card 133's pick), and the beams of calcium and heavier are too stiff for
 * copper coils to bend round the chamber: those need superconducting ones (card 130's pick).
 * <pre>
 * {
 *   "type": "esoterra_core:accelerating",
 *   "ingredients": [
 *     { "tag": "esoterra_core:elements/calcium" },          // what the ion source burns
 *     { "item": "esoterra_core:plutonium_target_wheel" },   // the target, worn a little a minute
 *     { "item": "esoterra_core:atom_trap" }                 // where the atom goes
 *   ],
 *   "results": [{ "item": "esoterra_core:flerovium_atom_trap" }],
 *   "beam": "calcium",
 *   "minutes": 24,
 *   "superconducting": true
 * }
 * </pre>
 */
public class AcceleratingRecipe extends ProcessingRecipe<RecipeWrapper> {
	private String beam = "helium";
	private double minutes = 1;
	private boolean superconducting;

	public AcceleratingRecipe(ProcessingRecipeParams params) {
		super(ModRecipes.ACCELERATING, params);
	}

	public static List<AcceleratingRecipe> all(@Nullable Level level) {
		return level == null ? List.of() : level.getRecipeManager().getAllRecipesFor(ModRecipes.ACCELERATING_TYPE.get());
	}

	/** The pair a beam of {@code beam} makes with {@code wheel}, if they make one. */
	public static Optional<AcceleratingRecipe> of(@Nullable Level level, @Nullable Element beam, ItemStack wheel) {
		if (beam == null || wheel.isEmpty())
			return Optional.empty();
		return all(level).stream().filter(r -> beam.equals(r.beam()) && r.takes(wheel)).findFirst();
	}

	/** Whether {@code wheel} is the target of any pair. */
	public static boolean isTarget(@Nullable Level level, ItemStack wheel) {
		return !wheel.isEmpty() && all(level).stream().anyMatch(r -> r.takes(wheel));
	}

	/** Whether some pair's beam is {@code element}. */
	public static boolean isBeam(@Nullable Level level, @Nullable Element element) {
		return element != null && all(level).stream().anyMatch(r -> element.equals(r.beam()));
	}

	/** Whether this pair's target is {@code wheel}. */
	public boolean takes(ItemStack wheel) {
		return getIngredients().size() > 1 && getIngredients().get(1).test(wheel);
	}

	/** The element its beam is made of. */
	public Element beam() {
		return PeriodicTable.byId(beam);
	}

	/** The trap holding the atom it makes, a fresh copy. */
	public ItemStack result() {
		return getRollableResults().isEmpty() ? ItemStack.EMPTY : getRollableResults().get(0).getStack().copy();
	}

	/** Minutes of beam it takes to make an atom. */
	public double minutes() {
		return minutes;
	}

	/** Ticks of beam it takes to make an atom. */
	public int ticks() {
		return (int) Math.round(minutes * 1200);
	}

	/** Whether its beam is too stiff for copper coils: calcium and heavier. */
	public boolean superconducting() {
		return superconducting;
	}

	/** Found by what is in a cyclotron with {@link #of}, never as a crafting recipe is. */
	@Override
	public boolean matches(RecipeWrapper inv, Level level) {
		return false;
	}

	@Override
	protected int getMaxInputCount() {
		return 3;
	}

	@Override
	protected int getMaxOutputCount() {
		return 1;
	}

	@Override
	public void readAdditional(JsonObject json) {
		beam = GsonHelper.getAsString(json, "beam", "helium");
		if (PeriodicTable.byId(beam) == null)
			throw new JsonSyntaxException("No element " + beam + " to make a beam of");
		minutes = GsonHelper.getAsDouble(json, "minutes", 1);
		superconducting = GsonHelper.getAsBoolean(json, "superconducting", false);
	}

	@Override
	public void readAdditional(FriendlyByteBuf buffer) {
		beam = buffer.readUtf();
		minutes = buffer.readDouble();
		superconducting = buffer.readBoolean();
	}

	@Override
	public void writeAdditional(JsonObject json) {
		json.addProperty("beam", beam);
		json.addProperty("minutes", minutes);
		json.addProperty("superconducting", superconducting);
	}

	@Override
	public void writeAdditional(FriendlyByteBuf buffer) {
		buffer.writeUtf(beam);
		buffer.writeDouble(minutes);
		buffer.writeBoolean(superconducting);
	}
}
