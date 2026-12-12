package com.mcremix.electrolysis;

import java.util.List;

import com.mcremix.fluids.AmmoniaCloud;
import com.mcremix.fluids.ArgonCloud;
import com.mcremix.fluids.ArsenicFumeCloud;
import com.mcremix.fluids.BlastFurnaceGasCloud;
import com.mcremix.fluids.AlkaliMetalBlock;
import com.mcremix.fluids.ButadieneCloud;
import com.mcremix.fluids.CarbonDioxideCloud;
import com.mcremix.fluids.CarbonMonoxideCloud;
import com.mcremix.fluids.EthyleneOxideCloud;
import com.mcremix.fluids.FluorineCloud;
import com.mcremix.fluids.NickelCarbonylCloud;
import com.mcremix.fluids.Chemical;
import com.mcremix.fluids.ChlorineCloud;
import com.mcremix.fluids.EthyleneCloud;
import com.mcremix.fluids.FuelGasCloud;
import com.mcremix.fluids.HydrogenChlorideMist;
import com.mcremix.fluids.HydrogenSulfideCloud;
import com.mcremix.fluids.MercuryVapourCloud;
import com.mcremix.fluids.NitrogenCloud;
import com.mcremix.fluids.NitrogenDioxideCloud;
import com.mcremix.fluids.OsmiumTetroxideCloud;
import com.mcremix.fluids.OxygenCloud;
import com.mcremix.fluids.PhosphorusPentafluorideCloud;
import com.mcremix.fluids.RadonCloud;
import com.mcremix.fluids.RutheniumTetroxideCloud;
import com.mcremix.fluids.SeleniumDioxideCloud;
import com.mcremix.fluids.SourGasCloud;
import com.mcremix.fluids.SulfurDioxideCloud;
import com.mcremix.fluids.SulfurTrioxideFog;
import com.mcremix.fluids.VinylChlorideHaze;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fluids.FluidStack;

import org.joml.Vector3f;

/**
 * Gas let out of something open, such as a basin or an open pipe end, goes into the air: chlorine as a poison cloud,
 * ethylene as a brief haze that ripens crops, vinyl chloride as a haze that makes you dizzy, hydrogen chloride as a
 * mist that rusts the metal under it, CO2 as a sinking haze that smothers, sour gas as a poison haze that flashes at a
 * flame and fuel gas as one that only flashes, oxygen as a haze that makes fire flare, nitrogen and argon smothering as
 * CO2 does (argon sinking, nitrogen thinning fast), ammonia as a stinging haze and nitrogen dioxide as a brown poison
 * one, titanium tetrachloride fuming into white smoke and that same mist, blast furnace gas as a grey haze that
 * poisons and flashes at a flame, hydrogen sulfide as a deadly sinking cloud unseen when thick, sulfur dioxide as a
 * choking haze that kills plants, sulfur trioxide as a stinging acid fog that eats into metal, butadiene as a sinking
 * haze that flashes at a flame (0.71.0), potassium vapour burning off in a lilac flash (0.122.0), selenium dioxide as a
 * sinking yellow-green vapour that poisons (0.124.0), osmium tetroxide as a sinking vapour that blinds and ruthenium
 * tetroxide as a golden one that stings, and methane as fuel gas, a haze that flashes at a flame (0.126.0), radon
 * and radium's emanation as an unseen cloud that sinks and gives a dose to whoever breathes it (0.131.0), and the
 * others (air
 * and the compressed gases among them) with a hiss and nothing more. A vat is closed and keeps its gases for pipes to
 * draw off.
 */
public class Gases {
	/** Potassium's flame, lilac, as red, green and blue. */
	private static final Vector3f LILAC = new Vector3f(0.78f, 0.6f, 1f);

	public static void escape(ServerLevel level, Vec3 at, List<FluidStack> gases) {
		for (FluidStack gas : gases) {
			Chemical chemical = Chemical.of(gas.getFluid());
			if (chemical == Chemical.CHLORINE)
				ChlorineCloud.release(level, at, gas.getAmount());
			else if (chemical == Chemical.ETHYLENE)
				EthyleneCloud.release(level, at, gas.getAmount());
			else if (chemical == Chemical.VINYL_CHLORIDE)
				VinylChlorideHaze.release(level, at, gas.getAmount());
			else if (chemical == Chemical.HYDROGEN_CHLORIDE)
				HydrogenChlorideMist.release(level, at, gas.getAmount());
			else if (chemical == Chemical.CARBON_DIOXIDE)
				CarbonDioxideCloud.release(level, at, gas.getAmount());
			else if (chemical == Chemical.SOUR_GAS)
				SourGasCloud.release(level, at, gas.getAmount());
			else if (chemical == Chemical.FUEL_GAS)
				FuelGasCloud.release(level, at, gas.getAmount());
			else if (chemical == Chemical.OXYGEN)
				OxygenCloud.release(level, at, gas.getAmount());
			else if (chemical == Chemical.NITROGEN)
				NitrogenCloud.release(level, at, gas.getAmount());
			else if (chemical == Chemical.ARGON)
				ArgonCloud.release(level, at, gas.getAmount());
			else if (chemical == Chemical.AMMONIA)
				AmmoniaCloud.release(level, at, gas.getAmount());
			else if (chemical == Chemical.NITROGEN_DIOXIDE)
				NitrogenDioxideCloud.release(level, at, gas.getAmount());
			else if (chemical == Chemical.HYDROGEN_SULFIDE)
				HydrogenSulfideCloud.release(level, at, gas.getAmount());
			else if (chemical == Chemical.SULFUR_DIOXIDE)
				SulfurDioxideCloud.release(level, at, gas.getAmount());
			else if (chemical == Chemical.SULFUR_TRIOXIDE)
				SulfurTrioxideFog.release(level, at, gas.getAmount());
			else if (chemical == Chemical.BLAST_FURNACE_GAS)
				BlastFurnaceGasCloud.release(level, at, gas.getAmount());
			else if (chemical == Chemical.BUTADIENE)
				ButadieneCloud.release(level, at, gas.getAmount());
			else if (chemical == Chemical.MERCURY_VAPOUR)
				MercuryVapourCloud.release(level, at, gas.getAmount());
			else if (chemical == Chemical.ARSENIC_FUMES)
				ArsenicFumeCloud.release(level, at, gas.getAmount());
			else if (chemical == Chemical.SELENIUM_DIOXIDE)
				SeleniumDioxideCloud.release(level, at, gas.getAmount());
			else if (chemical == Chemical.OSMIUM_TETROXIDE)
				OsmiumTetroxideCloud.release(level, at, gas.getAmount());
			else if (chemical == Chemical.RUTHENIUM_TETROXIDE)
				RutheniumTetroxideCloud.release(level, at, gas.getAmount());
			else if (chemical == Chemical.METHANE)
				FuelGasCloud.release(level, at, gas.getAmount());
			else if (chemical == Chemical.CARBON_MONOXIDE)
				CarbonMonoxideCloud.release(level, at, gas.getAmount());
			else if (chemical == Chemical.NICKEL_CARBONYL)
				NickelCarbonylCloud.release(level, at, gas.getAmount());
			else if (chemical == Chemical.FLUORINE)
				FluorineCloud.release(level, at, gas.getAmount());
			else if (chemical == Chemical.MOLYBDENITE_FUMES)
				SulfurDioxideCloud.release(level, at, gas.getAmount());
			else if (chemical == Chemical.TITANIUM_TETRACHLORIDE)
				fume(level, at, gas.getAmount());
			else if (chemical == Chemical.POTASSIUM_VAPOUR)
				flare(level, at, gas.getAmount(), LILAC);
			// the pegmatites (0.128.0): rubidium and caesium burn off as potassium does, in their own flames' colours;
			// ethylene oxide sinks and flashes at a flame; phosphorus pentafluoride fumes into hydrogen fluoride
			else if (chemical == Chemical.RUBIDIUM_VAPOUR)
				flare(level, at, gas.getAmount(), AlkaliMetalBlock.RUBIDIUM_FLAME);
			else if (chemical == Chemical.CAESIUM_VAPOUR)
				flare(level, at, gas.getAmount(), AlkaliMetalBlock.CAESIUM_FLAME);
			else if (chemical == Chemical.ETHYLENE_OXIDE)
				EthyleneOxideCloud.release(level, at, gas.getAmount());
			else if (chemical == Chemical.PHOSPHORUS_PENTAFLUORIDE)
				PhosphorusPentafluorideCloud.release(level, at, gas.getAmount());
			// the uranium ores (0.131.0): radon an unseen sinking cloud, and radium's emanation the radon in it
			else if (chemical == Chemical.RADON)
				RadonCloud.release(level, at, gas.getAmount());
			else if (chemical == Chemical.RADIUM_EMANATION)
				RadonCloud.release(level, at, Math.max(1, gas.getAmount() / 20));
			else if (chemical != null && chemical.gas)
				hiss(level, at);
		}
	}

	/**
	 * Titanium tetrachloride meets the damp in the air: it fumes off in thick white smoke, the titanium dioxide it
	 * leaves, and the rest goes off as hydrogen chloride, twice as much of it.
	 */
	private static void fume(ServerLevel level, Vec3 at, int amount) {
		level.playSound(null, at.x, at.y, at.z, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.6f, 0.7f);
		int puffs = Math.max(4, Math.min(40, amount / 25));
		level.sendParticles(ParticleTypes.CLOUD, at.x, at.y + 0.3, at.z, puffs, 0.4, 0.2, 0.4, 0.02);
		level.sendParticles(ParticleTypes.WHITE_ASH, at.x, at.y + 0.3, at.z, puffs * 2, 0.6, 0.3, 0.6, 0.01);
		HydrogenChlorideMist.release(level, at, amount * 2);
	}

	/**
	 * Potassium vapour meets the air (0.122.0): it burns off at once in a lilac flash, potassium's flame colour, with a
	 * puff of white smoke, its oxide, and sets alight anything standing in it. Rubidium's and caesium's (0.128.0) do the
	 * same in theirs.
	 */
	private static void flare(ServerLevel level, Vec3 at, int amount, Vector3f flame) {
		level.playSound(null, at.x, at.y, at.z, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.5f, 1.4f);
		int puffs = Math.max(6, Math.min(48, amount / 10));
		level.sendParticles(new DustParticleOptions(flame, 1.6f), at.x, at.y + 0.3, at.z, puffs, 0.35, 0.25, 0.35, 0);
		level.sendParticles(ParticleTypes.FLAME, at.x, at.y + 0.3, at.z, puffs / 3, 0.25, 0.2, 0.25, 0.01);
		level.sendParticles(ParticleTypes.CLOUD, at.x, at.y + 0.5, at.z, puffs / 4, 0.3, 0.2, 0.3, 0.02);
		AABB flash = new AABB(at.x - 1, at.y - 0.5, at.z - 1, at.x + 1, at.y + 1.5, at.z + 1);
		for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, flash))
			living.setSecondsOnFire(3);
	}

	/** A gas going off into the air: you hear it go, and see a faint shimmer, and that is all. */
	private static void hiss(ServerLevel level, Vec3 at) {
		level.playSound(null, at.x, at.y, at.z, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.25f, 1.8f);
		level.sendParticles(ParticleTypes.CLOUD, at.x, at.y + 0.2, at.z, 2, 0.15, 0.05, 0.15, 0.03);
	}
}
