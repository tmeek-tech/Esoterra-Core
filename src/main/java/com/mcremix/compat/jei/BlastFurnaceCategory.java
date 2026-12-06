package com.mcremix.compat.jei;

import java.util.ArrayList;
import java.util.List;

import com.mcremix.McRemix;
import com.mcremix.blastfurnace.BlastFurnaceBlockEntity;
import com.mcremix.blastfurnace.BlastFurnaceRecipe;
import com.mcremix.blastfurnace.BlastFurnaceSection;
import com.mcremix.blastfurnace.BlastFurnaceSectionBlock;
import com.mcremix.fluids.Chemical;
import com.mcremix.registry.ModBlastFurnace;
import com.mcremix.registry.ModItems;
import com.mcremix.registry.ModTags;
import com.simibubi.create.foundation.gui.AllGuiTextures;
import com.tterrag.registrate.util.entry.BlockEntry;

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
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.fluids.FluidStack;

/**
 * What a blast furnace smelts (0.53.0): enough of an ore for a whole coke on one stack ring, with that coke and the flux
 * it takes going in, and the pig iron, slag and top gas coming out; the blast it takes on the bar. The furnace is drawn
 * whole, a section on another, by the blocks that draw each layer.
 */
public class BlastFurnaceCategory extends AbstractRecipeCategory<BlastFurnaceRecipe> {
	public static final RecipeType<BlastFurnaceRecipe> TYPE =
		RecipeType.create(McRemix.ID, "blast_furnace", BlastFurnaceRecipe.class);
	/** Where the furnace stands on the page, and how big a block of it is drawn. */
	private static final int FURNACE_X = 74, FURNACE_Y = 6, SCALE = 9;
	/** The stack rings the page's furnace has, and the amounts it shows are for. */
	private static final int RINGS = 1;

	public BlastFurnaceCategory(IGuiHelper gui) {
		super(TYPE, Component.translatable("esoterra_core.jei.blast_furnace"),
			gui.createDrawableItemStack(ModBlastFurnace.HEARTH_ITEM.asStack()), Page.WIDTH, Page.HEIGHT);
	}

	/** How many of the ore the page shows going in: enough for whole cokes, fluxes and slags. */
	static int charged(BlastFurnaceRecipe recipe) {
		return recipe.ores() % 2 == 0 ? 1 : 2;
	}

	/** Ores in that many of it. */
	static int ores(BlastFurnaceRecipe recipe) {
		return charged(recipe) * recipe.ores();
	}

	/** Cokes those ores burn on one ring, a flux and a slag for every two ores. */
	static int cokes(BlastFurnaceRecipe recipe) {
		return Math.max(1, Math.round(ores(recipe) / BlastFurnaceBlockEntity.oresPerCoke(RINGS)));
	}

	/** mB of cold blast, and so of top gas, those ores take on one ring. */
	static int blast(BlastFurnaceRecipe recipe) {
		return Math.round(ores(recipe) * BlastFurnaceBlockEntity.blastPerOre(RINGS));
	}

	@Override
	public void setRecipe(IRecipeLayoutBuilder builder, BlastFurnaceRecipe recipe, IFocusGroup focuses) {
		int charged = charged(recipe), fluxes = ores(recipe) / BlastFurnaceBlockEntity.FLUX_ORES;
		List<ItemStack> ores = new ArrayList<>();
		for (ItemStack stack : recipe.input().getItems())
			ores.add(stack.copyWithCount(charged));
		Page.input(builder, 0, 3).addItemStacks(ores);
		Page.input(builder, 1, 3).addItemStacks(tagged(ModTags.Items.COKE, cokes(recipe)))
			.addRichTooltipCallback((view, tooltip) -> tooltip.add(Component.translatable(
				"esoterra_core.jei.blast_furnace.coke")));
		Page.input(builder, 2, 3).addItemStacks(tagged(ModTags.Items.BLAST_FURNACE_FLUX, fluxes))
			.addRichTooltipCallback((view, tooltip) -> tooltip.add(Component.translatable(
				"esoterra_core.jei.blast_furnace.flux")));

		FluidStack iron = recipe.result();
		iron.setAmount(iron.getAmount() * charged);
		Page.fluid(Page.output(builder, 0, 3, 1), iron);
		Page.output(builder, 1, 3, 1).addItemStack(ModItems.SLAG.asStack(fluxes));
		Page.fluid(Page.output(builder, 2, 3, 1), Chemical.BLAST_FURNACE_GAS.stack(blast(recipe)))
			.addRichTooltipCallback((view, tooltip) -> tooltip.add(Component.translatable(
				"esoterra_core.jei.blast_furnace.gas")));
	}

	private static List<ItemStack> tagged(TagKey<Item> tag, int count) {
		List<ItemStack> out = new ArrayList<>();
		for (var holder : BuiltInRegistries.ITEM.getTagOrEmpty(tag))
			out.add(new ItemStack(holder.value(), count));
		return out;
	}

	@Override
	public void draw(BlastFurnaceRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX,
		double mouseY) {
		Page.arrow(graphics, 3);
		AllGuiTextures.JEI_SHADOW.render(graphics, FURNACE_X - 12, FURNACE_Y + 62);
		drawFurnace(graphics, FURNACE_X, FURNACE_Y, SCALE, RINGS, true);
		Page.bar(graphics, false, Component.translatable("esoterra_core.jei.blast_furnace.blast", blast(recipe)), null,
			false);
	}

	/**
	 * A whole furnace faced towards us, {@code rings} stack rings tall, its top's lowest corner at ({@code x},
	 * {@code y}) on the page and {@code scale} pixels to a block: each layer drawn by the block that draws it in the
	 * world, where it stands.
	 */
	static void drawFurnace(GuiGraphics graphics, int x, int y, int scale, int rings, boolean lit) {
		Direction facing = Direction.SOUTH;
		int height = 3 + rings + 1;
		Scene scene = Scene.open(graphics, x, y);
		layer(scene, ModBlastFurnace.TOP, BlastFurnaceSection.DRAWN, facing, false, rings - 1, height - 1, height,
			scale);
		for (int ring = rings - 1; ring >= 0; ring--)
			layer(scene, ModBlastFurnace.STACK, BlastFurnaceSection.DRAWN, facing, false, ring, 3 + ring, height, scale);
		layer(scene, ModBlastFurnace.BOSH, BlastFurnaceSection.DRAWN, facing, lit, 0, 2, height, scale);
		for (int part : new int[] { BlastFurnaceSection.CORE, BlastFurnaceSection.part(1, 1, 0),
			BlastFurnaceSection.part(0, 1, 1), BlastFurnaceSection.DRAWN })
			layer(scene, ModBlastFurnace.HEARTH, part, facing, lit, 0, 0, height, scale);
		scene.close();
	}

	/** A layer of a section, {@code course} rings up the stack (for the rings, which narrow up it, and the top). */
	private static void layer(Scene scene, BlockEntry<? extends BlastFurnaceSectionBlock> block, int part,
		Direction facing, boolean lit, int course, int foot, int height, int scale) {
		BlockState state = block.getDefaultState().setValue(BlastFurnaceSectionBlock.PART, part)
			.setValue(BlastFurnaceSectionBlock.FACING, facing).setValue(BlastFurnaceSectionBlock.LIT, lit)
			.setValue(BlastFurnaceSectionBlock.COURSE, Math.min(BlastFurnaceSection.MAX_RINGS - 1, course));
		BlockPos at = BlastFurnaceSection.offset(part, facing);
		scene.block(state, at.getX(), height - 1 - foot - at.getY(), at.getZ(), scale);
	}

	@Override
	public void getTooltip(ITooltipBuilder tooltip, BlastFurnaceRecipe recipe, IRecipeSlotsView slots, double mouseX,
		double mouseY) {
		if (!Page.overBar(mouseX, mouseY))
			return;
		tooltip.add(Component.translatable("esoterra_core.jei.blast_furnace.coke"));
		tooltip.add(Component.translatable("esoterra_core.jei.blast_furnace.fan",
			Math.round(BlastFurnaceBlockEntity.AIR_PER_RPM)));
	}
}
