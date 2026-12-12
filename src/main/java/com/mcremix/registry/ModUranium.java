package com.mcremix.registry;

import static com.mcremix.McRemix.REGISTRATE;

import java.util.LinkedHashMap;
import java.util.Map;

import com.mcremix.McRemix;
import com.mcremix.uranium.LeadPigBlock;
import com.mcremix.uranium.LeadPigBlockEntity;
import com.mcremix.uranium.RadiationCounterBlock;
import com.mcremix.uranium.RadiationCounterBlockEntity;
import com.tterrag.registrate.util.entry.BlockEntityEntry;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.entry.ItemEntry;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/**
 * The element goal's ninth stage (0.131.0): uranium ore and what decays out of it, on the picks of cards 90 to 101 and
 * Taran's answers.
 * <ul>
 * <li><b>Uranium</b> from uraninite, deep in granite and deepslate, and carnotite, in beds under badlands: leached in
 * sulfuric acid, brought down by caustic soda as yellowcake, reduced by hydrogen at Hot to the brown dioxide, turned
 * by hydrofluoric acid to green salt, which sealed in a steel can with magnesium and fired Hot gives a derby of the
 * metal (card 95, the Ames process), cast into ingots (card 96).</li>
 * <li><b>Radium</b> out of the residue the acid leaves, by barium chloride, crystallised over and over, a quarter at a
 * time (card 97, as the Curies did), its chloride parted by the Electrolyser into mercury and distilled to a bead.</li>
 * <li><b>Radon</b>, which radium solution in a vat gives off into the vat's top, frozen out of that by liquid nitrogen
 * (card 98) and sealed in an ampoule that keeps it (card 99, Taran's pick).</li>
 * <li><b>Actinium</b> and <b>protactinium</b>, traces drawn from the residue's liquor by the separation bank, made
 * into buttons by calcium in the Thermite Crucible (card 100).</li>
 * <li><b>The Radiation Counter</b>, which clicks faster the more radiation there is, a crystal of thallium-doped sodium
 * iodide and a photomultiplier tube in a brass case (card 94), and the <b>Lead Pig</b>, a pot of lead to keep it in
 * (card 92).</li>
 * </ul>
 * Radiation itself is {@link com.mcremix.radiation.Radiation}. Models, textures, recipes, tags and text come from
 * tools/gen_uranium.py and tools/art_uranium.py.
 */
public class ModUranium {
	private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, McRemix.ID);
	private static final Map<String, ItemEntry<Item>> ITEMS = new LinkedHashMap<>();

	/** Radiation's damage: no armour stops it. */
	public static final ResourceKey<DamageType> RADIATION_DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE,
		McRemix.asResource("radiation"));

	/** A Radiation Counter's click. */
	public static final RegistryObject<SoundEvent> COUNTER_CLICK = SOUNDS.register("radiation_counter.click",
		() -> SoundEvent.createVariableRangeEvent(McRemix.asResource("radiation_counter.click")));

	// ------------------------------------------------------------------------------------------------ uranium

	/** Uraninite, pitchblende: black, heavy, with a pitchy shine. */
	public static final ItemEntry<Item> URANINITE = item("uraninite");
	/** Carnotite: a canary-yellow crust of potassium uranium vanadate. */
	public static final ItemEntry<Item> CARNOTITE = item("carnotite");
	/** What sulfuric acid leaves of uraninite: the radium, actinium and protactinium are in it. */
	public static final ItemEntry<Item> URANIUM_LEACH_RESIDUE = item("uranium_leach_residue");
	/** Sodium diuranate, brought down out of the liquor by caustic soda. */
	public static final ItemEntry<Item> YELLOWCAKE = item("yellowcake");
	/** Uranium dioxide: yellowcake reduced by hydrogen, a brown-black powder. */
	public static final ItemEntry<Item> URANIUM_DIOXIDE = item("uranium_dioxide");
	/** Uranium tetrafluoride, green salt. */
	public static final ItemEntry<Item> GREEN_SALT = item("green_salt");
	/** Green salt and magnesium chips sealed in a steel can, to be fired. */
	public static final ItemEntry<Item> REDUCTION_CAN = item("reduction_can");
	/** The metal as it comes out of the can: a heavy round biscuit. */
	public static final ItemEntry<Item> URANIUM_DERBY = item("uranium_derby");
	public static final ItemEntry<Item> URANIUM_INGOT = item("uranium_ingot");
	public static final ItemEntry<Item> URANIUM_NUGGET = item("uranium_nugget");
	public static final BlockEntry<Block> URANIUM_BLOCK = REGISTRATE.block("uranium_block", Block::new)
		.initialProperties(() -> Blocks.IRON_BLOCK)
		.properties(p -> p.mapColor(MapColor.COLOR_GRAY).sound(SoundType.NETHERITE_BLOCK).requiresCorrectToolForDrops()
			.strength(5f, 6f))
		.simpleItem()
		.register();

	// ------------------------------------------------------------------------------------------------ radium

	/** Barium chloride crystallised out of the residue with the radium in it: a pinch in a great deal. */
	public static final ItemEntry<Item> RADIUM_BARIUM_CHLORIDE = item("radium_barium_chloride");
	/** The same crystallised again, a quarter as much with all its radium. */
	public static final ItemEntry<Item> ENRICHED_RADIUM_BARIUM_CHLORIDE = item("enriched_radium_barium_chloride");
	public static final ItemEntry<Item> CONCENTRATED_RADIUM_BARIUM_CHLORIDE = item("concentrated_radium_barium_chloride");
	/** Radium chloride, near enough pure: it glows faintly blue in the dark. */
	public static final ItemEntry<Item> RADIUM_CHLORIDE = item("radium_chloride");
	/** The metal: a white bead that blackens in air. */
	public static final ItemEntry<Item> RADIUM_BEAD = item("radium_bead");

	// ------------------------------------------------------------------------------------------------ actinium, protactinium

	public static final ItemEntry<Item> PROTACTINIUM_FLUORIDE = item("protactinium_fluoride");
	public static final ItemEntry<Item> PROTACTINIUM_CHARGE = item("protactinium_charge");
	public static final ItemEntry<Item> PROTACTINIUM_BUTTON = item("protactinium_button");
	public static final ItemEntry<Item> ACTINIUM_FLUORIDE = item("actinium_fluoride");
	public static final ItemEntry<Item> ACTINIUM_CHARGE = item("actinium_charge");
	public static final ItemEntry<Item> ACTINIUM_BUTTON = item("actinium_button");

	// ------------------------------------------------------------------------------------------------ the counter

	/** Sodium iodide, made of iodine, iron and soda ash. */
	public static final ItemEntry<Item> SODIUM_IODIDE = item("sodium_iodide");
	/** A crystal of sodium iodide with a trace of thallium, which flashes where radiation strikes it. */
	public static final ItemEntry<Item> SCINTILLATION_CRYSTAL = item("scintillation_crystal");
	/** A glass tube that turns a flash too faint to see into a pulse of current. */
	public static final ItemEntry<Item> PHOTOMULTIPLIER_TUBE = item("photomultiplier_tube");

	public static final BlockEntry<RadiationCounterBlock> RADIATION_COUNTER = REGISTRATE
		.block("radiation_counter", RadiationCounterBlock::new)
		.initialProperties(() -> Blocks.IRON_BLOCK)
		.properties(p -> p.mapColor(MapColor.COLOR_YELLOW).sound(SoundType.COPPER).strength(1.5f).noOcclusion())
		.addLayer(() -> RenderType::cutout)
		.item()
		.properties(p -> p.stacksTo(1))
		.build()
		.register();

	public static final BlockEntityEntry<RadiationCounterBlockEntity> RADIATION_COUNTER_BE = REGISTRATE
		.blockEntity("radiation_counter", RadiationCounterBlockEntity::new)
		.validBlocks(RADIATION_COUNTER)
		.register();

	public static final BlockEntry<LeadPigBlock> LEAD_PIG = REGISTRATE
		.block("lead_pig", LeadPigBlock::new)
		.initialProperties(() -> Blocks.IRON_BLOCK)
		.properties(p -> p.mapColor(MapColor.COLOR_GRAY).sound(SoundType.NETHERITE_BLOCK).requiresCorrectToolForDrops()
			.strength(3f, 9f).noOcclusion())
		.item()
		.properties(p -> p.stacksTo(1))
		.build()
		.register();

	public static final BlockEntityEntry<LeadPigBlockEntity> LEAD_PIG_BE = REGISTRATE
		.blockEntity("lead_pig", LeadPigBlockEntity::new)
		.validBlocks(LEAD_PIG)
		.register();

	private static ItemEntry<Item> item(String id) {
		ItemEntry<Item> entry = REGISTRATE.item(id, Item::new).register();
		ITEMS.put(id, entry);
		return entry;
	}

	/** One of this stage's plain items by its id (no namespace). */
	public static Item get(String id) {
		ItemEntry<Item> entry = ITEMS.get(id);
		if (entry == null)
			throw new IllegalArgumentException("no item " + id + " in stage 9");
		return entry.get();
	}

	/** Loads the class, so its entries are registered in this order, and registers its sounds. */
	public static void register(IEventBus modBus) {
		SOUNDS.register(modBus);
	}
}
