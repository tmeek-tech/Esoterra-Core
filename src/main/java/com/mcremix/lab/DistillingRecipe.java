package com.mcremix.lab;

import java.util.List;
import java.util.Optional;

import javax.annotation.Nullable;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.mcremix.heat.HeatLevel;
import com.mcremix.registry.ModRecipes;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeBuilder.ProcessingRecipeParams;
import com.simibubi.create.foundation.fluid.FluidIngredient;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.items.wrapper.RecipeWrapper;

/**
 * A mixture a still splits by boiling point (the distillation design): its cuts, lightest first, each one pure fluid,
 * and last what is left behind. In the glass lab still, a bucket at a time, the cuts come over one after another
 * through the condenser into the cow receiver's flasks, and what is left stays in the round flask.
 * <pre>
 * {
 *   "type": "esoterra_core:distilling",
 *   "heat": "warm",                       // the least heat it boils at; each level hotter halves the time
 *   "ingredients": [{ "fluid": "esoterra_core:wood_spirit", "amount": 1000 }],
 *   "results": [{ "fluid": "esoterra_core:acetone", "amount": 100 }, { "fluid": "esoterra_core:methanol", "amount": 300 },
 *     { "fluid": "esoterra_core:vinegar", "amount": 600 }],   // the cuts, lightest first; the last is what is left
 *   "boiling_points": [56, 65, 100],      // in °C, for the thermometer and JEI; the residue's is where it starts
 *   "close": [true, true, false],         // cuts that boil close together come over slowly in a bare still
 *   "processingTime": 600                 // ticks the whole batch takes at its own heat
 * }
 * </pre>
 * A recipe without exactly one fluid to split, without a result, or whose cuts come to more than the mixture they are
 * cut from, is turned down as it loads (the game logs why), so a broken data pack recipe never reaches a still.
 * <p>
 * Liquid air (stage 4) splits only in the aluminium air column, {@code "still": "air_column"}, which the glass still and
 * steel column never take; its close pair needs {@code "extra_sections"} between them (two unless it says), and
 * {@code "reflux"} names what is piped into its top as reflux when that is not its top cut (liquid nitrogen).
 * <p>
 * Since 0.40.0 a mixture may carry a trace too little to make a cut of its own, {@code "trace": { "fluid":
 * "esoterra_core:neon", "every": 55000 }}: a mB of it for every so many mB of the mixture split, which the column gathers in
 * its top section and gives up only through its very top (the air's neon, Taran's pick).
 * <p>
 * Since 0.123.0 it may carry a heavy trace as well, {@code "heavy": { "fluid": "esoterra_core:crude_krypton", "every":
 * 81500 }}: one that boils well above its heaviest cut, gathered in its bottom section and given up only through its
 * very bottom (the air's krypton and xenon, ten times their real share on card 21's pick).
 */
public class DistillingRecipe extends ProcessingRecipe<RecipeWrapper> {
	private HeatLevel heat = HeatLevel.WARM;
	private int[] boilingPoints = new int[0];
	private boolean[] close = new boolean[0];
	/** Whether only the air column splits it. */
	private boolean airColumn;
	/** Sections a close pair of it needs between its cuts with no reflux. */
	private int extraSections = 2;
	/** What goes into its top as reflux, if not its top cut; reboiled, it goes off as its lightest cut. */
	@Nullable
	private Fluid reflux;
	/** A trace it carries too little of for a cut, gathered at the column's very top, if any. */
	@Nullable
	private Fluid trace;
	/** mB of the mixture split for each mB of its trace. */
	private int traceEvery;
	/** A heavy trace it carries, gathered at the column's very bottom, if any (0.123.0). */
	@Nullable
	private Fluid heavy;
	/** mB of the mixture split for each mB of its heavy trace. */
	private int heavyEvery;

	public DistillingRecipe(ProcessingRecipeParams params) {
		super(ModRecipes.DISTILLING, params);
	}

	/** The recipe a glass still or steel column splits {@code fluid} by, if any. */
	public static Optional<DistillingRecipe> find(@Nullable Level level, FluidStack fluid) {
		return find(level, fluid, false);
	}

	/** The recipe {@code fluid} splits by in the air column ({@code air}) or in the others, if any. */
	public static Optional<DistillingRecipe> find(@Nullable Level level, FluidStack fluid, boolean air) {
		if (level == null || fluid.isEmpty())
			return Optional.empty();
		return level.getRecipeManager().getAllRecipesFor(ModRecipes.DISTILLING_TYPE.get()).stream()
			.filter(r -> r.valid() && r.airColumn == air && r.feed().test(fluid)).findFirst();
	}

	/** Whether only the aluminium air column splits it. */
	public boolean airColumn() {
		return airColumn;
	}

	/** Sections its close pair needs between its two cuts with no reflux. */
	public int extraSections() {
		return extraSections;
	}

	/** What is piped into its top as reflux, if not its top cut. */
	@Nullable
	public Fluid reflux() {
		return reflux;
	}

	/** The trace it carries too little of for a cut, drawn off the column's very top, if any. */
	@Nullable
	public Fluid trace() {
		return trace;
	}

	/** mB of the mixture split for each mB of its trace. */
	public int traceEvery() {
		return traceEvery;
	}

	/** The heavy trace it carries, drawn off the column's very bottom, if any. */
	@Nullable
	public Fluid heavy() {
		return heavy;
	}

	/** mB of the mixture split for each mB of its heavy trace. */
	public int heavyEvery() {
		return heavyEvery;
	}

	/** One fluid to split, in an amount, at least a residue, and cuts that come to no more than the mixture. */
	public boolean valid() {
		if (getFluidIngredients().size() != 1 || getFluidIngredients().get(0).getRequiredAmount() <= 0
			|| getFluidResults().isEmpty())
			return false;
		long cut = 0;
		for (FluidStack each : cuts())
			cut += each.getAmount();
		return cut <= batch();
	}

	public FluidIngredient feed() {
		return getFluidIngredients().get(0);
	}

	/** How much of the mixture the amounts given are for. */
	public int batch() {
		return feed().getRequiredAmount();
	}

	/** The cuts, lightest first: every result but the last. */
	public List<FluidStack> cuts() {
		List<FluidStack> all = getFluidResults();
		return all.subList(0, Math.max(0, all.size() - 1));
	}

	/** What is left behind in the flask: the last result. */
	public FluidStack residue() {
		List<FluidStack> all = getFluidResults();
		return all.isEmpty() ? FluidStack.EMPTY : all.get(all.size() - 1);
	}

	public HeatLevel heat() {
		return heat;
	}

	/** The boiling point in °C of result {@code i}, cuts and residue alike; 0 if the recipe gives none. */
	public int boilingPoint(int i) {
		return i >= 0 && i < boilingPoints.length ? boilingPoints[i] : 0;
	}

	/** Whether cut {@code i} boils close to its neighbour, and so comes over slowly in a bare still. */
	public boolean close(int i) {
		return i >= 0 && i < close.length && close[i];
	}

	/** Never found as a crafting recipe is, only by its fluid with {@link #find}. */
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

	/** Up to five cuts (crude oil's) and what is left. */
	@Override
	protected int getMaxFluidOutputCount() {
		return 6;
	}

	@Override
	protected boolean canSpecifyDuration() {
		return true;
	}

	@Override
	public void readAdditional(JsonObject json) {
		if (!valid())
			throw new JsonSyntaxException("Distilling recipe " + getId() + " needs exactly one fluid ingredient with an "
				+ "amount, at least one fluid result, and its cuts (every result but the last) to come to no more than "
				+ "that amount");
		heat = HeatLevel.byName(GsonHelper.getAsString(json, "heat", "warm"));
		JsonArray points = GsonHelper.getAsJsonArray(json, "boiling_points", new JsonArray());
		boilingPoints = new int[points.size()];
		for (int i = 0; i < points.size(); i++)
			boilingPoints[i] = points.get(i).getAsInt();
		JsonArray closeness = GsonHelper.getAsJsonArray(json, "close", new JsonArray());
		close = new boolean[closeness.size()];
		for (int i = 0; i < closeness.size(); i++)
			close[i] = closeness.get(i).getAsBoolean();
		airColumn = "air_column".equals(GsonHelper.getAsString(json, "still", ""));
		extraSections = Math.max(0, GsonHelper.getAsInt(json, "extra_sections", 2));
		reflux = null;
		if (json.has("reflux")) {
			Fluid fluid = BuiltInRegistries.FLUID.get(new ResourceLocation(GsonHelper.getAsString(json, "reflux")));
			reflux = fluid == Fluids.EMPTY ? null : fluid;
		}
		trace = null;
		traceEvery = 0;
		if (json.has("trace")) {
			JsonObject given = GsonHelper.getAsJsonObject(json, "trace");
			Fluid fluid = BuiltInRegistries.FLUID.get(new ResourceLocation(GsonHelper.getAsString(given, "fluid")));
			traceEvery = Math.max(1, GsonHelper.getAsInt(given, "every", 1000));
			trace = fluid == Fluids.EMPTY ? null : fluid;
		}
		heavy = null;
		heavyEvery = 0;
		if (json.has("heavy")) {
			JsonObject given = GsonHelper.getAsJsonObject(json, "heavy");
			Fluid fluid = BuiltInRegistries.FLUID.get(new ResourceLocation(GsonHelper.getAsString(given, "fluid")));
			heavyEvery = Math.max(1, GsonHelper.getAsInt(given, "every", 1000));
			heavy = fluid == Fluids.EMPTY ? null : fluid;
		}
	}

	@Override
	public void readAdditional(FriendlyByteBuf buffer) {
		heat = HeatLevel.byId(buffer.readVarInt());
		boilingPoints = buffer.readVarIntArray();
		close = new boolean[buffer.readVarInt()];
		for (int i = 0; i < close.length; i++)
			close[i] = buffer.readBoolean();
		airColumn = buffer.readBoolean();
		extraSections = buffer.readVarInt();
		Fluid fluid = BuiltInRegistries.FLUID.get(buffer.readResourceLocation());
		reflux = fluid == Fluids.EMPTY ? null : fluid;
		Fluid traced = BuiltInRegistries.FLUID.get(buffer.readResourceLocation());
		trace = traced == Fluids.EMPTY ? null : traced;
		traceEvery = buffer.readVarInt();
		Fluid heavier = BuiltInRegistries.FLUID.get(buffer.readResourceLocation());
		heavy = heavier == Fluids.EMPTY ? null : heavier;
		heavyEvery = buffer.readVarInt();
	}

	@Override
	public void writeAdditional(JsonObject json) {
		json.addProperty("heat", heat.getSerializedName());
		JsonArray points = new JsonArray();
		for (int point : boilingPoints)
			points.add(point);
		json.add("boiling_points", points);
		JsonArray closeness = new JsonArray();
		for (boolean c : close)
			closeness.add(c);
		json.add("close", closeness);
		if (airColumn)
			json.addProperty("still", "air_column");
		json.addProperty("extra_sections", extraSections);
		if (reflux != null)
			json.addProperty("reflux", BuiltInRegistries.FLUID.getKey(reflux).toString());
		if (trace != null) {
			JsonObject traced = new JsonObject();
			traced.addProperty("fluid", BuiltInRegistries.FLUID.getKey(trace).toString());
			traced.addProperty("every", traceEvery);
			json.add("trace", traced);
		}
		if (heavy != null) {
			JsonObject heavier = new JsonObject();
			heavier.addProperty("fluid", BuiltInRegistries.FLUID.getKey(heavy).toString());
			heavier.addProperty("every", heavyEvery);
			json.add("heavy", heavier);
		}
	}

	@Override
	public void writeAdditional(FriendlyByteBuf buffer) {
		buffer.writeVarInt(heat.ordinal());
		buffer.writeVarIntArray(boilingPoints);
		buffer.writeVarInt(close.length);
		for (boolean c : close)
			buffer.writeBoolean(c);
		buffer.writeBoolean(airColumn);
		buffer.writeVarInt(extraSections);
		buffer.writeResourceLocation(BuiltInRegistries.FLUID.getKey(reflux == null ? Fluids.EMPTY : reflux));
		buffer.writeResourceLocation(BuiltInRegistries.FLUID.getKey(trace == null ? Fluids.EMPTY : trace));
		buffer.writeVarInt(traceEvery);
		buffer.writeResourceLocation(BuiltInRegistries.FLUID.getKey(heavy == null ? Fluids.EMPTY : heavy));
		buffer.writeVarInt(heavyEvery);
	}
}
