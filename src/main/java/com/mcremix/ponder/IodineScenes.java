package com.mcremix.ponder;

import com.mcremix.fluids.Chemical;
import com.mcremix.lab.CoilCondenserBlockEntity;
import com.mcremix.lab.Sublimation;
import com.mcremix.registry.ModHalogens;
import com.simibubi.create.content.kinetics.mixer.MechanicalMixerBlockEntity;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import net.createmod.ponder.Ponder;
import net.createmod.ponder.api.ParticleEmitter;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.ItemStackHandler;

/**
 * Ponder scene for iodine (0.123.0, cards 20 and 34's picks): kelp liquor heated with sulfuric acid under a mixer gives
 * its iodine off as a violet vapour, which drifts away over the open basin until a coil condenser with water through it
 * is fitted to the basin's side; then the crystals collect in the basin ({@link Sublimation}). Ponder's world runs no
 * recipes, so the scene sets the basin and the condenser a step at a time. The schematic is gen_halogens.py's
 * iodine/intro.
 */
public class IodineScenes {
	public static void intro(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("iodine", "Catching iodine on a coil condenser");
		scene.configureBasePlate(0, 0, 5);
		// six blocks tall with the motor on the mixer: a little smaller, so the motor clears the title
		scene.scaleSceneView(0.85f);
		Scenery.showPlate(scene, util, "iodine/intro");
		scene.idle(5);

		BlockPos basin = util.grid().at(2, 2, 2);
		BlockPos mixer = util.grid().at(2, 4, 2);
		BlockPos condenserPos = util.grid().at(3, 2, 2);
		Selection drive = util.select().fromTo(2, 4, 2, 2, 5, 2);
		// the condenser, behind the basin, and the water pipes up into its foot and back down from its top
		Selection condenser = util.select().fromTo(3, 1, 2, 4, 3, 2);

		scene.world().showSection(util.select().fromTo(2, 1, 2, 2, 2, 2), Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(drive, Direction.DOWN);
		scene.idle(15);
		setBasin(scene, basin, Chemical.KELP_LIQUOR.stack(1000), Chemical.SULFURIC_ACID.stack(100));
		scene.idle(10);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("Kelp ash soaked in water gives kelp liquor, the sea's iodine in it. Heat it with sulfuric acid under a mixer")
			.pointAt(util.vector().blockSurface(basin, Direction.WEST))
			.placeNearTarget();
		scene.idle(110);

		scene.world().setKineticSpeed(drive, 64);
		scene.world().modifyBlockEntity(mixer, MechanicalMixerBlockEntity.class,
			MechanicalMixerBlockEntity::startProcessingBasin);
		scene.idle(25);
		// violet wisps rising off the whole of the basin's top and drifting away
		scene.effects().emitParticles(util.vector().of(2.5, 3.0, 2.5), wisps(0.4, 0), 3, 50);
		setBasin(scene, basin, Chemical.KELP_LIQUOR.stack(500), Chemical.SULFURIC_ACID.stack(50));
		scene.overlay().showText(100)
			.attachKeyFrame()
			.colored(PonderPalette.RED)
			.text("The iodine comes off as a violet vapour. Warm iodine goes straight from crystal to vapour, so over an open basin it drifts away and is lost")
			.pointAt(util.vector().of(2.5, 3.3, 2.5))
			.placeNearTarget();
		scene.idle(50);
		scene.world().setKineticSpeed(drive, 0);
		scene.idle(60);

		scene.world().showSection(condenser, Direction.DOWN);
		scene.idle(15);
		scene.world().modifyBlockEntityNBT(util.select().position(condenserPos), CoilCondenserBlockEntity.class,
			nbt -> nbt.put("Feed", new FluidStack(Fluids.WATER, 1000)
				.writeToNBT(new CompoundTag())));
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("Fit a coil condenser to the basin's side and pipe water through it: something cool for the vapour to set on")
			.pointAt(util.vector().blockSurface(condenserPos, Direction.NORTH))
			.placeNearTarget();
		scene.idle(110);

		scene.world().setKineticSpeed(drive, 64);
		scene.world().modifyBlockEntity(mixer, MechanicalMixerBlockEntity.class,
			MechanicalMixerBlockEntity::startProcessingBasin);
		scene.idle(25);
		// the vapour drawn over to the cool coil instead, and caught there
		scene.effects().emitParticles(util.vector().of(2.5, 3.0, 2.5), wisps(0.1, 0.4), 2, 40);
		scene.idle(40);
		setBasin(scene, basin, FluidStack.EMPTY, FluidStack.EMPTY);
		scene.world().modifyBlockEntityNBT(util.select().position(basin), BasinBlockEntity.class, nbt -> {
			ItemStackHandler output = new ItemStackHandler(9);
			output.setStackInSlot(0, new ItemStack(ModHalogens.IODINE.get()));
			nbt.put("OutputItems", output.serializeNBT());
		});
		scene.world().modifyBlockEntityNBT(util.select().position(condenserPos), CoilCondenserBlockEntity.class, nbt -> {
			nbt.put("Feed", new FluidStack(Fluids.WATER, 975)
				.writeToNBT(new CompoundTag()));
			nbt.put("Output", Chemical.WARM_WATER.stack(25).writeToNBT(new CompoundTag()));
		});
		scene.world().setKineticSpeed(drive, 0);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("The crystals collect in the basin, an iodine for every 500 mB of kelp liquor, and the condenser's water comes out warm")
			.pointAt(util.vector().topOf(basin))
			.placeNearTarget();
		scene.idle(110);
		scene.markAsFinished();
	}

	/** Iodine's violet, drawn larger than the world's own wisps so it reads at Ponder's scale. */
	private static final DustParticleOptions VIOLET = new DustParticleOptions(Sublimation.VIOLET.getColor(), 2.4f);

	/**
	 * Violet wisps spread over a basin's top from the point given, leaning up by {@code up} and east, toward a condenser
	 * on that side, by {@code east}: dust takes the motion it is given only as a lean, about 0.4 against its own drift.
	 */
	private static ParticleEmitter wisps(double up, double east) {
		return (world, x, y, z) -> world.addParticle(VIOLET, x + (Ponder.RANDOM.nextFloat() - .5f) * .7f,
			y + Ponder.RANDOM.nextFloat() * .15f, z + (Ponder.RANDOM.nextFloat() - .5f) * .7f, east, up, 0);
	}

	/** Sets the basin's two input fluids, emptying what it held. */
	private static void setBasin(CreateSceneBuilder scene, BlockPos basin, FluidStack first, FluidStack second) {
		scene.world().modifyBlockEntity(basin, BasinBlockEntity.class, be -> be.getTanks().getFirst().getCapability()
			.ifPresent(tanks -> {
				for (int i = 0; i < tanks.getTanks(); i++) {
					FluidStack held = tanks.getFluidInTank(i);
					if (!held.isEmpty())
						tanks.drain(held.copy(), IFluidHandler.FluidAction.EXECUTE);
				}
				for (FluidStack fluid : new FluidStack[] { first, second })
					if (!fluid.isEmpty())
						tanks.fill(fluid.copy(), IFluidHandler.FluidAction.EXECUTE);
			}));
	}
}
