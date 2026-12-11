package com.mcremix.compat.jei;

import java.util.List;

import com.mcremix.McRemix;
import com.mcremix.blastfurnace.BessemerConverterBlock;
import com.mcremix.blastfurnace.BessemerConverterBlockEntity;
import com.mcremix.client.ModPartialModels;
import com.mcremix.fluids.Chemical;
import com.mcremix.fluids.MoltenMetal;
import com.mcremix.registry.ModBlastFurnace;
import com.mcremix.registry.ModRefinery;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;

/**
 * A Bessemer converter blowing pig iron into steel (0.53.0): an ingot's worth in, the air or oxygen that blows it, and
 * the steel out, with the vanadium slag it leaves for every nine ingots (0.124.0). There is no recipe for it in data, only this. The converter stands upright, its mouth to us, steel in
 * it.
 */
public class BessemerConverterCategory extends AbstractRecipeCategory<BessemerConverterCategory.Display> {
	public static final RecipeType<Display> TYPE =
		RecipeType.create(McRemix.ID, "bessemer_converter", Display.class);

	public enum Display {
		INSTANCE;

		static List<Display> all() {
			return List.of(INSTANCE);
		}
	}

	public BessemerConverterCategory(IGuiHelper gui) {
		super(TYPE, Component.translatable("esoterra_core.jei.bessemer_converter"),
			gui.createDrawableItemStack(ModBlastFurnace.CONVERTER.asStack()), Page.WIDTH, Page.HEIGHT);
	}

	@Override
	public void setRecipe(IRecipeLayoutBuilder builder, Display display, IFocusGroup focuses) {
		Page.fluid(Page.input(builder, 0, 2), MoltenMetal.PIG_IRON.stack(MoltenMetal.INGOT));
		Page.fluid(Page.input(builder, 1, 2))
			.addFluidStack(Chemical.AIR.fluid(), BessemerConverterBlockEntity.AIR_PER_INGOT)
			.addFluidStack(Chemical.OXYGEN.fluid(), BessemerConverterBlockEntity.OXYGEN_PER_INGOT)
			.addRichTooltipCallback((view, tooltip) -> tooltip.add(Component.translatable(
				"esoterra_core.jei.bessemer_converter.fan", Math.round(BessemerConverterBlockEntity.AIR_PER_RPM))));
		Page.fluid(Page.output(builder, 0, 2, 1), MoltenMetal.STEEL.stack(MoltenMetal.INGOT));
		// (0.124.0) the vanadium the blast burns into the slag: one for every nine ingots, tipped out after the steel
		Page.output(builder, 1, 2, 1).addItemStack(ModRefinery.VANADIUM_SLAG.asStack())
			.addRichTooltipCallback((view, tooltip) -> tooltip.add(Component.translatable(
				"esoterra_core.jei.bessemer_converter.slag").withStyle(ChatFormatting.GOLD)));
	}

	@Override
	public void draw(Display display, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
		Page.arrow(graphics, 2);
		Page.ground(graphics, false);
		Scene scene = Scene.open(graphics);
		scene.block(ModBlastFurnace.CONVERTER.getDefaultState().setValue(BessemerConverterBlock.FACING,
			Direction.SOUTH), Scene.MACHINE);
		scene.part(ModPartialModels.BESSEMER_VESSEL, Scene.MACHINE, 0, 0, 0);
		scene.fluid(MoltenMetal.STEEL.stack(MoltenMetal.INGOT), Scene.MACHINE, 6 / 16f, 13.5f / 16, 8.5f / 16,
			10 / 16f, 14.5f / 16, 12.5f / 16);
		scene.close();
		Page.bar(graphics, false, Component.translatable("esoterra_core.jei.bessemer_converter.air",
			BessemerConverterBlockEntity.AIR_PER_INGOT, BessemerConverterBlockEntity.OXYGEN_PER_INGOT), null, false);
	}

	@Override
	public void getTooltip(ITooltipBuilder tooltip, Display display, IRecipeSlotsView slots, double mouseX,
		double mouseY) {
		if (!Page.overBar(mouseX, mouseY))
			return;
		tooltip.add(Component.translatable("esoterra_core.jei.bessemer_converter.heat"));
		tooltip.add(Component.translatable("esoterra_core.jei.bessemer_converter.fan",
			Math.round(BessemerConverterBlockEntity.AIR_PER_RPM)));
	}
}
