package com.mcremix.compat.jei;

import java.util.List;

import com.mcremix.McRemix;
import com.mcremix.registry.ModRefinery;
import com.mcremix.thermite.ThermiteCrucibleBlock;
import com.mcremix.thermite.ThermiteCrucibleBlockEntity;
import com.mcremix.thermite.ThermiteRecipe;
import com.simibubi.create.compat.jei.category.CreateRecipeCategory;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Thermite (0.124.0): a charge of thermite in a {@link ThermiteCrucibleBlock Thermite Crucible}, lit by a magnesium
 * ribbon, burns down to what its {@link ThermiteRecipe} leaves. One page, as the cupel's: the charge and the ribbon in,
 * the crucible drawn burning in the middle, what a charge leaves out; along the bar, how long it burns, and on its end
 * what lights the ribbon.
 */
public class ThermiteCategory extends AbstractRecipeCategory<ThermiteRecipe> {
	public static final RecipeType<ThermiteRecipe> TYPE = RecipeType.create(McRemix.ID, "thermite", ThermiteRecipe.class);

	public ThermiteCategory(IGuiHelper gui) {
		super(TYPE, Component.translatable("esoterra_core.jei.thermite"),
			gui.createDrawableItemStack(new ItemStack(ModRefinery.THERMITE_CRUCIBLE.get())), Page.WIDTH, Page.HEIGHT);
	}

	@Override
	public void setRecipe(IRecipeLayoutBuilder builder, ThermiteRecipe recipe, IFocusGroup focuses) {
		Page.input(builder, 0, 2).addIngredients(recipe.getIngredients().get(0));
		Page.input(builder, 1, 2).addItemStack(new ItemStack(ModRefinery.MAGNESIUM_RIBBON.get()))
			.addRichTooltipCallback((view, tooltip) -> tooltip.add(
				Component.translatable("esoterra_core.jei.thermite.fuse").withStyle(ChatFormatting.GOLD)));
		List<ProcessingOutput> outputs = recipe.getRollableResults();
		for (int i = 0; i < outputs.size(); i++) {
			ProcessingOutput output = outputs.get(i);
			Page.output(builder, i, outputs.size(), output.getChance()).addItemStack(output.getStack())
				.addRichTooltipCallback(CreateRecipeCategory.addStochasticTooltip(output));
		}
		// what lights the ribbon, on the end of the bar where a heated machine's fire goes
		builder.addSlot(RecipeIngredientRole.RENDER_ONLY, Page.BAR_SLOT_X, Page.BAR_SLOT_Y)
			.addItemStacks(List.of(new ItemStack(Items.FLINT_AND_STEEL), new ItemStack(Items.FIRE_CHARGE)))
			.addRichTooltipCallback((view, tooltip) -> tooltip.add(
				Component.translatable("esoterra_core.jei.thermite.lighter").withStyle(ChatFormatting.GOLD)));
	}

	@Override
	public void draw(ThermiteRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX,
		double mouseY) {
		Page.arrow(graphics, recipe.getRollableResults().size());
		Page.ground(graphics, false);
		Scene scene = Scene.open(graphics);
		// full, so the burning charges stand high enough to show over its near wall (half full they hid behind it)
		scene.block(ModRefinery.THERMITE_CRUCIBLE.getDefaultState()
			.setValue(ThermiteCrucibleBlock.FILL, ThermiteCrucibleBlock.Fill.BURNING)
			.setValue(ThermiteCrucibleBlock.LEVEL, ThermiteCrucibleBlock.HOLDS), Scene.MACHINE);
		scene.close();
		Page.bar(graphics, false, Component.translatable("esoterra_core.jei.thermite.time",
			JeiText.seconds(Math.max(20, recipe.getProcessingDuration()))), null, true);
	}

	@Override
	public void getTooltip(ITooltipBuilder tooltip, ThermiteRecipe recipe, IRecipeSlotsView slots, double mouseX,
		double mouseY) {
		if (Page.overBar(mouseX, mouseY) && mouseX < Page.BAR_SLOT_X) {
			tooltip.add(Component.translatable("esoterra_core.jei.thermite.charges", ThermiteCrucibleBlock.HOLDS));
			tooltip.add(Component.translatable("esoterra_core.jei.thermite.sparks",
				ThermiteCrucibleBlockEntity.SPARKS_REACH).withStyle(ChatFormatting.GOLD));
		}
	}
}
