package com.mcremix.client;

import com.mcremix.McRemix;
import com.mcremix.client.car.CarClient;
import com.mcremix.client.fluids.FluidColours;
import com.mcremix.client.fluids.TintedWater;
import com.mcremix.client.uv.UvLampClient;
import com.mcremix.crucible.SandMoldItem;
import com.mcremix.energistics.Energistics;
import com.mcremix.fluids.Chemical;
import com.mcremix.fluids.MoltenMetal;
import com.mcremix.ponder.ColumnPonderPlugin;
import com.mcremix.ponder.AirPonderPlugin;
import com.mcremix.ponder.CarPonderPlugin;
import com.mcremix.ponder.CoilingPonderPlugin;
import com.mcremix.ponder.RocketPonderPlugin;
import com.mcremix.ponder.OilPonderPlugin;
import com.mcremix.ponder.DecorPonderPlugin;
import com.mcremix.ponder.DyePonderPlugin;
import com.mcremix.ponder.EnergisticsPonderPlugin;
import com.mcremix.ponder.ModPonderPlugin;
import com.mcremix.registry.ModBlocks;
import com.mcremix.registry.ModFluids;
import com.simibubi.create.AllBlockEntityTypes;

import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import net.createmod.ponder.foundation.PonderIndex;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.client.model.DynamicFluidContainerModel;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

public class McRemixClient {

	public static void onCtorClient(IEventBus modBus) {
		ModPartialModels.init();
		modBus.addListener(FluidPartModels::weathered);
		modBus.addListener(McRemixClient::onClientSetup);
		modBus.addListener(McRemixClient::onBlockColors);
		modBus.addListener(McRemixClient::onItemColors);
		modBus.addListener(FormulaTooltips::onRegisterTooltipFactories);
		modBus.addListener(FormulaTooltips::onRegisterReloadListeners);
		modBus.addListener(MoonSky::register);
		modBus.addListener(MoonAirOverlay::register);
		modBus.addListener(RadiationOverlay::register);
		modBus.addListener(RocketClient::registerOverlays);
		modBus.addListener(RocketParticles::registerProviders);
		modBus.addListener(MeltDropParticle::registerProviders);
		modBus.addListener(PileGlowParticle::registerProviders);
		modBus.addListener(GlintParticle::registerProviders);
		MinecraftForge.EVENT_BUS.addListener(PonderTextures::onClientTick);
		modBus.addListener((TextureStitchEvent.Post event) -> FluidColours.forget());
		CarClient.init(modBus);
		PonderIndex.addPlugin(new ModPonderPlugin());
		PonderIndex.addPlugin(new DecorPonderPlugin());
		PonderIndex.addPlugin(new ColumnPonderPlugin());
		PonderIndex.addPlugin(new OilPonderPlugin());
		PonderIndex.addPlugin(new AirPonderPlugin());
		PonderIndex.addPlugin(new CoilingPonderPlugin());
		PonderIndex.addPlugin(new RocketPonderPlugin());
		PonderIndex.addPlugin(new CarPonderPlugin());
		PonderIndex.addPlugin(new DyePonderPlugin());
		if (Energistics.there())
			PonderIndex.addPlugin(new EnergisticsPonderPlugin());
		modBus.addListener(EnergisticsPack::add);
	}

	/**
	 * A sand mold with metal in it shows the metal. Create's own drill and saw draw the bits and blade fitted to them,
	 * so their renderers and the drill's visual are ours, set once Create has registered its own.
	 */
	private static void onClientSetup(FMLClientSetupEvent event) {
		event.enqueueWork(() -> {
			BlockEntityRenderers.register(AllBlockEntityTypes.DRILL.get(), TieredDrillRenderer::new);
			BlockEntityRenderers.register(AllBlockEntityTypes.SAW.get(), TieredSawRenderer::new);
			SimpleBlockEntityVisualizer.builder(AllBlockEntityTypes.DRILL.get())
				.factory(TieredDrillVisual::create)
				.skipVanillaRender(be -> true)
				.apply();
			// a clear liquid is drawn see-through, as water is
			for (Chemical chemical : Chemical.values()) {
				if (!chemical.clear)
					continue;
				ItemBlockRenderTypes.setRenderLayer(ModFluids.chemical(chemical).source().get(), RenderType.translucent());
				ItemBlockRenderTypes.setRenderLayer(ModFluids.chemical(chemical).flowing().get(), RenderType.translucent());
			}
			TintedWater.install();
			RadiationClient.setup();
			UvLampClient.setup();
			CaveTooltips.register();
			// a mold with metal in it shows that metal's own molten texture: its model picks by the metal's place, a
			// 64th for each since 0.129.0 brought the metals to 31 of the 32 a 32nd left room for (tools/gen_molds.py)
			for (Item mold : new Item[] { ModBlocks.SAND_INGOT_MOLD.asItem(), ModBlocks.SAND_BLOCK_MOLD.asItem() }) {
				ItemProperties.register(mold, McRemix.asResource("filled"),
					(stack, level, entity, seed) -> SandMoldItem.amount(stack) > 0 ? 1 : 0);
				ItemProperties.register(mold, McRemix.asResource("metal"), (stack, level, entity, seed) -> {
					MoltenMetal metal = SandMoldItem.metal(stack);
					return metal == null ? 0 : (metal.ordinal() + 1) / 64f;
				});
			}
		});
	}

	/**
	 * Red mud bricks are vanilla's mud bricks multiplied by this red, as grass is coloured: their models
	 * (tools/gen_assets.py) draw vanilla's texture with a tint on every face.
	 */
	private static final int RED_MUD_TINT = 0xE18778;

	private static Block[] redMudBricks() {
		return new Block[] { ModBlocks.RED_MUD_BRICKS.get(), ModBlocks.RED_MUD_BRICK_STAIRS.get(),
			ModBlocks.RED_MUD_BRICK_SLAB.get(), ModBlocks.RED_MUD_BRICK_WALL.get() };
	}

	private static void onBlockColors(RegisterColorHandlersEvent.Block event) {
		event.register((state, level, pos, tintIndex) -> tintIndex == 0 ? RED_MUD_TINT : -1, redMudBricks());
	}

	/**
	 * Molten metal and the chemicals in a bucket, as their fluid is drawn (salt, warm and cold water tinted, the rest
	 * as their textures are), and red mud bricks in their red.
	 */
	private static void onItemColors(RegisterColorHandlersEvent.Item event) {
		event.register((stack, tintIndex) -> tintIndex == 0 ? RED_MUD_TINT : -1, redMudBricks());
		for (MoltenMetal metal : MoltenMetal.values())
			event.register(new DynamicFluidContainerModel.Colors(), ModFluids.molten(metal).bucket().get());
		for (Chemical chemical : Chemical.values())
			if (ModFluids.chemical(chemical).bucket() != null)
				event.register(new DynamicFluidContainerModel.Colors(), ModFluids.chemical(chemical).bucket().get());
	}
}
