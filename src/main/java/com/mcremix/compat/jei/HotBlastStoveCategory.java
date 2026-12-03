package com.mcremix.compat.jei;

import java.util.List;

import com.mcremix.McRemix;
import com.mcremix.blastfurnace.HotBlastStove;
import com.mcremix.blastfurnace.HotBlastStoveBlock;
import com.mcremix.blastfurnace.HotBlastStoveBlockEntity;
import com.mcremix.blastfurnace.HotBlastStoveBlockEntity.Gas;
import com.mcremix.fluids.Chemical;
import com.mcremix.registry.ModBlastFurnace;
import com.simibubi.create.foundation.gui.AllGuiTextures;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;

/**
 * One page per gas a hot blast stove burns (0.53.0): how much of it heats the bricks enough to blow a bucket's worth
 * of air through them as hot blast, and how hot a mB of it makes them. The stove is drawn whole, lit, by the blocks
 * that draw each layer.
 */
public class HotBlastStoveCategory extends AbstractRecipeCategory<Gas> {
	public static final RecipeType<Gas> TYPE = RecipeType.create(McRemix.ID, "hot_blast_stove", Gas.class);
	/** mB of hot blast each page shows coming out. */
	private static final int BLOWN = 1000;
	/** Where the stove stands on the page, and how big a block of it is drawn. */
	private static final int STOVE_X = 80, STOVE_Y = 4, SCALE = 9;

	public HotBlastStoveCategory(IGuiHelper gui) {
		super(TYPE, Component.translatable("esoterra_core.jei.hot_blast_stove"),
			gui.createDrawableItemStack(ModBlastFurnace.STOVE_ITEM.asStack()), Page.WIDTH, Page.HEIGHT);
	}

	static List<Gas> all() {
		return List.of(Gas.values());
	}

	/** mB of the gas that heats the bricks enough to blow {@link #BLOWN} of hot blast. */
	static int burnt(Gas gas) {
		return Math.round(BLOWN * HotBlastStoveBlockEntity.COOLING / gas.heat);
	}

	@Override
	public void setRecipe(IRecipeLayoutBuilder builder, Gas gas, IFocusGroup focuses) {
		Page.fluid(Page.input(builder, 0, 2), gas.chemical.stack(burnt(gas)));
		Page.fluid(Page.input(builder, 1, 2), Chemical.AIR.stack(BLOWN))
			.addRichTooltipCallback((view, tooltip) -> tooltip.add(Component.translatable(
				"esoterra_core.jei.blast_furnace.fan", Math.round(HotBlastStoveBlockEntity.AIR_PER_RPM))));
		Page.fluid(Page.output(builder, 0, 1, 1), Chemical.HOT_BLAST.stack(BLOWN));
	}

	@Override
	public void draw(Gas gas, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
		Page.arrow(graphics, 1);
		AllGuiTextures.JEI_SHADOW.render(graphics, STOVE_X - 18, STOVE_Y + 64);
		Direction facing = Direction.SOUTH;
		Scene scene = Scene.open(graphics, STOVE_X, STOVE_Y);
		for (int layer = 0; layer < HotBlastStove.HEIGHT; layer++) {
			int part = HotBlastStove.part(0, layer, 0);
			BlockPos at = HotBlastStove.offset(part, facing);
			scene.block(ModBlastFurnace.STOVE.getDefaultState().setValue(HotBlastStoveBlock.PART, part)
					.setValue(HotBlastStoveBlock.FACING, facing).setValue(HotBlastStoveBlock.LIT, true),
				at.getX(), HotBlastStove.HEIGHT - 1 - layer, at.getZ(), SCALE);
		}
		scene.close();
		Page.bar(graphics, false, Component.translatable("esoterra_core.jei.hot_blast_stove.heat",
			JeiText.decimal(gas.heat)), null, false);
	}

	@Override
	public void getTooltip(ITooltipBuilder tooltip, Gas gas, IRecipeSlotsView slots, double mouseX, double mouseY) {
		if (!Page.overBar(mouseX, mouseY))
			return;
		tooltip.add(Component.translatable("esoterra_core.jei.hot_blast_stove.hottest",
			Math.round(HotBlastStoveBlockEntity.HOTTEST)));
		tooltip.add(Component.translatable("esoterra_core.jei.hot_blast_stove.blast",
			Math.round(HotBlastStoveBlockEntity.BLOWS_FROM), HotBlastStoveBlockEntity.BLOW_RATE));
	}
}
