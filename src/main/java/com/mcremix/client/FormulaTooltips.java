package com.mcremix.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mcremix.McRemix;
import com.mcremix.element.BohrTooltip;
import com.mcremix.element.Element;
import com.mcremix.element.Elements;
import com.mcremix.formula.FormulaTooltip;
import com.mcremix.formula.Formulas;
import com.mcremix.formula.StructuralFormula;
import com.mojang.datafixers.util.Either;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.minecraftforge.client.event.RenderTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Structural formulas on tooltips (Taran, 0.25.0), always shown, under the name: of the items each formula lists, of
 * the buckets of its fluids, and of those fluids where JEI shows them, known there by their names. An element on its
 * own shows its Bohr model in the same place (Taran, 0.118.0), where it showed its symbol alone from 0.26.0: the items
 * and fluids in its element tag ({@link Elements}), their buckets and flasks, and the fluids in JEI.
 */
@Mod.EventBusSubscriber(modid = McRemix.ID, value = Dist.CLIENT)
public final class FormulaTooltips {
	private FormulaTooltips() {}

	/** On the mod bus. */
	public static void onRegisterTooltipFactories(RegisterClientTooltipComponentFactoriesEvent event) {
		event.register(FormulaTooltip.class, tooltip -> new FormulaTooltipRenderer(tooltip.formula()));
		event.register(BohrTooltip.class, tooltip -> new BohrTooltipRenderer(tooltip.element()));
	}

	/** On the mod bus. */
	public static void onRegisterReloadListeners(RegisterClientReloadListenersEvent event) {
		event.registerReloadListener(new Loader());
	}

	@SubscribeEvent
	public static void onGatherComponents(RenderTooltipEvent.GatherComponents event) {
		List<Either<FormattedText, TooltipComponent>> lines = event.getTooltipElements();
		TooltipComponent drawing = drawing(event.getItemStack());
		if (drawing == null && event.getItemStack().isEmpty() && !lines.isEmpty())
			drawing = lines.get(0).left().map(FormulaTooltips::fluidNamed).orElse(null);
		if (drawing != null)
			lines.add(Math.min(1, lines.size()), Either.right(drawing));
	}

	/** A compound's structural formula, or else, for an element on its own, its Bohr model. */
	@Nullable
	private static TooltipComponent drawing(ItemStack stack) {
		StructuralFormula formula = Formulas.index().of(stack);
		if (formula != null)
			return new FormulaTooltip(formula);
		Element element = Elements.index().of(stack);
		return element == null ? null : new BohrTooltip(element);
	}

	/** A tooltip with no item whose first line names a fluid, as JEI's tooltips for fluids do. */
	@Nullable
	private static TooltipComponent fluidNamed(FormattedText line) {
		if (!(line instanceof Component component && component.getContents() instanceof TranslatableContents name))
			return null;
		StructuralFormula formula = Formulas.index().ofName(name.getKey());
		if (formula != null)
			return new FormulaTooltip(formula);
		Element element = Elements.index().ofName(name.getKey());
		return element == null ? null : new BohrTooltip(element);
	}

	/** Reads assets/&lt;namespace&gt;/formulas with the other resources, so a resource pack can change them. */
	private static class Loader extends SimpleJsonResourceReloadListener {
		Loader() {
			super(new Gson(), "formulas");
		}

		@Override
		protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
			List<StructuralFormula> formulas = new ArrayList<>();
			files.forEach((id, json) -> {
				try {
					formulas.add(StructuralFormula.fromJson(GsonHelper.convertToJsonObject(json, id.toString())));
				} catch (RuntimeException e) {
					McRemix.LOGGER.error("Couldn't read structural formula {}", id, e);
				}
			});
			Formulas.set(formulas);
			FormulaTooltipRenderer.forget();
			BohrTooltipRenderer.forget();
		}
	}
}
