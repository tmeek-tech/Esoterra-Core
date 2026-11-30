package com.mcremix.registry;

import static com.mcremix.McRemix.REGISTRATE;

import com.mcremix.McRemix;
import com.mcremix.assembly.SectionCoreBlock;
import com.mcremix.assembly.SectionCoreItem;
import com.mcremix.rocket.LaunchPadBlock;
import com.mcremix.rocket.LaunchPadBlockEntity;
import com.mcremix.rocket.RocketCargoBlock;
import com.mcremix.rocket.RocketCargoBlockEntity;
import com.mcremix.rocket.RocketContraption;
import com.mcremix.rocket.RocketDecouplerBlock;
import com.mcremix.rocket.RocketEngineBlock;
import com.mcremix.rocket.RocketEntity;
import com.mcremix.rocket.RocketNoseBlock;
import com.mcremix.rocket.RocketNoseBlockEntity;
import com.mcremix.rocket.RocketPartBlockEntity;
import com.mcremix.rocket.RocketSeat;
import com.mcremix.rocket.RocketEngineCoreBlock;
import com.mcremix.rocket.RocketSection;
import com.mcremix.rocket.RocketSection.Kind;
import com.mcremix.rocket.RocketTankBlock;
import com.mcremix.rocket.RocketTankBlockEntity;
import com.simibubi.create.api.contraption.ContraptionType;
import com.simibubi.create.api.registry.CreateRegistries;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.actors.seat.SeatEntity;
import com.simibubi.create.content.contraptions.render.ContraptionEntityRenderer;
import com.simibubi.create.content.contraptions.render.ContraptionVisual;
import com.tterrag.registrate.builders.BlockBuilder;
import com.tterrag.registrate.util.entry.BlockEntityEntry;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.entry.EntityEntry;
import com.tterrag.registrate.util.entry.ItemEntry;
import com.tterrag.registrate.util.nullness.NonNullFunction;
import com.tterrag.registrate.util.nullness.NonNullSupplier;

import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/**
 * The rocket (0.46.0, the rocket-and-moon design; stacked sections since 0.47.0): its launch pad and sections, the
 * contraption type it flies as, the entity that flies it and the seats in its nose. Models, textures, recipes and text
 * come from tools/gen_rocket.py.
 */
public class ModRocket {
	private static final DeferredRegister<ContraptionType> CONTRAPTION_TYPES = DeferredRegister
		.create(CreateRegistries.CONTRAPTION_TYPE, McRemix.ID);

	public static final RegistryObject<ContraptionType> CONTRAPTION = CONTRAPTION_TYPES.register("rocket",
		() -> new ContraptionType(RocketContraption::new));

	/** A steel deck with fuel lines through it. */
	public static final BlockEntry<LaunchPadBlock> LAUNCH_PAD = section("launch_pad", LaunchPadBlock::new,
		() -> Blocks.IRON_BLOCK, MapColor.METAL, SoundType.NETHERITE_BLOCK)
		.register();

	/** One big engine in a body standing on four fins; Blazing hot while it burns. */
	public static final BlockEntry<RocketEngineBlock> ROCKET_ENGINE = section("rocket_engine", RocketEngineBlock::new,
		() -> Blocks.COPPER_BLOCK, MapColor.COLOR_ORANGE, SoundType.COPPER)
		.properties(p -> p.lightLevel(RocketEngineBlock::light))
		.register();

	public static final BlockEntry<RocketTankBlock> KEROSENE_TANK = section("rocket_kerosene_tank",
		RocketTankBlock::kerosene, () -> Blocks.COPPER_BLOCK, MapColor.COLOR_ORANGE, SoundType.COPPER)
		.register();

	public static final BlockEntry<RocketTankBlock> OXYGEN_TANK = section("rocket_oxygen_tank",
		RocketTankBlock::oxygen, () -> Blocks.COPPER_BLOCK, MapColor.COLOR_ORANGE, SoundType.COPPER)
		.register();

	/** Liquid hydrogen's tank, quilted in blankets against the cold (0.54.0). */
	public static final BlockEntry<RocketTankBlock> HYDROGEN_TANK = section("rocket_hydrogen_tank",
		RocketTankBlock::hydrogen, () -> Blocks.IRON_BLOCK, MapColor.TERRACOTTA_WHITE, SoundType.WOOL)
		.register();

	/** The ring a spent stage drops away on (0.54.0). */
	public static final BlockEntry<RocketDecouplerBlock> DECOUPLER = section("rocket_decoupler",
		RocketDecouplerBlock::new, () -> Blocks.IRON_BLOCK, MapColor.METAL, SoundType.NETHERITE_BLOCK)
		.register();

	public static final BlockEntry<RocketCargoBlock> CARGO_HOLD = section("rocket_cargo_hold", RocketCargoBlock::new,
		() -> Blocks.IRON_BLOCK, MapColor.COLOR_BLUE, SoundType.NETHERITE_BLOCK)
		.register();

	public static final BlockEntry<RocketNoseBlock> NOSE = section("rocket_nose", RocketNoseBlock::new,
		() -> Blocks.COPPER_BLOCK, MapColor.COLOR_ORANGE, SoundType.COPPER)
		.register();

	/**
	 * Each section's core, set down by the section's item before its hull is built round it (0.63.0); the items keep the
	 * sections' names. The engine's keeps crumpled legs.
	 */
	public static final BlockEntry<SectionCoreBlock> LAUNCH_PAD_CORE = core(Kind.PAD, "launch_pad", LAUNCH_PAD,
		MapColor.METAL, SoundType.NETHERITE_BLOCK);
	public static final ItemEntry<SectionCoreItem> LAUNCH_PAD_ITEM = Cores.item("launch_pad", LAUNCH_PAD_CORE,
		LAUNCH_PAD);
	public static final BlockEntry<RocketEngineCoreBlock> ENGINE_CORE = Cores.core("rocket_engine",
		p -> new RocketEngineCoreBlock(p, () -> RocketSection.blueprint(Kind.ENGINE), ROCKET_ENGINE),
		MapColor.COLOR_ORANGE, SoundType.COPPER);
	public static final ItemEntry<SectionCoreItem> ENGINE_ITEM = Cores.item("rocket_engine", ENGINE_CORE,
		ROCKET_ENGINE);
	public static final BlockEntry<SectionCoreBlock> KEROSENE_TANK_CORE = core(Kind.KEROSENE_TANK,
		"rocket_kerosene_tank", KEROSENE_TANK, MapColor.COLOR_ORANGE, SoundType.COPPER);
	public static final ItemEntry<SectionCoreItem> KEROSENE_TANK_ITEM = Cores.item("rocket_kerosene_tank",
		KEROSENE_TANK_CORE, KEROSENE_TANK);
	public static final BlockEntry<SectionCoreBlock> OXYGEN_TANK_CORE = core(Kind.OXYGEN_TANK, "rocket_oxygen_tank",
		OXYGEN_TANK, MapColor.COLOR_ORANGE, SoundType.COPPER);
	public static final ItemEntry<SectionCoreItem> OXYGEN_TANK_ITEM = Cores.item("rocket_oxygen_tank",
		OXYGEN_TANK_CORE, OXYGEN_TANK);
	public static final BlockEntry<SectionCoreBlock> HYDROGEN_TANK_CORE = core(Kind.HYDROGEN_TANK,
		"rocket_hydrogen_tank", HYDROGEN_TANK, MapColor.TERRACOTTA_WHITE, SoundType.WOOL);
	public static final ItemEntry<SectionCoreItem> HYDROGEN_TANK_ITEM = Cores.item("rocket_hydrogen_tank",
		HYDROGEN_TANK_CORE, HYDROGEN_TANK);
	public static final BlockEntry<SectionCoreBlock> DECOUPLER_CORE = core(Kind.DECOUPLER, "rocket_decoupler",
		DECOUPLER, MapColor.METAL, SoundType.NETHERITE_BLOCK);
	public static final ItemEntry<SectionCoreItem> DECOUPLER_ITEM = Cores.item("rocket_decoupler", DECOUPLER_CORE,
		DECOUPLER);
	public static final BlockEntry<SectionCoreBlock> CARGO_HOLD_CORE = core(Kind.CARGO, "rocket_cargo_hold",
		CARGO_HOLD, MapColor.COLOR_BLUE, SoundType.NETHERITE_BLOCK);
	public static final ItemEntry<SectionCoreItem> CARGO_HOLD_ITEM = Cores.item("rocket_cargo_hold", CARGO_HOLD_CORE,
		CARGO_HOLD);
	public static final BlockEntry<SectionCoreBlock> NOSE_CORE = core(Kind.NOSE, "rocket_nose", NOSE,
		MapColor.COLOR_ORANGE, SoundType.COPPER);
	public static final ItemEntry<SectionCoreItem> NOSE_ITEM = Cores.item("rocket_nose", NOSE_CORE, NOSE);

	public static final BlockEntityEntry<LaunchPadBlockEntity> PAD_BE = REGISTRATE
		.blockEntity("launch_pad", LaunchPadBlockEntity::new)
		.validBlocks(LAUNCH_PAD)
		.register();

	public static final BlockEntityEntry<RocketPartBlockEntity> ENGINE_BE = REGISTRATE
		.blockEntity("rocket_engine", RocketPartBlockEntity::new)
		.validBlocks(ROCKET_ENGINE)
		.register();

	public static final BlockEntityEntry<RocketTankBlockEntity> KEROSENE_TANK_BE = REGISTRATE
		.blockEntity("rocket_kerosene_tank", RocketTankBlockEntity::new)
		.validBlocks(KEROSENE_TANK)
		.register();

	public static final BlockEntityEntry<RocketTankBlockEntity> OXYGEN_TANK_BE = REGISTRATE
		.blockEntity("rocket_oxygen_tank", RocketTankBlockEntity::new)
		.validBlocks(OXYGEN_TANK)
		.register();

	public static final BlockEntityEntry<RocketTankBlockEntity> HYDROGEN_TANK_BE = REGISTRATE
		.blockEntity("rocket_hydrogen_tank", RocketTankBlockEntity::new)
		.validBlocks(HYDROGEN_TANK)
		.register();

	public static final BlockEntityEntry<RocketPartBlockEntity> DECOUPLER_BE = REGISTRATE
		.blockEntity("rocket_decoupler", RocketPartBlockEntity::new)
		.validBlocks(DECOUPLER)
		.register();

	public static final BlockEntityEntry<RocketCargoBlockEntity> CARGO_HOLD_BE = REGISTRATE
		.blockEntity("rocket_cargo_hold", RocketCargoBlockEntity::new)
		.validBlocks(CARGO_HOLD)
		.register();

	public static final BlockEntityEntry<RocketNoseBlockEntity> NOSE_BE = REGISTRATE
		.blockEntity("rocket_nose", RocketNoseBlockEntity::new)
		.validBlocks(NOSE)
		.register();

	public static final EntityEntry<RocketEntity> ROCKET = REGISTRATE
		.<RocketEntity>entity("rocket", RocketEntity::new, MobCategory.MISC)
		.visual(() -> ContraptionVisual::new)
		.properties(b -> b.setTrackingRange(20).setUpdateInterval(1).setShouldReceiveVelocityUpdates(false)
			.fireImmune())
		.properties(AbstractContraptionEntity::build)
		.renderer(() -> ContraptionEntityRenderer::new)
		.register();

	public static final EntityEntry<RocketSeat> SEAT = REGISTRATE
		.<RocketSeat>entity("rocket_seat", RocketSeat::new, MobCategory.MISC)
		.properties(b -> b.setTrackingRange(5).setUpdateInterval(Integer.MAX_VALUE).setShouldReceiveVelocityUpdates(false)
			.fireImmune())
		.properties(SeatEntity::build)
		.renderer(() -> SeatEntity.Render::new)
		.register();

	/**
	 * A section, built round its item: it lets light through, never smothers whoever sits in it, and no piston moves
	 * part of it. It has no item of its own; its core's item is the section's.
	 */
	private static <B extends Block> BlockBuilder<B, ?> section(String name,
		NonNullFunction<Block.Properties, B> factory, NonNullSupplier<Block> initial, MapColor colour, SoundType sound) {
		return REGISTRATE.block(name, factory)
			.initialProperties(initial)
			.properties(p -> p.mapColor(colour).sound(sound).noOcclusion().requiresCorrectToolForDrops()
				.strength(5f, 6f).pushReaction(PushReaction.BLOCK).isSuffocating((s, l, pos) -> false)
				.isViewBlocking((s, l, pos) -> false));
	}

	private static BlockEntry<SectionCoreBlock> core(Kind kind, String name, NonNullSupplier<? extends Block> section,
		MapColor colour, SoundType sound) {
		return Cores.core(name, () -> RocketSection.blueprint(kind), section, colour, sound);
	}

	/** A section's core. */
	public static BlockEntry<? extends SectionCoreBlock> core(Kind kind) {
		return switch (kind) {
			case PAD -> LAUNCH_PAD_CORE;
			case ENGINE -> ENGINE_CORE;
			case KEROSENE_TANK -> KEROSENE_TANK_CORE;
			case OXYGEN_TANK -> OXYGEN_TANK_CORE;
			case HYDROGEN_TANK -> HYDROGEN_TANK_CORE;
			case DECOUPLER -> DECOUPLER_CORE;
			case CARGO -> CARGO_HOLD_CORE;
			case NOSE -> NOSE_CORE;
		};
	}

	public static void register(IEventBus modBus) {
		CONTRAPTION_TYPES.register(modBus);
	}
}
