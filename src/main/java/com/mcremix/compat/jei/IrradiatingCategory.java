package com.mcremix.compat.jei;

import java.util.Locale;

import com.mcremix.McRemix;
import com.mcremix.pile.FuelChannelBlock;
import com.mcremix.pile.FuelChannelBlockEntity;
import com.mcremix.pile.IrradiatingRecipe;
import com.mcremix.registry.ModPile;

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
import net.minecraft.world.item.ItemStack;

/**
 * Irradiating (0.132.0): a target pushed through a fuel channel of a running graphite pile, which its neutrons turn into
 * something else ({@link IrradiatingRecipe}). One page: the target in, a channel holding one drawn in the middle, what
 * it becomes out; along the bar how many MJ of neutrons it takes, and, if it takes none where the flux is thin, how
 * thick the flux has to be.
 */
public class IrradiatingCategory extends AbstractRecipeCategory<IrradiatingRecipe> {
	public static final RecipeType<IrradiatingRecipe> TYPE = RecipeType.create(McRemix.ID, "irradiating",
		IrradiatingRecipe.class);

	public IrradiatingCategory(IGuiHelper gui) {
		super(TYPE, Component.translatable("esoterra_core.jei.irradiating"),
			gui.createDrawableItemStack(new ItemStack(ModPile.FUEL_CHANNEL.get())), Page.WIDTH, Page.HEIGHT);
	}

	@Override
	public void setRecipe(IRecipeLayoutBuilder builder, IrradiatingRecipe recipe, IFocusGroup focuses) {
		Page.input(builder, 0, 1).addIngredients(recipe.getIngredients().get(0));
		Page.output(builder, 0, 1, 1).addItemStack(recipe.result());
	}

	@Override
	public void draw(IrradiatingRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX,
		double mouseY) {
		Page.arrow(graphics, 1);
		Page.ground(graphics, false);
		Scene scene = Scene.open(graphics);
		scene.block(ModPile.FUEL_CHANNEL.getDefaultState().setValue(FuelChannelBlock.AXIS, Direction.Axis.Z)
			.setValue(FuelChannelBlock.LOAD, FuelChannelBlock.Load.TARGET), Scene.MACHINE);
		scene.close();
		Component left = Component.translatable("esoterra_core.jei.irradiating.fluence",
			String.format(Locale.ROOT, "%.0f", recipe.fluence()));
		Component right = recipe.minFlux() > 0 ? Component.translatable("esoterra_core.jei.irradiating.min_flux",
			FuelChannelBlockEntity.kilowatts(recipe.minFlux())) : null;
		Page.bar(graphics, false, left, right, false);
	}

	@Override
	public void getTooltip(ITooltipBuilder tooltip, IrradiatingRecipe recipe, IRecipeSlotsView slots, double mouseX,
		double mouseY) {
		if (!Page.overBar(mouseX, mouseY))
			return;
		tooltip.add(Component.translatable("esoterra_core.jei.irradiating.how"));
		if (recipe.minFlux() > 0)
			tooltip.add(Component.translatable("esoterra_core.jei.irradiating.thin",
				FuelChannelBlockEntity.kilowatts(recipe.minFlux())).withStyle(ChatFormatting.GOLD));
	}
}
