package com.mcremix.compat.jei;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mcremix.McRemix;
import com.mcremix.hardmetals.HeaterWire;
import com.mcremix.heat.HeatLevel;
import com.mcremix.kiln.KilnBlock;
import com.mcremix.kiln.KilnFuels;
import com.mcremix.oven.BeehiveOven;
import com.mcremix.oven.BeehiveOvenBlock;
import com.mcremix.registry.ModBlastFurnace;
import com.mcremix.registry.ModBlocks;
import com.mcremix.registry.ModOven;
import com.mcremix.registry.ModTags;
import com.mcremix.rocket.RocketEngineBlock;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.compat.jei.category.CreateRecipeCategory;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * One page per heat level: the Furnace burning over what heats it that hot from below, the fuels that burn that hot in
 * its firebox, the blocks that heat it that much from below, and (for Hot and Searing) a Bellows fanning the level
 * beneath; on a beehive oven's pages from Hot up, a Hot Blast Stove too (0.142.0), whose hot blast fans its fire a level
 * hotter on up to Blazing.
 */
public class KilnHeatCategory extends AbstractRecipeCategory<KilnHeatCategory.Display> {
	public static final RecipeType<Display> TYPE = RecipeType.create(McRemix.ID, "kiln_heat", Display.class);
	/** The fuel on the left, under its caption; what goes below on the right, the Bellows over it. */
	private static final int FUEL_X = 36, BELOW_X = 142, SLOT_Y = 51, FANNED_Y = 19;
	/** Where the oven's top stands on its pages, and how big a block of it is drawn. */
	private static final int OVEN_X = 74, OVEN_Y = 14, OVEN_SCALE = 13;

	/**
	 * {@code notes} explain the less obvious things under a kiln (lava as its bucket, a burner's state); {@code oven}
	 * pages are the beehive oven's (0.112.0), whose fire goes a level hotter than a Furnace's; {@code hotBlast} says hot
	 * blast piped into its footing fans the level beneath to this one (0.142.0).
	 */
	public record Display(HeatLevel heat, List<ItemStack> fuels, List<ItemStack> below, Map<Item, Component> notes,
		boolean fanned, boolean oven, boolean hotBlast) {

		/** A Furnace's: its own fire, fanned or not, goes no hotter than Hot. */
		static Display of(HeatLevel heat) {
			return of(heat, false);
		}

		/** A beehive oven's: its brickwork comes up to its fire's heat, Searing at most, fanned or not. */
		static Display oven(HeatLevel heat) {
			return of(heat, true);
		}

		private static Display of(HeatLevel heat, boolean oven) {
			HeatLevel cap = oven ? HeatLevel.SEARING : HeatLevel.HOT;
			List<ItemStack> fuels = new ArrayList<>();
			for (Item item : BuiltInRegistries.ITEM) {
				ItemStack stack = new ItemStack(item);
				try {
					if (!KilnFuels.isFuel(stack))
						continue;
					HeatLevel burns = KilnFuels.heatOf(stack);
					if ((burns.isAtLeast(cap) ? cap : burns) == heat)
						fuels.add(stack);
				} catch (RuntimeException e) {
					// another mod's item that cannot answer for a bare stack; leave it out
				}
			}
			Map<Item, Component> notes = new HashMap<>();
			List<ItemStack> below = KilnHeatCategory.below(heat, notes);
			// a Bellows fans a fire a level hotter, up to its cap: from Warm to Hot in a Furnace, Searing in an oven
			boolean fanned = heat.isAtLeast(HeatLevel.HOT) && !heat.isAtLeast(cap.hotter());
			// hot blast fans an oven's fire a level hotter on up to Blazing (0.142.0)
			boolean hotBlast = oven && heat.isAtLeast(HeatLevel.HOT);
			return new Display(heat, fuels, below, notes, fanned, oven, hotBlast);
		}
	}

	/**
	 * What heats a machine as hot as {@code heat} from below it, noting in {@code notes} the less obvious: lava as its
	 * bucket, fire as what lights it, a blaze burner's state, a heater's temperature, a rocket engine only burning.
	 */
	static List<ItemStack> below(HeatLevel heat, Map<Item, Component> notes) {
		List<ItemStack> below = new ArrayList<>();
		TagKey<Block> tag = switch (heat) {
			case WARM -> ModTags.Blocks.HEAT_WARM;
			case HOT -> ModTags.Blocks.HEAT_HOT;
			case SEARING -> ModTags.Blocks.HEAT_SEARING;
			default -> ModTags.Blocks.HEAT_BLAZING;
		};
		for (Holder<Block> holder : BuiltInRegistries.BLOCK.getTagOrEmpty(tag)) {
			Block block = holder.value();
			if (block == Blocks.LAVA)
				add(below, notes, Items.LAVA_BUCKET, "esoterra_core.jei.below.lava");
			else if (block == Blocks.FIRE)
				add(below, notes, Items.FLINT_AND_STEEL, "esoterra_core.jei.below.fire");
			else if (block == Blocks.SOUL_FIRE)
				add(below, notes, Items.SOUL_SOIL, "esoterra_core.jei.below.soul_fire");
			else if (block instanceof RocketEngineBlock && block.asItem() != Items.AIR)
				add(below, notes, block.asItem(), "esoterra_core.jei.below.rocket_engine");
			else if (block.asItem() != Items.AIR)
				add(below, notes, block.asItem(), null);
		}
		// Create's blaze burner, by how well it is fed
		String burner = switch (heat) {
			case WARM -> "esoterra_core.jei.below.hungry_burner";
			case SEARING -> "esoterra_core.jei.below.fed_burner";
			case BLAZING -> "esoterra_core.jei.below.superheated_burner";
			default -> null;
		};
		if (burner != null)
			add(below, notes, AllBlocks.BLAZE_BURNER.asItem(), burner);
		if (heat == HeatLevel.BLAZING)
			add(below, notes, AllItems.BLAZE_CAKE.get(), "esoterra_core.jei.below.superheated_burner");
		// electric heaters count by temperature
		int celsius = switch (heat) {
			case WARM -> 200;
			case HOT -> 400;
			case SEARING -> 600;
			default -> 1200;
		};
		for (Holder<Block> holder : BuiltInRegistries.BLOCK.getTagOrEmpty(ModTags.Blocks.HEAT_ELECTRIC)) {
			Item item = holder.value().asItem();
			// each no hotter than its element holds out at (0.127.0): Power Grid's iron Hot, nichrome Searing
			HeaterWire wire = HeaterWire.of(holder.value().defaultBlockState());
			if (wire != null && !wire.most.isAtLeast(heat))
				continue;
			if (item != Items.AIR) {
				below.add(new ItemStack(item));
				notes.put(item, Component.translatable("esoterra_core.jei.below.electric", celsius));
			}
		}
		return below;
	}

	private static void add(List<ItemStack> list, Map<Item, Component> notes, Item item, String note) {
		list.add(new ItemStack(item));
		if (note != null)
			notes.put(item, Component.translatable(note));
	}

	public KilnHeatCategory(IGuiHelper gui) {
		super(TYPE, Component.translatable("esoterra_core.jei.kiln_heat"),
			gui.createDrawableItemStack(new ItemStack(ModBlocks.BELLOWS.get())), Page.WIDTH, Page.HEIGHT);
	}

	@Override
	public void setRecipe(IRecipeLayoutBuilder builder, Display recipe, IFocusGroup focuses) {
		if (!recipe.fuels().isEmpty()) {
			Component lit = Component.translatable(recipe.oven() ? "esoterra_core.jei.fuel.lit_oven"
				: "esoterra_core.jei.fuel.lit");
			builder.addSlot(RecipeIngredientRole.INPUT, FUEL_X, SLOT_Y)
				.setBackground(CreateRecipeCategory.getRenderedSlot(), -1, -1)
				.addItemStacks(recipe.fuels())
				.addRichTooltipCallback((view, tooltip) -> tooltip.add(lit));
		}
		if (!recipe.below().isEmpty())
			builder.addSlot(RecipeIngredientRole.INPUT, BELOW_X, SLOT_Y)
				.setBackground(CreateRecipeCategory.getRenderedSlot(), -1, -1)
				.addItemStacks(recipe.below())
				.addRichTooltipCallback((view, tooltip) -> view.getDisplayedItemStack()
					.map(stack -> recipe.notes().get(stack.getItem()))
					.ifPresent(tooltip::add));
		if (recipe.fanned() || recipe.hotBlast()) {
			HeatLevel beneath = HeatLevel.byId(recipe.heat().ordinal() - 1);
			Component bellows = Component.translatable("esoterra_core.jei.fanned.note", JeiText.heat(beneath));
			Component hotBlast = Component.translatable("esoterra_core.jei.fanned.hot_blast", JeiText.heat(beneath));
			List<ItemStack> fans = new ArrayList<>();
			if (recipe.fanned())
				fans.add(new ItemStack(ModBlocks.BELLOWS.get()));
			if (recipe.hotBlast())
				fans.add(ModBlastFurnace.STOVE_ITEM.asStack());
			builder.addSlot(RecipeIngredientRole.CATALYST, BELOW_X, FANNED_Y)
				.setBackground(CreateRecipeCategory.getRenderedSlot(), -1, -1)
				.addItemStacks(fans)
				.addRichTooltipCallback((view, tooltip) -> tooltip.add(view.getDisplayedItemStack()
					.filter(stack -> stack.is(ModBlocks.BELLOWS.get().asItem())).isPresent() ? bellows : hotBlast));
		}
	}

	@Override
	public void draw(Display recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
		if (recipe.oven()) {
			drawOven(graphics, recipe.heat());
			Page.bar(graphics, true, Component.translatable("esoterra_core.jei.oven_heat", JeiText.heat(recipe.heat())),
				null, false);
		} else {
			Page.ground(graphics, true);
			Scene scene = Scene.open(graphics);
			scene.block(ModBlocks.KILN.getDefaultState().setValue(KilnBlock.FACING, Direction.SOUTH)
				.setValue(KilnBlock.LIT, true), Scene.MACHINE);
			scene.close();
			Scene.heat(graphics, recipe.heat());
			Page.bar(graphics, true, JeiText.heat(recipe.heat()), null, false);
		}

		if (!recipe.fuels().isEmpty())
			caption(graphics, "esoterra_core.jei.fuel", FUEL_X, SLOT_Y);
		if (!recipe.below().isEmpty())
			caption(graphics, "esoterra_core.jei.below", BELOW_X, SLOT_Y);
		if (recipe.fanned() || recipe.hotBlast())
			caption(graphics, "esoterra_core.jei.fanned", BELOW_X, FANNED_Y);
	}

	/** The whole oven, lit and glowing as hot as the page is, its door toward us, standing in the middle of the page. */
	private static void drawOven(GuiGraphics graphics, HeatLevel heat) {
		Direction facing = Direction.SOUTH;
		Scene scene = Scene.open(graphics, OVEN_X, OVEN_Y);
		for (int part = 0; part < BeehiveOven.PARTS; part++) {
			BlockPos at = BeehiveOven.offset(part, facing);
			BlockState state = ModOven.OVEN.get().partState(part, facing)
				.setValue(BeehiveOvenBlock.HEAT, heat.ordinal()).setValue(BeehiveOvenBlock.LIT, true);
			scene.block(state, at.getX(), BeehiveOven.HEIGHT - 1 - at.getY(), at.getZ(), OVEN_SCALE);
		}
		scene.close();
	}

	/** A word over the slot at ({@code x}, {@code y}). */
	private static void caption(GuiGraphics graphics, String key, int x, int y) {
		Font font = Minecraft.getInstance().font;
		Component text = Component.translatable(key);
		graphics.drawString(font, text, x + 8 - font.width(text) / 2, y - 11, JeiText.GREY, false);
	}
}
