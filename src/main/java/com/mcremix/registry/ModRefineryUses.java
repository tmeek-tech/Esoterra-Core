package com.mcremix.registry;

import static com.mcremix.McRemix.REGISTRATE;

import org.patryk3211.powergrid.circuits.components.Component;
import org.patryk3211.powergrid.circuits.components.ComponentRegistry;

import com.mcremix.McRemix;
import com.mcremix.flow.FlowCellBlock;
import com.mcremix.flow.FlowCellBlockEntity;
import com.mcremix.germanium.GermaniumTransistorComponent;
import com.tterrag.registrate.util.entry.BlockEntityEntry;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.entry.ItemEntry;

import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/**
 * What stage 4's elements are for (0.125.0, card 40's pick; design/periodic-table.md, card 6's table of uses): the
 * vanadium flow battery and the germanium transistor.
 * <ul>
 * <li>The <b>Flow Cell</b> (card 41): a stack of cells between two tanks of vanadium electrolyte, the charge the
 * electrolyte's, 120 Wh a bucket on each side (card 42), its windows showing how charged it is (card 43).</li>
 * <li><b>Germanium transistors</b> (card 44), made as the first ones were: germanium pulled into a crystal at Hot out of
 * a carbon crucible under hydrogen, doped N with antimony or P with gallium, sawn into dies; indium dotted onto an N
 * die, or lead and antimony onto a P die, and fired Hot alloys into the die, making a PNP or an NPN junction; a junction
 * canned on its legs is the transistor. On a circuit board it switches on at 0.3 V and burns out at 90 C (card 45,
 * {@link GermaniumTransistorComponent}).</li>
 * </ul>
 * Models, textures, recipes, tags and text come from tools/gen_refinery_uses.py and tools/art_refinery_uses.py.
 */
public class ModRefineryUses {
	// ------------------------------------------------------------------------------------------------ flow battery

	public static final BlockEntry<FlowCellBlock> FLOW_CELL = REGISTRATE
		.block("flow_cell", FlowCellBlock::new)
		.initialProperties(() -> Blocks.IRON_BLOCK)
		.properties(p -> p.mapColor(MapColor.COLOR_GRAY).sound(SoundType.NETHERITE_BLOCK).requiresCorrectToolForDrops()
			.strength(3f, 6f).noOcclusion())
		.simpleItem()
		.register();

	public static final BlockEntityEntry<FlowCellBlockEntity> FLOW_CELL_BE = REGISTRATE
		.blockEntity("flow_cell", FlowCellBlockEntity::new)
		.validBlocks(FLOW_CELL)
		.register();

	// ------------------------------------------------------------------------------------------------ germanium

	/** An unbaked carbon electrode pressed into a pot while still soft: fired Hot, it bakes into a carbon crucible. */
	public static final ItemEntry<Item> UNBAKED_CARBON_CRUCIBLE = item("unbaked_carbon_crucible");
	/** A pot of baked carbon: molten germanium does not wet it or take anything from it, where quartz would crack. */
	public static final ItemEntry<Item> CARBON_CRUCIBLE = item("carbon_crucible");
	/** A single crystal of germanium with a little antimony in it: N-type. */
	public static final ItemEntry<Item> N_TYPE_GERMANIUM_BOULE = item("n_type_germanium_boule");
	/** A single crystal of germanium with a little gallium in it: P-type. */
	public static final ItemEntry<Item> P_TYPE_GERMANIUM_BOULE = item("p_type_germanium_boule");
	/** A chip sawn out of an N-type germanium crystal, a few millimetres across: a PNP transistor's base. */
	public static final ItemEntry<Item> N_TYPE_GERMANIUM_DIE = item("n_type_germanium_die");
	/** A chip sawn out of a P-type germanium crystal: an NPN transistor's base. */
	public static final ItemEntry<Item> P_TYPE_GERMANIUM_DIE = item("p_type_germanium_die");
	/** An N-type die with a bead of indium on each face, still to be fired. */
	public static final ItemEntry<Item> INDIUM_DOTTED_GERMANIUM_DIE = item("indium_dotted_germanium_die");
	/** A P-type die with a bead of lead and antimony on each face, still to be fired. */
	public static final ItemEntry<Item> LEAD_ANTIMONY_DOTTED_GERMANIUM_DIE = item("lead_antimony_dotted_germanium_die");
	/** Fired, the indium has dissolved a little germanium on each face and frozen out of it P-type: P, N, P. */
	public static final ItemEntry<Item> PNP_GERMANIUM_JUNCTION = item("pnp_germanium_junction");
	/** Fired, the antimony in the lead has made each face N-type: N, P, N. */
	public static final ItemEntry<Item> NPN_GERMANIUM_JUNCTION = item("npn_germanium_junction");
	/** An NPN junction on its three legs, sealed in a metal can: Power Grid takes it as a part for its boards. */
	public static final ItemEntry<Item> GERMANIUM_NPN_TRANSISTOR = item("germanium_npn_transistor");
	/** A PNP junction on its three legs, sealed in a metal can. */
	public static final ItemEntry<Item> GERMANIUM_PNP_TRANSISTOR = item("germanium_pnp_transistor");

	/** The parts as Power Grid's circuit boards have them; which item is which part is data (powergrid/component_items). */
	public static final DeferredRegister<Component> COMPONENTS =
		DeferredRegister.create(ComponentRegistry.REGISTRY_KEY, McRemix.ID);
	public static final RegistryObject<GermaniumTransistorComponent> GERMANIUM_NPN = COMPONENTS.register("germanium_npn",
		() -> new GermaniumTransistorComponent(GermaniumTransistorComponent.npnFootprint(), false));
	public static final RegistryObject<GermaniumTransistorComponent> GERMANIUM_PNP = COMPONENTS.register("germanium_pnp",
		() -> new GermaniumTransistorComponent(GermaniumTransistorComponent.pnpFootprint(), true));

	private static ItemEntry<Item> item(String id) {
		return REGISTRATE.item(id, Item::new).register();
	}

	public static void register(IEventBus modBus) {
		COMPONENTS.register(modBus);
		FlowCellBlock.registerThermals();
	}
}
