package com.mcremix.compat.jei;

import java.util.ArrayList;
import java.util.List;

import com.mcremix.McRemix;
import com.mcremix.client.ModPartialModels;
import com.mcremix.crucible.CrucibleBlock;
import com.mcremix.crucible.SandMoldBlock;
import com.mcremix.crucible.SandMoldItem;
import com.mcremix.fluids.MoltenMetal;
import com.mcremix.registry.ModBlocks;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.fluids.FluidStack;

/**
 * Casting (Taran, 0.28.0): a tipping crucible's stream fills a sand mold, set down or on a depot or belt, with one
 * metal, an ingot's worth or a block's, and once full it sets, the casting breaks out and the sand falls away
 * ({@link SandMoldItem}). There is no recipe for it in data; every metal casts both ways. The page shows a mold set down
 * (0.47.2), as a player first casts, with the crucible a block up and a block behind pouring into its runner.
 */
public class CastingCategory extends AbstractRecipeCategory<CastingCategory.Display> {
	public static final RecipeType<Display> TYPE = RecipeType.create(McRemix.ID, "casting", Display.class);
	/** How far over the crucible is tipped, pouring, and how far behind the mold it stands, in blocks. */
	private static final float TILT = 75, BEHIND = 1;
	/** The stream's width, as the crucible's renderer has it. */
	private static final float STREAM = 1.5f / 16;

	public record Display(MoltenMetal metal, SandMoldItem mold) {
		static List<Display> all() {
			List<Display> out = new ArrayList<>();
			for (SandMoldBlock mold : new SandMoldBlock[] { ModBlocks.SAND_INGOT_MOLD.get(), ModBlocks.SAND_BLOCK_MOLD.get() })
				for (MoltenMetal metal : MoltenMetal.values())
					out.add(new Display(metal, mold.item()));
			return out;
		}

		/** The casting it breaks out as: nine bars for a block mold of a metal with no block (solder). */
		ItemStack casting() {
			if (mold.castsBlock && metal.block() == null)
				return new ItemStack(metal.ingot(), MoltenMetal.BLOCK / MoltenMetal.INGOT);
			return new ItemStack(mold.castsBlock ? metal.block() : metal.ingot());
		}

		SandMoldBlock block() {
			return (SandMoldBlock) mold.getBlock();
		}
	}

	public CastingCategory(IGuiHelper gui) {
		super(TYPE, Component.translatable("esoterra_core.jei.casting"),
			gui.createDrawableItemStack(ModBlocks.SAND_INGOT_MOLD.asStack()), Page.WIDTH, Page.HEIGHT);
	}

	@Override
	public void setRecipe(IRecipeLayoutBuilder builder, Display recipe, IFocusGroup focuses) {
		Page.input(builder, 0, 2).addItemStack(new ItemStack(recipe.mold()));
		Page.fluid(Page.input(builder, 1, 2), recipe.metal().stack(recipe.mold().capacity));
		Page.output(builder, 0, 2, 1).addItemStack(recipe.casting());
		Page.output(builder, 1, 2, 1).addItemStack(new ItemStack(Items.SAND, recipe.mold().sand));
	}

	@Override
	public void draw(Display recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
		Page.arrow(graphics, 2);
		Page.ground(graphics, false);
		Scene scene = Scene.open(graphics);
		// the mold set down with its runner to the crucible, full of the metal, setting
		SandMoldBlock mold = recipe.block();
		scene.block(mold.defaultBlockState().setValue(SandMoldBlock.FACING, Direction.NORTH), Scene.MACHINE);
		FluidStack metal = recipe.metal().stack(1000);
		float[] h = mold.hollow, r = mold.runner;
		float k = 1 / 16f, in = .05f / 16;
		scene.fluid(metal, Scene.MACHINE, h[0] * k + in, h[1] * k, h[2] * k + in, h[3] * k - in, h[4] * k, h[5] * k - in);
		scene.fluid(metal, Scene.MACHINE, r[0] * k + in, r[1] * k, r[2] * k + in, r[3] * k - in, r[4] * k, h[2] * k - in);
		// the crucible a block up and a block behind, tipped towards us: its lip is over the runner, as in the world
		scene.block(ModBlocks.CRUCIBLE.getDefaultState().setValue(CrucibleBlock.FACING, Direction.SOUTH), 0, Scene.ABOVE,
			-BEHIND);
		scene.part(ModPartialModels.CRUCIBLE_POT, 0, Scene.ABOVE, -BEHIND, TILT, 0, 0);
		double rad = Math.toRadians(TILT);
		float lipY = 1 + .5f + (float) (.3125 * Math.cos(rad) - .5 * Math.sin(rad));
		float lipZ = .5f + (float) Math.max(.3125 * Math.sin(rad) + .5 * Math.cos(rad), .53) - BEHIND;
		scene.fluid(metal, Scene.MACHINE, .5f - STREAM, mold.runnerFloor(), lipZ - STREAM, .5f + STREAM, lipY,
			lipZ + STREAM);
		scene.close();
		Page.bar(graphics, false, Component.translatable("esoterra_core.jei.casting.sets",
			JeiText.seconds(SandMoldItem.COOLING_TICKS)), null, false);
	}

	@Override
	public void getTooltip(ITooltipBuilder tooltip, Display recipe, IRecipeSlotsView slots, double mouseX,
		double mouseY) {
		if (Page.overBar(mouseX, mouseY))
			tooltip.add(Component.translatable("esoterra_core.jei.casting.how"));
	}
}
