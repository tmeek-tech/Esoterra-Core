package com.mcremix.registry;

import static com.mcremix.McRemix.REGISTRATE;

import javax.annotation.Nullable;

import com.mcremix.McRemix;
import com.mcremix.car.ChassisItem;
import com.mcremix.car.OffRoader;
import com.mcremix.car.TreeTapBlock;
import com.mcremix.car.TreeTapBlockEntity;
import com.mcremix.client.car.OffRoaderRenderer;
import com.tterrag.registrate.util.entry.BlockEntityEntry;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.entry.EntityEntry;
import com.tterrag.registrate.util.entry.ItemEntry;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.stats.StatFormatter;
import net.minecraft.stats.Stats;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/**
 * The off-roader (0.48.0): the car, the parts it is built from where it stands, and the rubber its tyres are made of,
 * tapped from jungle trees. Models, textures, sounds, recipes and text come from tools/gen_car.py.
 */
public class ModCar {
	private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, McRemix.ID);
	private static final DeferredRegister<ResourceLocation> STATS = DeferredRegister.create(Registries.CUSTOM_STAT,
		McRemix.ID);

	/** The engine's two loops, low and high, crossfaded by its speed, and the starter's turn as it fires. */
	public static final RegistryObject<SoundEvent> ENGINE_LOW = sound("offroader.engine_low");
	public static final RegistryObject<SoundEvent> ENGINE_HIGH = sound("offroader.engine_high");
	public static final RegistryObject<SoundEvent> ENGINE_START = sound("offroader.engine_start");

	/** How far a player has driven one, counted as vanilla counts a boat's: the milestone quest asks for 100 m. */
	public static final RegistryObject<ResourceLocation> DRIVEN = STATS.register("offroader_one_cm",
		() -> McRemix.asResource("offroader_one_cm"));

	/** Thrown about in a crash, and run down by a car. */
	public static final ResourceKey<DamageType> CRASH = ResourceKey.create(Registries.DAMAGE_TYPE,
		McRemix.asResource("car_crash"));
	public static final ResourceKey<DamageType> RUN_OVER = ResourceKey.create(Registries.DAMAGE_TYPE,
		McRemix.asResource("run_over"));

	public static final EntityEntry<OffRoader> OFF_ROADER = REGISTRATE
		.<OffRoader>entity("offroader", OffRoader::new, MobCategory.MISC)
		.properties(b -> b.sized(2.9f, 2.8f).setTrackingRange(10).setUpdateInterval(1)
			.setShouldReceiveVelocityUpdates(false).fireImmune())
		.renderer(() -> OffRoaderRenderer::new)
		.register();

	/** Set down on the ground, the frame the rest is built on. */
	public static final ItemEntry<ChassisItem> CHASSIS = REGISTRATE.item("offroader_chassis", ChassisItem::new)
		.properties(p -> p.stacksTo(1))
		.register();

	public static final ItemEntry<Item> ENGINE = REGISTRATE.item("offroader_engine", Item::new)
		.properties(p -> p.stacksTo(1))
		.register();

	public static final ItemEntry<Item> WHEEL = REGISTRATE.item("offroader_wheel", Item::new)
		.properties(p -> p.stacksTo(4))
		.register();

	public static final ItemEntry<Item> BODY = REGISTRATE.item("offroader_body", Item::new)
		.properties(p -> p.stacksTo(1))
		.register();

	/** The other looks (0.52.0), each a body and a kit: fitted the same way, each giving the car a look of its own. */
	public static final ItemEntry<Item> RACER_BODY = REGISTRATE.item("offroader_racer_body", Item::new)
		.properties(p -> p.stacksTo(1))
		.register();

	public static final ItemEntry<Item> EXPEDITION_BODY = REGISTRATE.item("offroader_expedition_body", Item::new)
		.properties(p -> p.stacksTo(1))
		.register();

	public static final ItemEntry<Item> ROVER_BODY = REGISTRATE.item("offroader_rover_body", Item::new)
		.properties(p -> p.stacksTo(1))
		.register();

	/** Latex set with vinegar: soft, sticky and pale. */
	public static final ItemEntry<Item> RAW_RUBBER = REGISTRATE.item("raw_rubber", Item::new)
		.register();

	/** Raw rubber cured hot with sulfur: tough and springy. */
	public static final ItemEntry<Item> RUBBER = REGISTRATE.item("rubber", Item::new)
		.register();

	/** Rubber pressed hot round a steel bead. */
	public static final ItemEntry<Item> TYRE = REGISTRATE.item("tyre", Item::new)
		.properties(p -> p.stacksTo(16))
		.register();

	/** A spout cut into a jungle log's bark: latex drips from it into whatever is under it. */
	public static final BlockEntry<TreeTapBlock> TREE_TAP = REGISTRATE.block("tree_tap", TreeTapBlock::new)
		.properties(p -> p.mapColor(MapColor.METAL).sound(SoundType.COPPER).strength(1f).noOcclusion()
			.noCollission())
		.simpleItem()
		.register();

	public static final BlockEntityEntry<TreeTapBlockEntity> TREE_TAP_BE = REGISTRATE
		.blockEntity("tree_tap", TreeTapBlockEntity::new)
		.validBlocks(TREE_TAP)
		.register();

	/** The body that gives a car the look {@code style} ({@link OffRoader#STYLES}). */
	public static ItemEntry<Item> body(int style) {
		return switch (style) {
		case 1 -> RACER_BODY;
		case 2 -> EXPEDITION_BODY;
		case 3 -> ROVER_BODY;
		default -> BODY;
		};
	}

	/** The look a body gives a car, or -1 if {@code stack} is no body. */
	public static int styleOf(ItemStack stack) {
		for (int style = 0; style < OffRoader.STYLES.length; style++)
			if (stack.is(body(style).get()))
				return style;
		return -1;
	}

	private static RegistryObject<SoundEvent> sound(String name) {
		return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(McRemix.asResource(name)));
	}

	public static DamageSource crash(Level level) {
		return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(CRASH));
	}

	/** Run down by {@code car}, driven by {@code driver} if anyone drove it. */
	public static DamageSource runOver(Level level, Entity car, @Nullable Player driver) {
		return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(RUN_OVER),
			car, driver);
	}

	public static void register(IEventBus modBus) {
		SOUNDS.register(modBus);
		STATS.register(modBus);
	}

	/** Shows the distance stat in metres and kilometres, as vanilla's own distances are. */
	public static void setup() {
		Stats.CUSTOM.get(DRIVEN.get(), StatFormatter.DISTANCE);
	}
}
