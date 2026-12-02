package com.mcremix.registry;

import static com.mcremix.McRemix.REGISTRATE;

import com.mcremix.McRemix;
import com.mcremix.assembly.BlueprintIcon;
import com.mcremix.rocket.LaunchPadBlock;
import com.mcremix.rocket.LaunchPadBlockEntity;
import com.mcremix.rocket.PlumeParticles;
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
import com.mcremix.rocket.RocketSection;
import com.mcremix.rocket.RocketSectionItem;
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

import net.minecraft.core.particles.ParticleType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * The rocket (0.46.0, the rocket-and-moon design; stacked sections since 0.47.0): its launch pad (formed from ordinary
 * blocks since 0.70.0) and sections, the contraption type it flies as, the entity that flies it and the seats in its
 * nose. Models, textures, recipes and text come from tools/gen_rocket.py.
 */
public class ModRocket {
	private static final DeferredRegister<ContraptionType> CONTRAPTION_TYPES = DeferredRegister
		.create(CreateRegistries.CONTRAPTION_TYPE, McRemix.ID);

	public static final RegistryObject<ContraptionType> CONTRAPTION = CONTRAPTION_TYPES.register("rocket",
		() -> new ContraptionType(RocketContraption::new));

	private static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES = DeferredRegister
		.create(ForgeRegistries.PARTICLE_TYPES, McRemix.ID);

	/** A rocket's smoke and flame (0.89.0): the launch's own, in the world and in its Ponder scenes alike. */
	public static final RegistryObject<ParticleType<PlumeParticles.Smoke>> ROCKET_SMOKE = PARTICLE_TYPES.register(
		"rocket_smoke", () -> PlumeParticles.type(PlumeParticles.Smoke.DESERIALIZER, PlumeParticles.Smoke.CODEC));
	public static final RegistryObject<ParticleType<PlumeParticles.Flame>> ROCKET_FLAME = PARTICLE_TYPES.register(
		"rocket_flame", () -> PlumeParticles.type(PlumeParticles.Flame.DESERIALIZER, PlumeParticles.Flame.CODEC));

	/**
	 * A steel deck with fuel lines through it, formed from steel casing round andesite bars since 0.70.0, so it has no
	 * item of its own.
	 */
	public static final BlockEntry<LaunchPadBlock> LAUNCH_PAD = sectionBlock("launch_pad", LaunchPadBlock::new,
		() -> Blocks.IRON_BLOCK, MapColor.METAL, SoundType.NETHERITE_BLOCK)
		.register();

	/** What the pad is shown as in JEI, Ponder and the quests (0.70.0): nothing makes it or sets it down. */
	public static final ItemEntry<BlueprintIcon> LAUNCH_PAD_ITEM = ModAssembly.icon("launch_pad", () -> RocketSection.PAD,
		LAUNCH_PAD);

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
	 * A section, placed whole by its item: it lets light through, never smothers whoever sits in it, and no piston
	 * moves part of it.
	 */
	private static <B extends Block> BlockBuilder<B, ?> section(String name,
		NonNullFunction<Block.Properties, B> factory, NonNullSupplier<Block> initial, MapColor colour, SoundType sound) {
		return sectionBlock(name, factory, initial, colour, sound)
			.item(RocketSectionItem::new)
			.build();
	}

	/** A section's block, with no item. */
	private static <B extends Block> BlockBuilder<B, ?> sectionBlock(String name,
		NonNullFunction<Block.Properties, B> factory, NonNullSupplier<Block> initial, MapColor colour, SoundType sound) {
		return REGISTRATE.block(name, factory)
			.initialProperties(initial)
			.properties(p -> p.mapColor(colour).sound(sound).noOcclusion().requiresCorrectToolForDrops()
				.strength(5f, 6f).pushReaction(PushReaction.BLOCK).isSuffocating((s, l, pos) -> false)
				.isViewBlocking((s, l, pos) -> false));
	}

	public static void register(IEventBus modBus) {
		CONTRAPTION_TYPES.register(modBus);
		PARTICLE_TYPES.register(modBus);
	}
}
