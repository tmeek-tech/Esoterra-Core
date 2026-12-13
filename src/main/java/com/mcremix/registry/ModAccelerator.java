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
import com.mcremix.accelerator.BeamlineBlock;
import com.mcremix.accelerator.BendingMagnetBlock;
import com.mcremix.accelerator.CyclotronBlock;
import com.mcremix.accelerator.CyclotronBlockEntity;
import com.mcremix.accelerator.CyclotronDisplaySource;
import com.mcremix.accelerator.CyclotronLayout;
import com.mcremix.accelerator.CyclotronPartBlock;
import com.mcremix.accelerator.FormedPartBlock;
import com.mcremix.accelerator.FormedPartBlockEntity;
import com.mcremix.accelerator.IonInjectorBlock;
import com.mcremix.accelerator.IonInjectorBlockEntity;
import com.mcremix.accelerator.IonInjectorLayout;
import com.mcremix.accelerator.IonInjectorPartBlock;
import com.mcremix.accelerator.RfCavityBlock;
import com.mcremix.accelerator.RfCavityBlockEntity;
import com.mcremix.accelerator.RfCavityLayout;
import com.mcremix.accelerator.RfCavityPartBlock;
import com.mcremix.accelerator.TargetStationBlock;
import com.mcremix.accelerator.TargetStationBlockEntity;
import com.mcremix.accelerator.TargetStationLayout;
import com.mcremix.accelerator.TargetStationPartBlock;
import com.mcremix.accelerator.TargetWheelItem;
import com.mcremix.accelerator.TurbomolecularPumpBlock;
import com.mcremix.accelerator.TurbomolecularPumpBlockEntity;
import com.mcremix.assembly.BlueprintIcon;
import com.mcremix.client.AtomTrapRenderer;
import com.mcremix.client.CyclotronRenderer;
import com.mcremix.client.IonInjectorRenderer;
import com.mcremix.client.TargetStationRenderer;
import com.mcremix.client.TurbomolecularPumpRenderer;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.api.stress.BlockStressValues;
import com.simibubi.create.content.kinetics.base.OrientedRotatingVisual;
import com.tterrag.registrate.util.entry.BlockEntityEntry;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.entry.ItemEntry;
import com.tterrag.registrate.util.entry.RegistryEntry;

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
 * <li><b>The cyclotron</b> (cards 129, 132, 137; since 0.135.0 cards 143 to 153, built of separate multiblocks): a
 * magnet five across and three tall of industrial iron round sixteen coils, with the dee chamber between its poles
 * ({@link CyclotronLayout}); an RF cavity of copper casing against each side, driven by an RF amplifier
 * ({@link RfCavityLayout}); the ion injector on its top ({@link IonInjectorLayout}); two turbomolecular pumps on its
 * back; and a beamline of pipes, quadrupoles and bending magnets from its front to the target station, where the beam
 * strikes the target wheel and Atom Traps catch what it makes ({@link TargetStationLayout}).</li>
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

	/** A cyclotron on a Display Link: what it makes and how far, or how it stands (card 152's pick). */
	public static final RegistryEntry<CyclotronDisplaySource> CYCLOTRON_STATUS = REGISTRATE
		.displaySource("cyclotron_status", CyclotronDisplaySource::new)
		.register();

	/** Copper wire wound on an iron former: a coil for the light beams' magnet, and the injector's and separator's. */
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

	/** The two hollow copper D's in a vacuum tank: the magnet's middle. */
	public static final BlockEntry<Block> DEE_CHAMBER = machine("dee_chamber");
	/** The valve amplifier that drives an RF cavity, in a cabinet at its foot. */
	public static final BlockEntry<Block> RF_AMPLIFIER = machine("rf_amplifier");
	/** A tungsten filament in a little arc chamber, where the beam's atoms are stripped into ions: the injector's top. */
	public static final BlockEntry<Block> ION_SOURCE = machine("ion_source");
	/** Where the beam strikes the turning target wheel, under a window: a target station's heart. */
	public static final BlockEntry<Block> TARGET_CHAMBER = machine("target_chamber");

	/** A steel tube under vacuum, the beamline's length. */
	public static final BlockEntry<BeamlineBlock> BEAM_PIPE = REGISTRATE
		.block("beam_pipe", p -> new BeamlineBlock(p, false))
		.initialProperties(() -> Blocks.IRON_BLOCK)
		.properties(p -> p.mapColor(MapColor.METAL).sound(SoundType.METAL).strength(2.5f, 6f).noOcclusion()
			.requiresCorrectToolForDrops())
		.addLayer(() -> RenderType::cutoutMipped)
		.simpleItem()
		.register();

	/** Four pole tips round the pipe, painted red, squeezing the beam back into a thin line. */
	public static final BlockEntry<BeamlineBlock> QUADRUPOLE_MAGNET = REGISTRATE
		.block("quadrupole_magnet", p -> new BeamlineBlock(p, true))
		.initialProperties(() -> Blocks.IRON_BLOCK)
		.properties(p -> p.mapColor(MapColor.COLOR_RED).sound(SoundType.NETHERITE_BLOCK).strength(4f, 6f)
			.noOcclusion().requiresCorrectToolForDrops())
		.addLayer(() -> RenderType::cutoutMipped)
		.simpleItem()
		.register();

	/** A dipole painted blue, bending the beam round a corner. */
	public static final BlockEntry<BendingMagnetBlock> BENDING_MAGNET = REGISTRATE
		.block("bending_magnet", BendingMagnetBlock::new)
		.initialProperties(() -> Blocks.IRON_BLOCK)
		.properties(p -> p.mapColor(MapColor.COLOR_BLUE).sound(SoundType.NETHERITE_BLOCK).strength(4f, 6f)
			.noOcclusion().requiresCorrectToolForDrops())
		.addLayer(() -> RenderType::cutoutMipped)
		.simpleItem()
		.register();

	/** Stress a turbomolecular pump puts on its shaft, a unit an RPM. */
	public static final double PUMP_STRESS = 4;

	/** Titanium rotor blades spun on a shaft, pumping the magnet's dee chamber down to a high vacuum. */
	public static final BlockEntry<TurbomolecularPumpBlock> TURBOMOLECULAR_PUMP = REGISTRATE
		.block("turbomolecular_pump", TurbomolecularPumpBlock::new)
		.initialProperties(() -> Blocks.IRON_BLOCK)
		.properties(p -> p.mapColor(MapColor.METAL).sound(SoundType.METAL).strength(3f, 6f).noOcclusion()
			.requiresCorrectToolForDrops())
		.addLayer(() -> RenderType::cutoutMipped)
		// Create's own CStress helpers only accept Create's blocks; addons register straight into the stress registry
		.onRegister(block -> BlockStressValues.IMPACTS.register(block, () -> ModAccelerator.PUMP_STRESS))
		.simpleItem()
		.register();

	public static final BlockEntityEntry<TurbomolecularPumpBlockEntity> TURBOMOLECULAR_PUMP_BE = REGISTRATE
		.blockEntity("turbomolecular_pump", TurbomolecularPumpBlockEntity::new)
		.visual(() -> OrientedRotatingVisual.backHorizontal(AllPartialModels.SHAFT_HALF), false)
		.validBlocks(TURBOMOLECULAR_PUMP)
		.renderer(() -> TurbomolecularPumpRenderer::new)
		.register();

	/** The formed magnet's heart, with its terminals, the cyclotron's controller. */
	public static final BlockEntry<CyclotronBlock> CYCLOTRON = REGISTRATE.block("cyclotron", CyclotronBlock::new)
		.initialProperties(() -> Blocks.IRON_BLOCK)
		.properties(p -> formed(p).lightLevel(s -> s.getValue(CyclotronBlock.LIT) ? 4 : 0))
		.addLayer(() -> RenderType::cutoutMipped)
		.transform(DisplaySource.displaySource(CYCLOTRON_STATUS))
		.register();

	public static final BlockEntry<CyclotronPartBlock> CYCLOTRON_PART = REGISTRATE
		.block("cyclotron_part", CyclotronPartBlock::new)
		.initialProperties(() -> Blocks.IRON_BLOCK)
		.properties(p -> formed(p).lightLevel(FormedPartBlock::light))
		.addLayer(() -> RenderType::cutoutMipped)
		.transform(DisplaySource.displaySource(CYCLOTRON_STATUS))
		.register();

	/** A formed RF cavity's heart, the amplifier, with its terminals. */
	public static final BlockEntry<RfCavityBlock> RF_CAVITY = REGISTRATE.block("rf_cavity", RfCavityBlock::new)
		.initialProperties(() -> Blocks.COPPER_BLOCK)
		.properties(p -> formed(p).lightLevel(s -> s.getValue(RfCavityBlock.LIT) ? 5 : 0))
		.addLayer(() -> RenderType::cutoutMipped)
		.register();

	public static final BlockEntry<RfCavityPartBlock> RF_CAVITY_PART = REGISTRATE
		.block("rf_cavity_part", RfCavityPartBlock::new)
		.initialProperties(() -> Blocks.COPPER_BLOCK)
		.properties(ModAccelerator::formed)
		.addLayer(() -> RenderType::cutoutMipped)
		.register();

	/** A formed ion injector's heart, the ion source on top. */
	public static final BlockEntry<IonInjectorBlock> ION_INJECTOR = REGISTRATE
		.block("ion_injector", IonInjectorBlock::new)
		.initialProperties(() -> Blocks.IRON_BLOCK)
		.properties(p -> formed(p).lightLevel(FormedPartBlock::light))
		.addLayer(() -> RenderType::cutoutMipped)
		.register();

	public static final BlockEntry<IonInjectorPartBlock> ION_INJECTOR_PART = REGISTRATE
		.block("ion_injector_part", IonInjectorPartBlock::new)
		.initialProperties(() -> Blocks.IRON_BLOCK)
		.properties(ModAccelerator::formed)
		.addLayer(() -> RenderType::cutoutMipped)
		.register();

	/** A formed target station's heart, the target chamber. */
	public static final BlockEntry<TargetStationBlock> TARGET_STATION = REGISTRATE
		.block("target_station", TargetStationBlock::new)
		.initialProperties(() -> Blocks.IRON_BLOCK)
		.properties(p -> formed(p).lightLevel(FormedPartBlock::light))
		.addLayer(() -> RenderType::cutoutMipped)
		.register();

	public static final BlockEntry<TargetStationPartBlock> TARGET_STATION_PART = REGISTRATE
		.block("target_station_part", TargetStationPartBlock::new)
		.initialProperties(() -> Blocks.IRON_BLOCK)
		.properties(ModAccelerator::formed)
		.addLayer(() -> RenderType::cutoutMipped)
		.register();

	/** What the cyclotron's multiblocks are shown as in JEI, Ponder and the quests. */
	public static final ItemEntry<BlueprintIcon> CYCLOTRON_ITEM = ModAssembly.icon("cyclotron",
		() -> CyclotronLayout.COPPER, CYCLOTRON);
	/** Named for its coils, where the formed blocks of both kinds are a Cyclotron Magnet. */
	public static final ItemEntry<BlueprintIcon> SUPERCONDUCTING_CYCLOTRON_ITEM = REGISTRATE
		.<BlueprintIcon>item("superconducting_cyclotron", p -> new BlueprintIcon(p, () -> CyclotronLayout.SUPERCONDUCTING, CYCLOTRON) {
			@Override
			public String getDescriptionId() {
				return "item.esoterra_core.superconducting_cyclotron";
			}
		})
		.register();
	public static final ItemEntry<BlueprintIcon> RF_CAVITY_ITEM = ModAssembly.icon("rf_cavity",
		() -> RfCavityLayout.BLUEPRINT, RF_CAVITY);
	public static final ItemEntry<BlueprintIcon> ION_INJECTOR_ITEM = ModAssembly.icon("ion_injector",
		() -> IonInjectorLayout.BLUEPRINT, ION_INJECTOR);
	public static final ItemEntry<BlueprintIcon> TARGET_STATION_ITEM = ModAssembly.icon("target_station",
		() -> TargetStationLayout.BLUEPRINT, TARGET_STATION);

	public static final BlockEntityEntry<CyclotronBlockEntity> CYCLOTRON_BE = REGISTRATE
		.blockEntity("cyclotron", CyclotronBlockEntity::new)
		.validBlocks(CYCLOTRON)
		.renderer(() -> CyclotronRenderer::new)
		.register();

	public static final BlockEntityEntry<RfCavityBlockEntity> RF_CAVITY_BE = REGISTRATE
		.blockEntity("rf_cavity", RfCavityBlockEntity::new)
		.validBlocks(RF_CAVITY)
		.register();

	public static final BlockEntityEntry<IonInjectorBlockEntity> ION_INJECTOR_BE = REGISTRATE
		.blockEntity("ion_injector", IonInjectorBlockEntity::new)
		.validBlocks(ION_INJECTOR)
		.renderer(() -> IonInjectorRenderer::new)
		.register();

	public static final BlockEntityEntry<TargetStationBlockEntity> TARGET_STATION_BE = REGISTRATE
		.blockEntity("target_station", TargetStationBlockEntity::new)
		.validBlocks(TARGET_STATION)
		.renderer(() -> TargetStationRenderer::new)
		.register();

	/** Every formed block but a heart, of each of the cyclotron's multiblocks. */
	public static final BlockEntityEntry<FormedPartBlockEntity> FORMED_PART_BE = REGISTRATE
		.blockEntity("cyclotron_part", FormedPartBlockEntity::new)
		.validBlocks(CYCLOTRON_PART, RF_CAVITY_PART, ION_INJECTOR_PART, TARGET_STATION_PART)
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
