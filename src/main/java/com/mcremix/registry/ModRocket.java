package com.mcremix.registry;

import static com.mcremix.McRemix.REGISTRATE;

import com.mcremix.McRemix;
import com.mcremix.rocket.FlightComputerBlock;
import com.mcremix.rocket.FlightComputerBlockEntity;
import com.mcremix.rocket.RocketContraption;
import com.mcremix.rocket.RocketEngineBlock;
import com.mcremix.rocket.RocketEntity;
import com.simibubi.create.api.contraption.ContraptionType;
import com.simibubi.create.api.registry.CreateRegistries;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.render.ContraptionEntityRenderer;
import com.simibubi.create.content.contraptions.render.ContraptionVisual;
import com.tterrag.registrate.util.entry.BlockEntityEntry;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.entry.EntityEntry;

import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/**
 * The rocket (0.46.0, the rocket-and-moon design): its engine, its Flight Computer, the contraption type it is built
 * as and the entity it flies as. Models, textures, recipes and text come from tools/gen_rocket.py.
 */
public class ModRocket {
	private static final DeferredRegister<ContraptionType> CONTRAPTION_TYPES = DeferredRegister
		.create(CreateRegistries.CONTRAPTION_TYPE, McRemix.ID);

	public static final RegistryObject<ContraptionType> CONTRAPTION = CONTRAPTION_TYPES.register("rocket",
		() -> new ContraptionType(RocketContraption::new));

	/** A copper chamber over a steel nozzle, placed as one; Blazing hot while it burns. */
	public static final BlockEntry<RocketEngineBlock> ROCKET_ENGINE = REGISTRATE
		.block("rocket_engine", RocketEngineBlock::new)
		.initialProperties(() -> Blocks.COPPER_BLOCK)
		.properties(p -> p.mapColor(MapColor.COLOR_ORANGE).sound(SoundType.COPPER).noOcclusion()
			.requiresCorrectToolForDrops().strength(5f, 6f)
			.lightLevel(state -> state.getValue(RocketEngineBlock.LIT) ? 13 : 0))
		.simpleItem()
		.register();

	public static final BlockEntry<FlightComputerBlock> FLIGHT_COMPUTER = REGISTRATE
		.block("flight_computer", FlightComputerBlock::new)
		.initialProperties(() -> Blocks.IRON_BLOCK)
		.properties(p -> p.mapColor(MapColor.METAL).sound(SoundType.METAL).noOcclusion()
			.requiresCorrectToolForDrops().strength(3f, 6f).lightLevel(state -> 4))
		.simpleItem()
		.register();

	public static final BlockEntityEntry<FlightComputerBlockEntity> FLIGHT_COMPUTER_BE = REGISTRATE
		.blockEntity("flight_computer", FlightComputerBlockEntity::new)
		.validBlocks(FLIGHT_COMPUTER)
		.register();

	public static final EntityEntry<RocketEntity> ROCKET = REGISTRATE
		.<RocketEntity>entity("rocket", RocketEntity::new, MobCategory.MISC)
		.visual(() -> ContraptionVisual::new)
		.properties(b -> b.setTrackingRange(20).setUpdateInterval(1).setShouldReceiveVelocityUpdates(false)
			.fireImmune())
		.properties(AbstractContraptionEntity::build)
		.renderer(() -> ContraptionEntityRenderer::new)
		.register();

	public static void register(IEventBus modBus) {
		CONTRAPTION_TYPES.register(modBus);
	}
}
