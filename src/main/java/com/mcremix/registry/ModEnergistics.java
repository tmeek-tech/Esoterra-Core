package com.mcremix.registry;

import static com.mcremix.McRemix.REGISTRATE;

import com.mcremix.energistics.EnergyAcceptorBlock;
import com.mcremix.energistics.EnergyAcceptorBlockEntity;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyItem;
import com.tterrag.registrate.util.entry.BlockEntityEntry;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.entry.ItemEntry;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;

/**
 * What this mod adds for Applied Energistics (0.166.0; Taran, 2026-12-29: "Make the presses photo masks instead, remove
 * the inscriber, and make the processors crafted using different semiconductor materials. Change the energy accepter so
 * that it takes power from Power Grid"). Registered only in a game that has that mod
 * ({@link com.mcremix.energistics.Energistics#there()}), as nothing here is any use without it.
 * <ul>
 * <li>Three <b>photomasks</b>, where its presses were: they fall out of the meteorites on the moon, and a Deployer holds
 * one over each wafer.</li>
 * <li>Three <b>semiconductors</b> for its three processors, each worked as the real one is: silicon for logic, wired up out
 * of an etched wafer; gallium arsenide for calculation, grown under boron oxide and wired in gold; silicon carbide for
 * engineering, grown out of a carbon crucible and etched with fluorine.</li>
 * <li>The <b>Energy Acceptor</b> ({@link EnergyAcceptorBlock}), with posts for Power Grid's wires.</li>
 * </ul>
 * Models, textures, recipes, tags and text come from tools/gen_energistics.py and tools/art_energistics.py.
 */
public class ModEnergistics {
	// ---------------------------------------------------------------------------------------------- photomasks

	/** The last layer of a logic chip, the wires between its transistors, in chromium on quartz glass. */
	public static final ItemEntry<Item> LOGIC_PHOTOMASK = few("logic_photomask");
	/** A calculation chip's gates, in chromium on quartz glass. */
	public static final ItemEntry<Item> CALCULATION_PHOTOMASK = few("calculation_photomask");
	/** An engineering chip's trenches, in chromium on quartz glass. */
	public static final ItemEntry<Item> ENGINEERING_PHOTOMASK = few("engineering_photomask");

	// ---------------------------------------------------------------------------------------------- silicon, for logic

	public static final ItemEntry<SequencedAssemblyItem> INCOMPLETE_LOGIC_WAFER = part("incomplete_logic_wafer");
	/** An etched wafer with its transistors wired to one another in aluminium. */
	public static final ItemEntry<Item> LOGIC_WAFER = item("logic_wafer");
	public static final ItemEntry<Item> LOGIC_DIE = item("logic_die");

	// ---------------------------------------------------------------------------------------------- gallium arsenide

	/** A single crystal of gallium arsenide, drawn up through the boron oxide that keeps the arsenic in the melt. */
	public static final ItemEntry<Item> GALLIUM_ARSENIDE_BOULE = few("gallium_arsenide_boule");
	public static final ItemEntry<Item> SAWN_GALLIUM_ARSENIDE_WAFER = item("sawn_gallium_arsenide_wafer");
	public static final ItemEntry<SequencedAssemblyItem> INCOMPLETE_CALCULATION_WAFER =
		part("incomplete_calculation_wafer");
	/** Gallium arsenide with gold gates left on it where the resist was not. */
	public static final ItemEntry<Item> CALCULATION_WAFER = item("calculation_wafer");
	public static final ItemEntry<Item> CALCULATION_DIE = item("calculation_die");

	// ---------------------------------------------------------------------------------------------- silicon carbide

	/** A single crystal of silicon carbide, its silicon out of the melt and its carbon out of the crucible. */
	public static final ItemEntry<Item> SILICON_CARBIDE_BOULE = few("silicon_carbide_boule");
	public static final ItemEntry<Item> SAWN_SILICON_CARBIDE_WAFER = item("sawn_silicon_carbide_wafer");
	public static final ItemEntry<SequencedAssemblyItem> INCOMPLETE_ENGINEERING_WAFER =
		part("incomplete_engineering_wafer");
	/** Silicon carbide with its trenches burnt into it by fluorine. */
	public static final ItemEntry<Item> ENGINEERING_WAFER = item("engineering_wafer");
	public static final ItemEntry<Item> ENGINEERING_DIE = item("engineering_die");

	// ---------------------------------------------------------------------------------------------- processors

	/** A processor whose case is still open: the die, its gold wires and the quartz that keeps its time. */
	public static final ItemEntry<SequencedAssemblyItem> INCOMPLETE_LOGIC_PROCESSOR = part("incomplete_logic_processor");
	public static final ItemEntry<SequencedAssemblyItem> INCOMPLETE_CALCULATION_PROCESSOR =
		part("incomplete_calculation_processor");
	public static final ItemEntry<SequencedAssemblyItem> INCOMPLETE_ENGINEERING_PROCESSOR =
		part("incomplete_engineering_processor");

	// ---------------------------------------------------------------------------------------------- the Energy Acceptor

	public static final BlockEntry<EnergyAcceptorBlock> ENERGY_ACCEPTOR = REGISTRATE
		.block("energy_acceptor", EnergyAcceptorBlock::new)
		.initialProperties(() -> Blocks.IRON_BLOCK)
		.properties(p -> p.mapColor(MapColor.COLOR_LIGHT_GRAY).sound(SoundType.METAL).strength(2.5f, 6f).noOcclusion()
			.requiresCorrectToolForDrops().lightLevel(state -> state.getValue(EnergyAcceptorBlock.LIT) ? 5 : 0))
		.addLayer(() -> RenderType::cutout)
		.simpleItem()
		.register();

	public static final BlockEntityEntry<EnergyAcceptorBlockEntity> ENERGY_ACCEPTOR_BE = REGISTRATE
		.blockEntity("energy_acceptor", EnergyAcceptorBlockEntity::new)
		.validBlocks(ENERGY_ACCEPTOR)
		.register();

	private static ItemEntry<Item> item(String id) {
		return REGISTRATE.item(id, Item::new).register();
	}

	/** A mask or a boule, which stack no higher than silicon's do. */
	private static ItemEntry<Item> few(String id) {
		return REGISTRATE.item(id, Item::new).properties(p -> p.stacksTo(16)).register();
	}

	/** What goes down an assembly line half made. */
	private static ItemEntry<SequencedAssemblyItem> part(String id) {
		return REGISTRATE.item(id, SequencedAssemblyItem::new).register();
	}

	/** Loads the class, so that its entries are registered in this order. */
	public static void register() {
	}
}
