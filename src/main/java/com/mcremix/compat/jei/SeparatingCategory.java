package com.mcremix.compat.jei;

import com.mcremix.McRemix;
import com.mcremix.fluids.Chemical;
import com.mcremix.rareearths.SeparatingRecipe;
import com.mcremix.registry.ModRareEarths;
import com.simibubi.create.compat.jei.category.CreateRecipeCategory;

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
import net.minecraftforge.fluids.FluidStack;

/**
 * Separating (0.129.0): a liquor parted along a bank of separation cells ({@link SeparatingRecipe}). The page draws the
 * bank as a strip of cells, the liquor going in at its left end, each cell coloured by the band of liquor it holds, and
 * each result's slot over or under the cell it comes out at, turn about so that neighbours fit. The bar gives the cells
 * the bank needs for every result and the liquor a pass takes; a cell of the strip names its band under the mouse.
 */
public class SeparatingCategory extends AbstractRecipeCategory<SeparatingRecipe> {
	public static final RecipeType<SeparatingRecipe> TYPE = RecipeType.create(McRemix.ID, "separating",
		SeparatingRecipe.class);
	private static final int STRIP_X = 30, STRIP_WIDTH = 140, STRIP_Y = 40, STRIP_HEIGHT = 10;
	private static final int ABOVE = STRIP_Y - 22, BELOW = STRIP_Y + STRIP_HEIGHT + 5;
	/** The steel round the strip and between its cells. */
	private static final int STEEL = 0xFF4A4B50, LINK = 0xFF8A8B90;

	public SeparatingCategory(IGuiHelper gui) {
		super(TYPE, Component.translatable("esoterra_core.jei.separating"),
			gui.createDrawableItemStack(new ItemStack(ModRareEarths.SEPARATION_CELL.get())), Page.WIDTH, Page.HEIGHT);
	}

	@Override
	public void setRecipe(IRecipeLayoutBuilder builder, SeparatingRecipe recipe, IFocusGroup focuses) {
		Page.fluid(builder.addSlot(RecipeIngredientRole.INPUT, 7, STRIP_Y - 3)
			.setBackground(CreateRecipeCategory.getRenderedSlot(), -1, -1), recipe.liquor());
		for (int i = 0; i < recipe.results(); i++) {
			int cell = recipe.outlet(i);
			Page.fluid(builder.addSlot(RecipeIngredientRole.OUTPUT, centre(recipe, cell) - 8, i % 2 == 0 ? ABOVE : BELOW)
					.setBackground(CreateRecipeCategory.getRenderedSlot(), -1, -1), recipe.result(i))
				.addRichTooltipCallback((view, tooltip) -> tooltip.add(
					Component.translatable("esoterra_core.jei.separating.outlet", cell).withStyle(ChatFormatting.GRAY)));
		}
	}

	/** The strip's width for one cell. */
	private static float cellWidth(SeparatingRecipe recipe) {
		return STRIP_WIDTH / (float) Math.max(1, recipe.cells());
	}

	/** Where cell {@code cell}'s middle is across the page, counted from 1 at the liquor end. */
	private static int centre(SeparatingRecipe recipe, int cell) {
		return STRIP_X + Math.round((cell - .5f) * cellWidth(recipe));
	}

	/** The band cell {@code cell} holds: the result whose outlet is the next at or after it. */
	private static FluidStack band(SeparatingRecipe recipe, int cell) {
		for (int i = 0; i < recipe.results(); i++)
			if (cell <= recipe.outlet(i))
				return recipe.result(i);
		return FluidStack.EMPTY;
	}

	private static int colour(FluidStack fluid) {
		Chemical chemical = fluid.isEmpty() ? null : Chemical.of(fluid.getFluid());
		return chemical == null ? 0xFF9AA6B2 : 0xFF000000 | chemical.color;
	}

	@Override
	public void draw(SeparatingRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX,
		double mouseY) {
		float w = cellWidth(recipe);
		graphics.fill(STRIP_X - 1, STRIP_Y - 1, STRIP_X + STRIP_WIDTH + 1, STRIP_Y + STRIP_HEIGHT + 1, STEEL);
		for (int cell = 1; cell <= recipe.cells(); cell++) {
			int x0 = STRIP_X + Math.round((cell - 1) * w), x1 = STRIP_X + Math.round(cell * w);
			graphics.fill(x0, STRIP_Y, x1 - (w >= 4 ? 1 : 0), STRIP_Y + STRIP_HEIGHT, colour(band(recipe, cell)));
		}
		// the liquor's way in, and a link from each slot to its cell
		graphics.fill(25, STRIP_Y + 4, STRIP_X - 1, STRIP_Y + 6, LINK);
		for (int i = 0; i < recipe.results(); i++) {
			int x = centre(recipe, recipe.outlet(i));
			if (i % 2 == 0)
				graphics.fill(x, ABOVE + 17, x + 1, STRIP_Y - 1, LINK);
			else
				graphics.fill(x, STRIP_Y + STRIP_HEIGHT + 1, x + 1, BELOW, LINK);
		}
		Component cells = Component.translatable("esoterra_core.jei.separating.cells", recipe.cells());
		Component pass = Component.translatable("esoterra_core.jei.separating.pass", recipe.amount());
		Page.bar(graphics, false, cells, Page.fits(cells, pass, false) ? pass : null, false);
	}

	@Override
	public void getTooltip(ITooltipBuilder tooltip, SeparatingRecipe recipe, IRecipeSlotsView slots, double mouseX,
		double mouseY) {
		if (mouseY >= STRIP_Y && mouseY < STRIP_Y + STRIP_HEIGHT && mouseX >= STRIP_X
			&& mouseX < STRIP_X + STRIP_WIDTH) {
			int cell = Math.min(recipe.cells(), 1 + (int) ((mouseX - STRIP_X) / cellWidth(recipe)));
			tooltip.add(Component.translatable("esoterra_core.jei.separating.cell", cell));
			tooltip.add(band(recipe, cell).getDisplayName().copy().withStyle(ChatFormatting.GRAY));
		}
		if (Page.overBar(mouseX, mouseY)) {
			tooltip.add(Component.translatable("esoterra_core.jei.separating.pass", recipe.amount()));
			tooltip.add(Component.translatable("esoterra_core.jei.separating.mixers").withStyle(ChatFormatting.GOLD));
		}
	}
}
