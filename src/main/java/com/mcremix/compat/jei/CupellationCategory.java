package com.mcremix.compat.jei;

import java.util.List;

import com.mcremix.McRemix;
import com.mcremix.cupel.CupelBlock;
import com.mcremix.cupel.CupelBlockEntity;
import com.mcremix.fluids.MoltenMetal;
import com.mcremix.heat.HeatLevel;
import com.mcremix.registry.ModOldMetals;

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
import net.minecraftforge.fluids.FluidStack;

/**
 * Cupellation (0.121.0): molten lead in a {@link CupelBlock Cupel} over anything Searing soaks away into its bone ash,
 * and leaves a nugget of silver for every ingot's worth. One page, as the crucible's are: the lead in, the cupel drawn
 * on a fed blaze burner with lead in its hollow, the nugget out, and beside it the spent cupel the lead leaves at last;
 * along the bar, how hot and how long, and over it, that Blazing is faster.
 */
public class CupellationCategory extends AbstractRecipeCategory<CupellationCategory.Cupellation> {
	public static final RecipeType<Cupellation> TYPE = RecipeType.create(McRemix.ID, "cupellation", Cupellation.class);
	/** How far in from the bone ash the lead is drawn, as the cupel's renderer has it, in blocks. */
	private static final float INSET = .05f / 16;

	/** The lead an ingot of silver's nugget takes, the nugget, and the cupel all the lead it takes leaves. */
	public record Cupellation(FluidStack lead, ItemStack silver, ItemStack spent) {
		public static List<Cupellation> all() {
			return List.of(new Cupellation(MoltenMetal.LEAD.stack(CupelBlockEntity.LEAD_PER_NUGGET),
				new ItemStack(ModOldMetals.SILVER_NUGGET.get()), new ItemStack(ModOldMetals.SPENT_CUPEL.get())));
		}
	}

	public CupellationCategory(IGuiHelper gui) {
		super(TYPE, Component.translatable("esoterra_core.jei.cupellation"),
			gui.createDrawableItemStack(new ItemStack(ModOldMetals.CUPEL.get())), Page.WIDTH, Page.HEIGHT);
	}

	@Override
	public void setRecipe(IRecipeLayoutBuilder builder, Cupellation recipe, IFocusGroup focuses) {
		Page.fluid(Page.input(builder, 0, 1), recipe.lead());
		Page.output(builder, 0, 2, 1).addItemStack(recipe.silver());
		Page.output(builder, 1, 2, 1).addItemStack(recipe.spent())
			.addRichTooltipCallback((view, tooltip) -> tooltip.add(Component.translatable(
				"esoterra_core.jei.cupellation.spent", CupelBlockEntity.LIFE / CupelBlockEntity.LEAD_PER_NUGGET)
				.withStyle(ChatFormatting.GOLD)));
		Page.heatSources(builder, HeatLevel.SEARING);
	}

	@Override
	public void draw(Cupellation recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
		// the cupel is a dish a quarter of a block high, so it stands on its burner a block up the column, the burner
		// where a machine goes and the dish over it in the middle of the page
		Page.arrow(graphics, 2);
		Page.raisedGlow(graphics);
		float[] hollow = CupelBlock.HOLLOW;
		float k = 1 / 16f;
		Scene scene = Scene.open(graphics);
		scene.block(ModOldMetals.CUPEL.getDefaultState().setValue(CupelBlock.SOAK, 1), Scene.ABOVE);
		scene.fluid(recipe.lead(), Scene.ABOVE, hollow[0] * k + INSET, hollow[1] * k, hollow[2] * k + INSET,
			hollow[3] * k - INSET, (hollow[1] + (hollow[4] - hollow[1]) * .6f) * k, hollow[5] * k - INSET);
		scene.close();
		Scene.heat(graphics, HeatLevel.SEARING, Scene.MACHINE);
		Page.bar(graphics, false, JeiText.heatAndTime(HeatLevel.SEARING, CupelBlockEntity.TICKS_PER_NUGGET), null, true);
	}

	@Override
	public void getTooltip(ITooltipBuilder tooltip, Cupellation recipe, IRecipeSlotsView slots, double mouseX,
		double mouseY) {
		if (Page.overBar(mouseX, mouseY) && mouseX < Page.BAR_SLOT_X)
			tooltip.add(Component.translatable("esoterra_core.jei.hotter_is_faster"));
	}
}
