package com.mcremix.compat.jei;

import com.mcremix.McRemix;
import com.mcremix.arcfurnace.ArcFurnaceBlockEntity;
import com.mcremix.arcfurnace.ArcFurnaceRecipe;
import com.mcremix.registry.ModBlocks;

import com.mojang.blaze3d.vertex.PoseStack;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * What the Arc Furnace melts down, and the energy its arc puts into each, shown as the time that takes at the power
 * the arc draws on 20 V, and the argon that makes it give half again; the whole furnace is drawn as its item is.
 */
public class ArcFurnaceCategory extends AbstractRecipeCategory<ArcFurnaceRecipe> {
	public static final RecipeType<ArcFurnaceRecipe> TYPE =
		RecipeType.create(McRemix.ID, "arc_furnace", ArcFurnaceRecipe.class);
	/** Where the furnace is drawn, its item four times a slot's size. */
	private static final float FURNACE_X = 62, FURNACE_Y = 8, FURNACE_SCALE = 4;
	/** The power the time shown is for: 20 V across the arc's quarter ohm. */
	private static final float WATTS = 20 * 20 / ArcFurnaceBlockEntity.ARC_RESISTANCE;

	public ArcFurnaceCategory(IGuiHelper gui) {
		super(TYPE, Component.translatable("mcremix.jei.arc_furnace"),
			gui.createDrawableItemStack(new ItemStack(ModBlocks.ARC_FURNACE.get())), Page.WIDTH, Page.HEIGHT);
	}

	@Override
	public void setRecipe(IRecipeLayoutBuilder builder, ArcFurnaceRecipe recipe, IFocusGroup focuses) {
		Page.input(builder, 0, 1).addIngredients(recipe.input());
		Page.output(builder, 0, 1, 1).addItemStack(recipe.result());
	}

	@Override
	public void draw(ArcFurnaceRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX,
		double mouseY) {
		Page.arrow(graphics, 1);
		Page.ground(graphics, false);
		// the whole furnace, as its item draws it, standing on the shadow
		PoseStack ms = graphics.pose();
		ms.pushPose();
		ms.translate(FURNACE_X, FURNACE_Y, 0);
		ms.scale(FURNACE_SCALE, FURNACE_SCALE, 1);
		graphics.renderItem(new ItemStack(ModBlocks.ARC_FURNACE.get()), 0, 0);
		ms.popPose();
		int ticks = Math.round(recipe.energy() / WATTS * 20);
		Page.bar(graphics, false, Component.translatable("mcremix.jei.arc_furnace.energy",
			JeiText.decimal(recipe.energy() / 1000.0), JeiText.seconds(ticks), JeiText.decimal(WATTS / 1000.0)), null,
			false);
	}

	@Override
	public void getTooltip(ITooltipBuilder tooltip, ArcFurnaceRecipe recipe, IRecipeSlotsView slots, double mouseX,
		double mouseY) {
		if (!Page.overBar(mouseX, mouseY))
			return;
		tooltip.add(Component.translatable("mcremix.jei.arc_furnace.energy.note"));
		tooltip.add(Component.translatable("mcremix.jei.arc_furnace.weak", Math.round(ArcFurnaceBlockEntity.MELTS_FROM)));
		tooltip.add(Component.translatable("mcremix.jei.arc_furnace.argon", ArcFurnaceBlockEntity.ARGON_PER_MELT));
	}
}
