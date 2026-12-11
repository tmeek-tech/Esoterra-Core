package com.mcremix.compat.jei;

import com.mcremix.McRemix;
import com.mcremix.hardmetals.SinteringClampBlock;
import com.mcremix.hardmetals.SinteringClampBlockEntity;
import com.mcremix.hardmetals.SinteringRecipe;
import com.mcremix.registry.ModHardMetals;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * Sintering (0.127.0): a pressed bar of metal powder clamped in a {@link SinteringClampBlock Sintering Clamp}, a
 * current run through it until its grains weld into one ({@link SinteringRecipe}). One page, as the thermite's: the
 * pressed bar in, the clamp drawn with a bar glowing in its jaws, the sintered bar out; along the bar, the energy it
 * takes and the least power it takes it at.
 */
public class SinteringCategory extends AbstractRecipeCategory<SinteringRecipe> {
	public static final RecipeType<SinteringRecipe> TYPE = RecipeType.create(McRemix.ID, "sintering",
		SinteringRecipe.class);

	public SinteringCategory(IGuiHelper gui) {
		super(TYPE, Component.translatable("esoterra_core.jei.sintering"),
			gui.createDrawableItemStack(new ItemStack(ModHardMetals.SINTERING_CLAMP.get())), Page.WIDTH, Page.HEIGHT);
	}

	@Override
	public void setRecipe(IRecipeLayoutBuilder builder, SinteringRecipe recipe, IFocusGroup focuses) {
		Page.input(builder, 0, 1).addIngredients(recipe.getIngredients().get(0));
		Page.output(builder, 0, 1, 1).addItemStack(recipe.result());
	}

	private static Component energy(SinteringRecipe recipe) {
		return Component.translatable("esoterra_core.jei.sintering.energy", recipe.energy() / 1000);
	}

	private static Component power(SinteringRecipe recipe) {
		return Component.translatable("esoterra_core.jei.sintering.power",
			SinteringClampBlockEntity.kilowatts(recipe.minPower()));
	}

	@Override
	public void draw(SinteringRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX,
		double mouseY) {
		Page.arrow(graphics, 1);
		Page.ground(graphics, false);
		Scene scene = Scene.open(graphics);
		scene.block(ModHardMetals.SINTERING_CLAMP.getDefaultState()
			.setValue(SinteringClampBlock.BAR, SinteringClampBlock.Bar.PRESSED)
			.setValue(SinteringClampBlock.LIT, true), Scene.MACHINE);
		scene.close();
		Component energy = energy(recipe), power = power(recipe);
		Page.bar(graphics, false, energy, Page.fits(energy, power, false) ? power : null, false);
	}

	@Override
	public void getTooltip(ITooltipBuilder tooltip, SinteringRecipe recipe, IRecipeSlotsView slots, double mouseX,
		double mouseY) {
		if (Page.overBar(mouseX, mouseY)) {
			tooltip.add(power(recipe));
			tooltip.add(Component.translatable("esoterra_core.jei.sintering.glows").withStyle(ChatFormatting.GOLD));
		}
	}
}
