package com.mcremix.registry;

import static com.mcremix.McRemix.REGISTRATE;

import java.util.EnumMap;
import java.util.Map;

import javax.annotation.Nullable;

import com.mcremix.ores.HiddenOreBlock;
import com.mcremix.ores.Host;
import com.mcremix.ores.Mineral;
import com.mcremix.ores.OreBlock;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.entry.ItemEntry;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/**
 * Realistic ores (Taran's ask and cards, 2026-11-27): an ore block for every mineral in every rock it occurs in, the
 * rocks that are ores of their own (bauxite and rock salt), the minerals they
 * drop and what roasting makes of the sulfides. There are no signs and no pan (Taran's card: no hints): ore bodies are
 * found in caves and by digging. Where they go is {@link com.mcremix.ores.OreBodies}; models, textures, loot, tags,
 * recipes and text come from tools/gen_ores.py. Since 0.44.0 coal, lapis and diamonds are real ores too (Taran's answer
 * on which minerals), and kimberlite, the rock diamonds come up in, is a rock of this mod's own. Since 0.169.0 an ore
 * gives its own mineral and no other, and the minerals that used to turn up beside one have ores of their own; their
 * items are registered with what they are made into ({@link ModSilicon}, {@link ModEarths} and the rest).
 */
public class ModOres {
	private static final Map<Mineral, Map<Host, BlockEntry<? extends Block>>> ORES = new EnumMap<>(Mineral.class);

	static {
		for (Mineral mineral : Mineral.values()) {
			Map<Host, BlockEntry<? extends Block>> byHost = new EnumMap<>(Host.class);
			for (Host host : mineral.hosts)
				byHost.put(host, oreBlock(mineral, host));
			ORES.put(mineral, byHost);
		}
	}

	/**
	 * One mineral's ore in one rock: the rock's own look and feel, a little harder, and a pickaxe (or shovel) to mine.
	 * Coal, lapis, diamond and nether quartz ores give experience when mined for their mineral, as vanilla's do.
	 */
	private static BlockEntry<? extends Block> oreBlock(Mineral mineral, Host host) {
		if (mineral.hidden())
			return hiddenOre(mineral, host);
		UniformInt xp = mineral.xpMax() > 0 ? UniformInt.of(mineral.xpMin(), mineral.xpMax()) : null;
		return REGISTRATE.block(mineral.blockId(host), p -> block(mineral, host, p, xp))
			.initialProperties(host.like::get)
			.properties(p -> {
				if (host.mapColor != null)
					p = p.mapColor(host.mapColor);
				float rock = host.like.get().defaultBlockState().getDestroySpeed(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
				float hardness = rock + (host.soft ? 0.5f : 1.5f);
				return p.strength(hardness, host.soft ? hardness : 3f).requiresCorrectToolForDrops();
			})
			.simpleItem()
			.register();
	}

	/** The block itself: with a lean look for the edges of a patch in the open air, where its mineral can lie in one. */
	private static Block block(Mineral mineral, Host host, BlockBehaviour.Properties p, @Nullable UniformInt xp) {
		if (host.pillar())
			return mineral.outcrops() ? new OreBlock.Pillar(p) : new RotatedPillarBlock(p);
		if (xp != null)
			return mineral.outcrops() ? new OreBlock.Gem(p, xp) : new DropExperienceBlock(p, xp);
		return mineral.outcrops() ? new OreBlock(p) : new Block(p);
	}

	/**
	 * An ore that passes for its rock ({@link HiddenOreBlock}, 0.158.0): exactly as hard, or how long it took to dig would
	 * give it away. Create builds its stones on vanilla's, softer.
	 */
	private static BlockEntry<HiddenOreBlock> hiddenOre(Mineral mineral, Host host) {
		return REGISTRATE.block(mineral.blockId(host), p -> new HiddenOreBlock(p, mineral, host))
			.initialProperties(host.like::get)
			.properties(p -> (host.mapColor == null ? p : p.mapColor(host.mapColor).destroyTime(CREATE_STONE_HARDNESS))
				.requiresCorrectToolForDrops())
			.simpleItem()
			.register();
	}

	/** How hard Create's limestone, asurine and veridium are to dig (its AllPaletteStoneTypes). */
	private static final float CREATE_STONE_HARDNESS = 1.25f;

	/**
	 * Aluminium's ore: red-brown laterite full of round grains, a blanket just under the ground of the tropics. Its lean
	 * look (0.163.0) is earth with a few of the grains in it, where the blanket gives out in a bank.
	 */
	public static final BlockEntry<OreBlock> BAUXITE_ORE = REGISTRATE.block("bauxite_ore", OreBlock::new)
		.initialProperties(() -> Blocks.TERRACOTTA)
		.properties(p -> p.mapColor(MapColor.TERRACOTTA_RED).strength(1.5f, 3f).requiresCorrectToolForDrops())
		.simpleItem()
		.register();

	/** Halite in thick beds under deserts and badlands, left by seas that dried up: mined, it breaks into salt. */
	public static final BlockEntry<Block> ROCK_SALT = REGISTRATE.block("rock_salt", Block::new)
		.initialProperties(() -> Blocks.CALCITE)
		.properties(p -> p.mapColor(MapColor.TERRACOTTA_WHITE).strength(1.2f, 2f).requiresCorrectToolForDrops())
		.simpleItem()
		.register();

	/**
	 * Kimberlite, the dark blue-grey rock diamonds come up in, risen in pipes from the bottom of the world: stone to mine,
	 * and crushed it gives up the odd diamond.
	 */
	public static final BlockEntry<Block> KIMBERLITE = REGISTRATE.block("kimberlite", Block::new)
		.initialProperties(() -> Blocks.STONE)
		.properties(p -> p.mapColor(MapColor.TERRACOTTA_CYAN))
		.simpleItem()
		.register();

	/**
	 * Pegmatite (0.128.0), the coarsest granite, in steep dikes through the rock: pale feldspar and grey quartz in
	 * crystals as big as a fist, flecked with mica. Spodumene, lepidolite and pollucite grow in it, and polished it is a
	 * building stone, as granite is ({@link ModPegmatites}).
	 */
	public static final BlockEntry<Block> PEGMATITE = REGISTRATE.block("pegmatite", Block::new)
		.initialProperties(() -> Blocks.GRANITE)
		.properties(p -> p.mapColor(MapColor.TERRACOTTA_WHITE))
		.simpleItem()
		.register();

	/**
	 * A cluster of celestine's crystals (0.169.0), pale blue, on the wall, floor or roof of the hollows in limestone they
	 * grow in ({@link com.mcremix.ores.CelestineCrystals}): it breaks into celestine, and chimes as amethyst's does.
	 */
	public static final BlockEntry<AmethystClusterBlock> CELESTINE_CLUSTER = REGISTRATE
		.block("celestine_cluster", p -> new AmethystClusterBlock(7, 3, p))
		.properties(p -> p.mapColor(MapColor.COLOR_LIGHT_BLUE).sound(SoundType.AMETHYST_CLUSTER).strength(1.5f)
			.forceSolidOn().noOcclusion().pushReaction(PushReaction.DESTROY))
		.addLayer(() -> RenderType::cutout)
		.simpleItem()
		.register();

	// ---------------------------------------------------------------------------------------------- the minerals

	/** Rusty nodules of limonite dug out of swamp mud: the first iron, fired into a bloom as raw iron is. */
	public static final ItemEntry<Item> BOG_IRON = mineral("bog_iron");
	/** Iron's main ore, red and steel-grey: fired into a bloom. */
	public static final ItemEntry<Item> HEMATITE = mineral("hematite");
	/** Black and magnetic: fired into a bloom, or sorted by an electromagnet for more iron. */
	public static final ItemEntry<Item> MAGNETITE = mineral("magnetite");
	/** Green copper carbonate from near the surface: fired Hot into copper, as raw copper was. */
	public static final ItemEntry<Item> MALACHITE = mineral("malachite");
	/** Brassy copper-iron sulfide: roasted Hot into copper matte, giving off sulfur dioxide. */
	public static final ItemEntry<Item> CHALCOPYRITE = mineral("chalcopyrite");
	/** What roasting leaves of chalcopyrite: fired Searing into copper. */
	public static final ItemEntry<Item> COPPER_MATTE = mineral("copper_matte");
	/** Copper as the ground made it, in sheets through basalt: it only needs melting. */
	public static final ItemEntry<Item> NATIVE_COPPER = mineral("native_copper");
	/** Zinc blende, resinous and brown: roasted Hot into zinc calcine, giving off sulfur dioxide. */
	public static final ItemEntry<Item> SPHALERITE = mineral("sphalerite");
	/** Roasted sphalerite, zinc oxide: fired Searing, the fire's carbon takes its oxygen and leaves zinc. */
	public static final ItemEntry<Item> ZINC_CALCINE = mineral("zinc_calcine");
	/** Milky quartz with gold in it: crushed for its gold, or fired Hot. */
	public static final ItemEntry<Item> GOLD_QUARTZ = mineral("gold_quartz");
	/** Black iron-titanium oxide: crushed, it is black sand. */
	public static final ItemEntry<Item> ILMENITE = mineral("ilmenite");
	/** Fool's gold: brassy cubes of iron sulfide, roasted Hot into hematite and sulfur dioxide. */
	public static final ItemEntry<Item> PYRITE = mineral("pyrite");
	/** Tin's ore (0.45.0), tin dioxide, heavy and dark brown: fired Hot, the fire's carbon takes its oxygen. */
	public static final ItemEntry<Item> CASSITERITE = mineral("cassiterite");
	/** Lead's ore (0.45.0), lead sulfide in grey cubes: roasted Hot into litharge, giving off sulfur dioxide. */
	public static final ItemEntry<Item> GALENA = mineral("galena");
	/** Roasted galena, lead oxide: fired Hot into lead. */
	public static final ItemEntry<Item> LITHARGE = mineral("litharge");
	/** The moon's own titanium ore (0.54.0). */
	public static final ItemEntry<Item> ARMALCOLITE = mineral("armalcolite");

	private static ItemEntry<Item> mineral(String id) {
		return REGISTRATE.item(id, Item::new).register();
	}

	/** The ore block of a mineral in a rock, or null where the mineral does not occur in that rock. */
	public static Block ore(Mineral mineral, Host host) {
		BlockEntry<? extends Block> entry = ORES.get(mineral).get(host);
		return entry == null ? null : entry.get();
	}

	public static void register() {
	}
}
