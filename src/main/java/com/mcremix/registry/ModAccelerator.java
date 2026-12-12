package com.mcremix.registry;

import static com.mcremix.McRemix.REGISTRATE;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.mcremix.accelerator.AtomTrapBlock;
import com.mcremix.accelerator.AtomTrapBlockEntity;
import com.mcremix.accelerator.AtomTrapItem;
import com.mcremix.accelerator.AtomTraps;
import com.mcremix.accelerator.CyclotronBlock;
import com.mcremix.accelerator.CyclotronBlockEntity;
import com.mcremix.accelerator.CyclotronLayout;
import com.mcremix.accelerator.CyclotronPartBlock;
import com.mcremix.accelerator.CyclotronPartBlockEntity;
import com.mcremix.accelerator.TargetWheelItem;
import com.mcremix.assembly.BlueprintIcon;
import com.mcremix.client.AtomTrapRenderer;
import com.mcremix.client.CyclotronRenderer;
import com.tterrag.registrate.util.entry.BlockEntityEntry;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.entry.ItemEntry;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/**
 * The accelerator (0.134.0, the element goal's eleventh and last stage), on the picks of cards 129 to 142: the
 * elements no ore, salt, air or pile gives, made a few atoms at a time.
 * <ul>
 * <li><b>The cyclotron</b> (cards 129, 132, 137, 138): a 5x5x3 magnet of industrial iron round sixteen coils, with the
 * dee chamber between its poles, sealed under vacuum when made, the RF resonator that drives the dees, the ion source
 * that feeds them and the target chamber the beam hits, formed into one machine ({@link CyclotronLayout}).</li>
 * <li><b>Its coils</b> (cards 130, 131): copper coils, wound from copper wire on iron, bend the light beams, helium to
 * oxygen; the heavy ones, calcium to zinc, need superconducting coils of niobium-titanium wire in a cryostat, kept
 * cold by liquid helium, squeezed and liquefied as hydrogen is but chilled with liquid hydrogen.</li>
 * <li><b>Targets</b> (card 136): titanium wheels with an element deposited round their rims, worn bare in about six
 * hours of beam.</li>
 * <li><b>The Atom Trap</b> (cards 139, 140): a sealed glass cell with gold-plated ring electrodes, two samarium-cobalt
 * magnets and an etched die, holding one atom for good; one for each of the twenty elements a cyclotron makes, in its
 * element's tag, drawn with its atom moving.</li>
 * </ul>
 * Models, textures, recipes, tags and text come from tools/gen_accelerator.py and tools/art_accelerator.py.
 */
public class ModAccelerator {
	// ------------------------------------------------------------------------------------------------ niobium-titanium

	/** Niobium and titanium pressed together into a bar, to be melted into one in the Arc Furnace. */
	public static final ItemEntry<Item> NIOBIUM_TITANIUM_BILLET = item("niobium_titanium_billet");
	/** Niobium-titanium, half and half: soft enough to draw into wire, and superconducting below 9 K. */
	public static final ItemEntry<Item> NIOBIUM_TITANIUM_INGOT = item("niobium_titanium_ingot");
	/** Niobium-titanium filaments drawn fine in a copper matrix, which carries the current if they ever warm. */
	public static final ItemEntry<Item> NIOBIUM_TITANIUM_WIRE = item("niobium_titanium_wire");

	// ------------------------------------------------------------------------------------------------ the cyclotron

	/** Copper wire wound on an iron former: a coil for the light beams, drawing 6 kW while it runs. */
	public static final BlockEntry<Block> COPPER_MAGNET_COIL = REGISTRATE.block("copper_magnet_coil", Block::new)
		.initialProperties(() -> Blocks.COPPER_BLOCK)
		.properties(p -> p.mapColor(MapColor.COLOR_ORANGE).sound(SoundType.COPPER).strength(3f, 6f)
			.requiresCorrectToolForDrops())
		.simpleItem()
		.register();

	/** Niobium-titanium wound in a steel cryostat: bends any beam, drawing nothing, while liquid helium keeps it cold. */
	public static final BlockEntry<Block> SUPERCONDUCTING_MAGNET_COIL = REGISTRATE
		.block("superconducting_magnet_coil", Block::new)
		.initialProperties(() -> Blocks.IRON_BLOCK)
		.properties(p -> p.mapColor(MapColor.METAL).sound(SoundType.NETHERITE_BLOCK).strength(4f, 6f)
			.requiresCorrectToolForDrops())
		.simpleItem()
		.register();

	/** The two hollow copper D's in a vacuum tank, sealed when made (card 138's pick). */
	public static final BlockEntry<Block> DEE_CHAMBER = machine("dee_chamber");
	/** The radio-frequency oscillator that drives the dees, its tank tuned to the beam. */
	public static final BlockEntry<Block> RF_RESONATOR = machine("rf_resonator");
	/** A tungsten filament in a little arc chamber, where the beam's atoms are stripped into ions. */
	public static final BlockEntry<Block> ION_SOURCE = machine("ion_source");
	/** Where the beam comes out of the dees onto the target wheel, with a window and the trap port. */
	public static final BlockEntry<Block> TARGET_CHAMBER = machine("target_chamber");

	/** The formed cyclotron's core: the RF resonator, with the terminals. */
	public static final BlockEntry<CyclotronBlock> CYCLOTRON = REGISTRATE.block("cyclotron", CyclotronBlock::new)
		.initialProperties(() -> Blocks.IRON_BLOCK)
		.properties(ModAccelerator::formed)
		.addLayer(() -> RenderType::cutoutMipped)
		.register();

	public static final BlockEntry<CyclotronPartBlock> CYCLOTRON_PART = REGISTRATE
		.block("cyclotron_part", CyclotronPartBlock::new)
		.initialProperties(() -> Blocks.IRON_BLOCK)
		.properties(p -> formed(p).lightLevel(CyclotronPartBlock::light))
		.addLayer(() -> RenderType::cutoutMipped)
		.register();

	/** What the two kinds of cyclotron are shown as in JEI, Ponder and the quests. */
	public static final ItemEntry<BlueprintIcon> CYCLOTRON_ITEM = ModAssembly.icon("cyclotron",
		() -> CyclotronLayout.COPPER, CYCLOTRON);
	/** Named for its coils, where the formed blocks of both kinds are a Cyclotron. */
	public static final ItemEntry<BlueprintIcon> SUPERCONDUCTING_CYCLOTRON_ITEM = REGISTRATE
		.<BlueprintIcon>item("superconducting_cyclotron", p -> new BlueprintIcon(p, () -> CyclotronLayout.SUPERCONDUCTING, CYCLOTRON) {
			@Override
			public String getDescriptionId() {
				return "item.esoterra_core.superconducting_cyclotron";
			}
		})
		.register();

	public static final BlockEntityEntry<CyclotronBlockEntity> CYCLOTRON_BE = REGISTRATE
		.blockEntity("cyclotron", CyclotronBlockEntity::new)
		.validBlocks(CYCLOTRON)
		.renderer(() -> CyclotronRenderer::new)
		.register();

	public static final BlockEntityEntry<CyclotronPartBlockEntity> CYCLOTRON_PART_BE = REGISTRATE
		.blockEntity("cyclotron_part", CyclotronPartBlockEntity::new)
		.validBlocks(CYCLOTRON_PART)
		.register();

	// ------------------------------------------------------------------------------------------------ targets

	/** A bare titanium wheel, to be coated: the target chamber turns it under the beam. */
	public static final ItemEntry<TargetWheelItem> TARGET_WHEEL = REGISTRATE
		.item("target_wheel", p -> new TargetWheelItem(p, null))
		.properties(p -> p.stacksTo(16))
		.register();

	/** The elements a wheel is coated with, lightest first: every target of the design's table. */
	public static final List<String> TARGETS = List.of("gold", "lead", "bismuth", "plutonium", "americium", "curium",
		"berkelium", "californium", "einsteinium");

	/** A wheel coated with each, worn a point a minute of beam. */
	public static final Map<String, ItemEntry<TargetWheelItem>> WHEELS;

	static {
		Map<String, ItemEntry<TargetWheelItem>> wheels = new LinkedHashMap<>();
		for (String element : TARGETS)
			wheels.put(element, REGISTRATE.item(element + "_target_wheel", p -> new TargetWheelItem(p, element))
				.properties(p -> p.durability(360))
				.register());
		WHEELS = Collections.unmodifiableMap(wheels);
	}

	// ------------------------------------------------------------------------------------------------ the atom trap

	/** Two gold-plated copper rings, the trap's electrodes. */
	public static final ItemEntry<Item> RING_ELECTRODE = item("ring_electrode");
	/** A disc sawn from a samarium-cobalt magnet, one above the trap and one below. */
	public static final ItemEntry<Item> SAMARIUM_COBALT_DISC = item("samarium_cobalt_disc");

	/** The trap, empty, as its block's item. */
	public static final BlockEntry<AtomTrapBlock> ATOM_TRAP = REGISTRATE.block("atom_trap", AtomTrapBlock::new)
		.initialProperties(() -> Blocks.LANTERN)
		.properties(p -> p.mapColor(MapColor.METAL).sound(SoundType.LANTERN).strength(1.5f, 3f).noOcclusion()
			.lightLevel(AtomTrapBlock::light))
		.addLayer(() -> RenderType::cutout)
		.item()
		.properties(p -> p.stacksTo(16))
		.build()
		.register();

	public static final BlockEntityEntry<AtomTrapBlockEntity> ATOM_TRAP_BE = REGISTRATE
		.blockEntity("atom_trap", AtomTrapBlockEntity::new)
		.validBlocks(ATOM_TRAP)
		.renderer(() -> AtomTrapRenderer::new)
		.register();

	/** A trap holding an atom of each element a cyclotron makes. */
	public static final Map<String, ItemEntry<AtomTrapItem>> TRAPS;

	static {
		Map<String, ItemEntry<AtomTrapItem>> traps = new LinkedHashMap<>();
		for (String element : AtomTraps.ELEMENTS)
			traps.put(element, REGISTRATE
				.item(element + "_atom_trap", p -> new AtomTrapItem(ATOM_TRAP.get(), p, element))
				.properties(p -> p.stacksTo(16).rarity(Rarity.RARE))
				.register());
		TRAPS = Collections.unmodifiableMap(traps);
	}

	private static Block.Properties formed(Block.Properties p) {
		return p.mapColor(MapColor.METAL).sound(SoundType.NETHERITE_BLOCK).strength(5f, 6f).noOcclusion()
			.requiresCorrectToolForDrops().pushReaction(PushReaction.BLOCK).isSuffocating((s, l, pos) -> false)
			.isViewBlocking((s, l, pos) -> false);
	}

	private static BlockEntry<Block> machine(String id) {
		return REGISTRATE.block(id, Block::new)
			.initialProperties(() -> Blocks.IRON_BLOCK)
			.properties(p -> p.mapColor(MapColor.METAL).sound(SoundType.NETHERITE_BLOCK).strength(4f, 6f)
				.requiresCorrectToolForDrops())
			.simpleItem()
			.register();
	}

	private static ItemEntry<Item> item(String id) {
		return REGISTRATE.item(id, Item::new).register();
	}

	/** Loads the class, so that its entries are registered in this order. */
	public static void register() {
	}
}
