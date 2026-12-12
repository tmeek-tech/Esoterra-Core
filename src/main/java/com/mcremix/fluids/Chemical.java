package com.mcremix.fluids;

import java.util.function.Supplier;

import javax.annotation.Nullable;

import com.mcremix.heat.HeatLevel;
import com.mcremix.registry.ModFluids;

import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.fluids.FluidStack;

/**
 * The liquids and gases of the chemical works, each with its own still and running textures in its own colours
 * (tools/gen_fluids.py), but for salt, warm and cold water, which are drawn as water is ({@link #waterTint}). A liquid
 * has a block it stands as in the world, and a bucket. A thick one (viscosity 3000 and up) creeps like lava and cannot
 * be swum in; a thin one runs like water. A clear one is drawn see-through. A gas has no bucket and never stands in the
 * world: let loose, it turns at once into whatever it does there ({@link GasBlock}).
 */
public enum Chemical {
	/** Drawn off a Furnace coking coal: black, sticky and slow. Burns off up the chimney when nothing takes it. */
	COAL_TAR("coal_tar", 0xFF1C1814, MapColor.COLOR_BLACK, 1150, 6000, 300, false),
	/**
	 * Given off as the Furnace fires logs into charcoal: thin, pale and clear, methanol, acetone and acetic acid in
	 * water. Distilled, it gives acetone and methanol and leaves vinegar in the flask.
	 */
	WOOD_SPIRIT("wood_spirit", 0xFFD8CCA8, MapColor.SAND, 790, 600, 300, true),
	/** Iron dissolved in chlorine: dark and rusty. Etches the copper off Power Grid's circuit boards. */
	FERRIC_CHLORIDE("ferric_chloride", 0xFF5C3010, MapColor.COLOR_BROWN, 1400, 1200, 300, false),
	/** Electrolysis's poison gas, yellow-green and heavier than air. Let loose, it hangs low as a cloud. */
	CHLORINE("chlorine", 0xFFC4D46C, MapColor.COLOR_LIGHT_GREEN, 3, 13, 300, true, true),
	/** Lye, from electrolysing salt water: clear and faintly milky. Dissolves bauxite. */
	CAUSTIC_SODA("caustic_soda", 0xFFE4ECEC, MapColor.SNOW, 1300, 1500, 300, true),
	/** Bauxite dissolved in hot caustic soda, cloudy orange. Left to cool, it settles out aluminium hydroxide. */
	BAUXITE_LIQUOR("bauxite_liquor", 0xFFC8844E, MapColor.TERRACOTTA_ORANGE, 1250, 1400, 300, false),
	/** Sea water: what a bucket, a pump or a hose pulley takes from an ocean or a beach ({@link WildWater}). */
	SALT_WATER("salt_water", 0xFF3A6EA8, MapColor.WATER, 1025, 1000, 300, true),
	/** Electrolysis's other gas, lighter than air: fuel piped into a Furnace, and let loose, it hisses away harmlessly. */
	HYDROGEN("hydrogen", 0xFFE4ECF8, MapColor.NONE, 0, 9, 300, true, true),
	/** Distilled from wash: clear, with a cool tint. Over hot alumina in a Steel Furnace it gives ethylene. */
	ETHANOL("ethanol", 0xFFE0EAEE, MapColor.SNOW, 789, 1200, 300, true),
	/** The gas ethanol gives off over hot alumina, about as heavy as air. Squeezed in steel, it sets into polyethylene. */
	ETHYLENE("ethylene", 0xFFF0E6D6, MapColor.NONE, 1, 10, 300, true, true),
	/** Cracked from ethylene dichloride in a Steel Furnace: a heavy, sweet-smelling gas that sets into PVC when squeezed. */
	VINYL_CHLORIDE("vinyl_chloride", 0xFFE2DCEA, MapColor.NONE, 2, 11, 300, true, true),
	/**
	 * Given off with vinyl chloride: a choking gas, heavier than air. An Electrolyser splits it back into chlorine and
	 * hydrogen, and it dissolves in water as hydrochloric acid.
	 */
	HYDROGEN_CHLORIDE("hydrogen_chloride", 0xFFE6EAE2, MapColor.NONE, 2, 14, 300, true, true),
	/**
	 * Chlorine and ethylene joined over ferric chloride: a clear, oily liquid that smells sweet. Cracked in a Steel
	 * Furnace, it gives vinyl chloride and hydrogen chloride.
	 */
	ETHYLENE_DICHLORIDE("ethylene_dichloride", 0xFFE8EEDA, MapColor.SNOW, 1253, 800, 300, true),
	/** Hydrogen chloride dissolved in water: clear, with a faint yellow cast. Strips rust. */
	HYDROCHLORIC_ACID("hydrochloric_acid", 0xFFE6E8C4, MapColor.COLOR_YELLOW, 1180, 1700, 300, true),
	/**
	 * Water boiled under pressure in a Pressurizer: hot enough to need pipes rated Warm or better. Piped into a steel
	 * boiler it heats it with no fire, a boiler level for every 10 mB a tick.
	 */
	PRESSURIZED_STEAM("pressurized_steam", 0xFFF2F4F6, MapColor.NONE, 0, 5, 500, true, true),
	/**
	 * What a water cooler gives back, too warm to cool anything more; a radiator chills it into cold water. Poured out,
	 * it is only water ({@link AmbientLiquidBlock}).
	 */
	WARM_WATER("warm_water", 0xFF5A92CC, MapColor.WATER, 988, 550, 323, true),
	/**
	 * Water taken where it snows, or chilled by a radiator: in a water cooler it takes heat twice as fast as water. It
	 * stays cold in buckets, tanks and pipes, but poured out it is only water ({@link AmbientLiquidBlock}).
	 */
	COLD_WATER("cold_water", 0xFF2C5CAE, MapColor.WATER, 1000, 1500, 278, true),
	/**
	 * Ethylene dichloride boiled with caustic soda, which takes its chlorine as salt: a clear, sweet syrup. Mixed half
	 * and half with water, it makes coolant.
	 */
	ETHYLENE_GLYCOL("ethylene_glycol", 0xFFDCECE4, MapColor.SNOW, 1113, 2000, 300, true),
	/**
	 * Glycol and water: bright green, as coolant is dyed so leaks show. In a water cooler it takes heat three times as
	 * fast as water, half again as fast as cold water, and comes out hot; it has to be made, so it is kept going round a
	 * loop of water coolers and radiators rather than poured away (Taran's design).
	 */
	COOLANT("coolant", 0xFF3FCC3C, MapColor.EMERALD, 1070, 1300, 290, true),
	/** What a water cooler gives back for coolant; a radiator cools it back. Poured out, it is only coolant. */
	HOT_COOLANT("hot_coolant", 0xFF8EE07E, MapColor.COLOR_LIGHT_GREEN, 1040, 900, 340, true),
	/**
	 * Salt melted in a crucible: clear, glowing orange with its heat, and Hot, so it needs pipes rated for it. An
	 * Electrolyser splits it into molten sodium and chlorine.
	 */
	MOLTEN_SALT("molten_salt", 0xFFF2A040, MapColor.COLOR_ORANGE, 1556, 1400, 1100, false),
	/**
	 * What molten salt gives at an Electrolyser's cathode: a bright, silvery liquid metal, Warm, that goes up in a bang
	 * and a burst of fire where it touches water ({@link SodiumBlock}). Stirred into titanium tetrachloride in a vat, it
	 * takes the chlorine back as salt.
	 */
	MOLTEN_SODIUM("molten_sodium", 0xFFC0C4CA, MapColor.METAL, 927, 700, 400, false),
	/**
	 * Given off by chlorine run over hot rutile and coke: a heavy, colourless vapour. Let loose, it fumes in damp air
	 * into white smoke and hydrogen chloride; stirred with molten sodium in a vat, it gives up its titanium as sponge.
	 */
	TITANIUM_TETRACHLORIDE("titanium_tetrachloride", 0xFFF4F2E4, MapColor.NONE, 7, 12, 300, true, true),
	/**
	 * What sugar in water ferments into: a cloudy, pale yellow beer with a little ethanol in it. Distilled, it gives the
	 * ethanol and leaves warm water in the flask.
	 */
	WASH("wash", 0xFFDCD2A4, MapColor.SAND, 1010, 1100, 300, true),
	/**
	 * Given off by fermenting and by lime fired in a Furnace: an all but invisible gas, heavier than air. Let loose, it
	 * sinks and pools in low places, and smothers what breathes it ({@link CarbonDioxideCloud}).
	 */
	CARBON_DIOXIDE("carbon_dioxide", 0xFFEEF0F2, MapColor.NONE, 2, 15, 300, true, true),
	/** Wood spirit's lightest cut: thin, clear and quick to boil. Burns in a Steel Furnace. */
	ACETONE("acetone", 0xFFEAF2F6, MapColor.SNOW, 784, 320, 300, true),
	/** Wood alcohol, wood spirit's second cut. Run over hot copper, it gives formaldehyde. */
	METHANOL("methanol", 0xFFE4EEF4, MapColor.SNOW, 792, 590, 300, true),
	/** What wood spirit leaves in the flask: acetic acid in water, a pale amber. Strips copper's patina. */
	VINEGAR("vinegar", 0xFFE0C890, MapColor.SAND, 1010, 1100, 300, true),
	/** Formalin: formaldehyde, really a gas, held dissolved in water. Pressed with phenol, it sets into Bakelite. */
	FORMALDEHYDE("formaldehyde", 0xFFF0F4EC, MapColor.SNOW, 1090, 2000, 300, true),
	/** Coal tar's lightest cut, benzol: a pale yellow oil that smells sweet. Burns in a Steel Furnace. */
	LIGHT_OIL("light_oil", 0xFFD8C47C, MapColor.COLOR_YELLOW, 870, 650, 300, true),
	/** Coal tar's middle cut, reddish brown. Left to stand cool, it grows naphthalene crystals. */
	CARBOLIC_OIL("carbolic_oil", 0xFF7A4A24, MapColor.COLOR_BROWN, 1030, 2500, 300, false),
	/** Carbolic oil with its naphthalene strained off: its phenol is still in it, for caustic soda to wash out. */
	STRAINED_CARBOLIC_OIL("strained_carbolic_oil", 0xFF946038, MapColor.COLOR_BROWN, 1020, 2400, 300, false),
	/** Coal tar's heavy cut, dark brown and oily, that railway sleepers are soaked in. Burns in a Steel Furnace. */
	CREOSOTE("creosote", 0xFF3A2A18, MapColor.COLOR_BROWN, 1080, 2800, 300, false),
	/**
	 * What coal tar leaves in the flask: black, glossy and so thick it barely runs, kept warm, as it sets hard when
	 * cold. Binds Carbon Electrodes and Rutile Briquettes.
	 */
	PITCH("pitch", 0xFF121010, MapColor.COLOR_BLACK, 1250, 20000, 450, false),
	/** Phenol taken into caustic soda: a clear, pale brown watery layer. CO2 bubbled through it frees the phenol. */
	SODIUM_PHENOLATE("sodium_phenolate", 0xFFE2D2BC, MapColor.TERRACOTTA_WHITE, 1100, 1400, 300, true),
	/** Carbolic acid: a clear oil with a faint pink cast, sharp-smelling. Pressed with formaldehyde, it sets into Bakelite. */
	PHENOL("phenol", 0xFFF2E2DC, MapColor.TERRACOTTA_WHITE, 1070, 2800, 300, true),
	/**
	 * Carbolic oil as the steel column draws it, at its section's 200 °C: Warm, so no PVC carries it. A steel condenser
	 * cools it into carbolic oil, which it has to be before it settles out naphthalene ({@link WarmCuts}).
	 */
	HOT_CARBOLIC_OIL("hot_carbolic_oil", 0xFF94582A, MapColor.COLOR_BROWN, 990, 1200, 473, false),
	/** Creosote as the steel column draws it, at 250 °C: soaks timber and burns as creosote does, but no PVC carries it. */
	HOT_CREOSOTE("hot_creosote", 0xFF4C361E, MapColor.COLOR_BROWN, 1030, 1400, 523, false),
	/** Vinegar as it leaves the bottom of a steel column running wood spirit, at 100 °C, steaming a little. */
	HOT_VINEGAR("hot_vinegar", 0xFFE8D098, MapColor.SAND, 960, 700, 373, true),
	/**
	 * Crude oil, from pockets deep in the deepslate (the distillation design, stage 3): black, thick and sticky,
	 * slowing whatever wades through it, and it burns ({@link CrudeOilBlock}). Distilled at Hot, it gives sour gas,
	 * naphtha, kerosene, diesel and heavy oil, and leaves bitumen.
	 */
	CRUDE_OIL("crude_oil", 0xFF1A1918, MapColor.COLOR_BLACK, 870, 4000, 300, false),
	/**
	 * Crude oil's gas, which won't condense: fuel gas carrying hydrogen sulfide, which smells of rotten eggs and is
	 * deadly. Let loose, it poisons what breathes it and flashes at a flame ({@link SourGasCloud}); burnt in a Steel
	 * Furnace, it puffs out sulfur dioxide ({@link SulfurDioxideCloud}).
	 */
	SOUR_GAS("sour_gas", 0xFFE6E2BC, MapColor.NONE, 1, 10, 300, true, true),
	/** Crude oil's lightest cut, a clear, pale straw spirit. Cracked with steam in a Steel Furnace, it gives ethylene. */
	NAPHTHA("naphtha", 0xFFF0E8C8, MapColor.SAND, 720, 450, 300, true),
	/** Paraffin, crude oil's second cut: clear with a faint yellow cast. A diesel engine runs on it, a little weaker. */
	KEROSENE("kerosene", 0xFFEEE8C4, MapColor.SAND, 800, 900, 300, true),
	/** Crude oil's third cut, a clear amber oil: the diesel engine's fuel. */
	DIESEL("diesel", 0xFFD8BC60, MapColor.COLOR_YELLOW, 840, 1500, 300, true),
	/** Crude oil's heaviest cut, a dark brown oil. Left to stand cool, it drops paraffin wax and leaves fuel oil. */
	HEAVY_OIL("heavy_oil", 0xFF40301A, MapColor.COLOR_BROWN, 920, 2800, 300, false),
	/**
	 * What crude oil leaves in the flask: black and so thick it barely runs, kept warm, as it sets hard when cold.
	 * Boiled down in a basin over Searing heat, it cokes into petroleum coke.
	 */
	BITUMEN("bitumen", 0xFF0E0C0A, MapColor.COLOR_BLACK, 1030, 20000, 473, false),
	/** Methane and hydrogen, cracked from naphtha: a clean gas that burns in a Steel Furnace as hot as ethylene. */
	FUEL_GAS("fuel_gas", 0xFFECEEF0, MapColor.NONE, 0, 10, 300, true, true),
	/** What heavy oil leaves when its wax has settled out: a dark, heavy oil, the Steel Furnace's thriftiest fuel. */
	FUEL_OIL("fuel_oil", 0xFF2C2012, MapColor.COLOR_BROWN, 960, 2600, 300, false),
	/** Kerosene as the steel column draws it, at 210 °C: it runs a diesel engine as kerosene does, but no PVC carries it. */
	HOT_KEROSENE("hot_kerosene", 0xFFF2E8B8, MapColor.SAND, 740, 500, 483, true),
	/** Diesel as the steel column draws it, at 300 °C: it runs a diesel engine as diesel does, but no PVC carries it. */
	HOT_DIESEL("hot_diesel", 0xFFE0C468, MapColor.COLOR_YELLOW, 760, 700, 573, true),
	/**
	 * Heavy oil as the steel column draws it, at 375 °C. A steel condenser cools it into heavy oil, which it has to be
	 * before its wax settles out ({@link WarmCuts}).
	 */
	HOT_HEAVY_OIL("hot_heavy_oil", 0xFF54401E, MapColor.COLOR_BROWN, 860, 1200, 648, false),
	/**
	 * Air, as a fan blows it into a Pressurizer for the liquefier (the distillation design, stage 4), and as the
	 * expansion valve sends back what did not turn liquid, to go round again. Let loose, it is only air.
	 */
	AIR("air", 0xFFE8EEF4, MapColor.NONE, 1, 10, 300, true, true),
	/** Air squeezed in a Pressurizer, hot from the squeezing: Warm, so no PVC carries it. A steel condenser on coolant chills it. */
	HOT_COMPRESSED_AIR("hot_compressed_air", 0xFFF4EEE6, MapColor.NONE, 2, 10, 420, true, true),
	/** Squeezed air chilled on coolant, ready for the expansion valve, where a fifth of it turns liquid. */
	COMPRESSED_AIR("compressed_air", 0xFFE2EAF4, MapColor.NONE, 3, 10, 290, true, true),
	/**
	 * Air so cold it is a liquid, pale blue and boiling: what the expansion valve gives. Steel, iron and PVC crack
	 * carrying it ({@link FluidHeat#cryogenic}); poured out, it boils away in a moment, freezing what it touches
	 * ({@link CryogenicLiquidBlock}). The aluminium air column splits it into nitrogen, argon and oxygen.
	 */
	LIQUID_AIR("liquid_air", 0xFFB4D2F2, MapColor.ICE, 870, 180, 80, true),
	/** The air column's top cut, four fifths of the air. Let loose, it smothers what breathes it. */
	NITROGEN("nitrogen", 0xFFE6EAF2, MapColor.NONE, 1, 10, 290, true, true),
	/** Nitrogen squeezed hot in a Pressurizer, for the liquefier, as air is. */
	HOT_COMPRESSED_NITROGEN("hot_compressed_nitrogen", 0xFFF2ECE6, MapColor.NONE, 2, 10, 420, true, true),
	/** Squeezed nitrogen chilled on coolant, for the expansion valve to turn a fifth of into liquid nitrogen. */
	COMPRESSED_NITROGEN("compressed_nitrogen", 0xFFE0E6F0, MapColor.NONE, 3, 10, 290, true, true),
	/**
	 * Nitrogen liquefied, clear with the faintest blue: in a water cooler it cools fastest of all, then boils off as
	 * nitrogen. Piped into the air column's top, it is its reflux. It cracks steel, iron and PVC as liquid air does.
	 */
	LIQUID_NITROGEN("liquid_nitrogen", 0xFFDCE8F6, MapColor.SNOW, 807, 160, 77, true),
	/** The air column's bottom cut, a faint blue gas: piped into a Steel Furnace with its fuel, it burns a level hotter. */
	OXYGEN("oxygen", 0xFFDAE6FA, MapColor.NONE, 1, 10, 290, true, true),
	/** The air column's middle cut: shield gas for the arc furnace, and what argon tubes glow with. It smothers, sinking. */
	ARGON("argon", 0xFFE6E2F0, MapColor.NONE, 2, 10, 290, true, true),
	/** Nitrogen and hydrogen squeezed hot over iron: a sharp-smelling gas, lighter than air, that stings what breathes it. */
	AMMONIA("ammonia", 0xFFEEF0E4, MapColor.NONE, 1, 10, 300, true, true),
	/**
	 * Ammonia burnt with oxygen over hot platinum: a brown, poisonous gas, heavier than air. Water in a vat takes it up
	 * as nitric acid, and caustic soda as sodium nitrite.
	 */
	NITROGEN_DIOXIDE("nitrogen_dioxide", 0xFF8E4C1E, MapColor.COLOR_BROWN, 2, 10, 300, true, true),
	/** Nitrogen dioxide taken up in water: a clear, pale yellow, fuming acid. */
	NITRIC_ACID("nitric_acid", 0xFFF2EEC6, MapColor.COLOR_YELLOW, 1410, 900, 300, true),
	// the dyes and sulfur (the distillation design, stage 5)
	/** Light oil nitrated: a pale yellow oil that smells of bitter almonds. Iron and a little vinegar make it aniline. */
	NITROBENZENE("nitrobenzene", 0xFFEED890, MapColor.COLOR_YELLOW, 1199, 2000, 300, true),
	/** Nitrobenzene reduced over iron: a clear oil that browns as it stands, the start of the coal tar dyes. */
	ANILINE("aniline", 0xFFE2CCAA, MapColor.TERRACOTTA_WHITE, 1022, 2600, 300, true),
	/** Chlorine taken up in caustic soda: a clear, faintly green-yellow liquid. Turns aniline plum. */
	BLEACH("bleach", 0xFFEEF2CC, MapColor.COLOR_LIGHT_GREEN, 1100, 1100, 300, true),
	/** Vinegar with chlorine stirred in: clear and biting. With aniline it gives phenylglycine, for indigo. */
	CHLOROACETIC_ACID("chloroacetic_acid", 0xFFEAEEE0, MapColor.SNOW, 1400, 1500, 300, true),
	/**
	 * Phenylglycine melted with caustic soda: a thick, glowing yellow melt, kept Warm. Left in the open air it turns
	 * blue into indigo, and the caustic soda is given back.
	 */
	INDIGO_MELT("indigo_melt", 0xFFE8C02C, MapColor.GOLD, 1500, 2800, 420, false),
	/**
	 * Aniline diazotised on ice: a pale yellow solution that keeps only cold. Warm, it breaks down into phenol and
	 * nitrogen ({@link DiazoSalts}). Joined to aniline it is aniline yellow; to phenol, orange.
	 */
	DIAZO_SALT("diazo_salt", 0xFFF2EAB0, MapColor.COLOR_YELLOW, 1050, 1100, 275, true),
	/** Nitroaniline diazotised on ice, for para red: a deeper yellow, and it keeps only cold too. */
	NITRO_DIAZO_SALT("nitro_diazo_salt", 0xFFF0D47C, MapColor.COLOR_YELLOW, 1060, 1100, 275, true),
	/** Naphthylamine diazotised on ice, for maroon: a pinkish brown, and it keeps only cold too. */
	NAPHTHYL_DIAZO_SALT("naphthyl_diazo_salt", 0xFFD8B0A0, MapColor.TERRACOTTA_PINK, 1070, 1100, 275, true),
	/** Light oil with chlorine stirred in, in a vat: a clear, oily, tear-stinging liquid. Water makes it benzaldehyde. */
	BENZAL_CHLORIDE("benzal_chloride", 0xFFE4ECDC, MapColor.SNOW, 1254, 1800, 300, true),
	/** The oil of bitter almonds, from benzal chloride and water: half of malachite green. */
	BENZALDEHYDE("benzaldehyde", 0xFFF2EED0, MapColor.SAND, 1044, 1400, 300, true),
	/** Aniline and methanol over hot alumina: a pale yellow oil, the other half of malachite green. */
	DIMETHYLANILINE("dimethylaniline", 0xFFEEE2B4, MapColor.SAND, 956, 1300, 300, true),
	/**
	 * Oil of vitriol: sulfur trioxide taken up in water or in more of itself. Clear, heavy and oily; poured out, it strips
	 * rust and patina as hydrochloric acid does.
	 */
	SULFURIC_ACID("sulfuric_acid", 0xFFF0F0E4, MapColor.SNOW, 1830, 2600, 300, true),
	/**
	 * Burnt sulfur: a choking gas, heavier than air, that kills plants ({@link SulfurDioxideCloud}). Over the platinum
	 * gauze it becomes sulfur trioxide.
	 */
	SULFUR_DIOXIDE("sulfur_dioxide", 0xFFE4E2DA, MapColor.NONE, 3, 12, 300, true, true),
	/** Sulfur dioxide over hot platinum: a white, fuming gas that water takes up as sulfuric acid, fogging as it does. */
	SULFUR_TRIOXIDE("sulfur_trioxide", 0xFFF4F2EC, MapColor.NONE, 3, 12, 300, true, true),
	/**
	 * What sour gas carries and the Claus wash strips out: a deadly gas, heavier than air, that smells of rotten eggs
	 * and numbs the sense of smell when it is strong ({@link HydrogenSulfideCloud}). Burnt over alumina it gives sulfur.
	 */
	HYDROGEN_SULFIDE("hydrogen_sulfide", 0xFFECEAD2, MapColor.NONE, 2, 11, 300, true, true),
	/** Soda ash solution that has soaked up sour gas's hydrogen sulfide: murky and yellow-green. A still strips it. */
	FOUL_SODA("foul_soda", 0xFFC8CC8C, MapColor.COLOR_LIGHT_GREEN, 1110, 1200, 300, false),
	/** Soda ash in water: clear and faintly milky. In a vat it soaks the hydrogen sulfide out of sour gas. */
	SODA_ASH_SOLUTION("soda_ash_solution", 0xFFE8EEEC, MapColor.SNOW, 1100, 1100, 300, true),
	/**
	 * What hydrogen sulfide burnt over alumina gives: a clear, orange-yellow melt, Warm, so no PVC carries it. It sets
	 * into sulfur as it cools, in a basin or vat, and poured out into a block of sulfur ({@link MoltenSulfurBlock}).
	 */
	MOLTEN_SULFUR("molten_sulfur", 0xFFF0A818, MapColor.COLOR_ORANGE, 1800, 1500, 403, false),
	/** Nitric and sulfuric acid together: nitrates four times as fast, and the sulfuric acid comes back after. */
	MIXED_ACID("mixed_acid", 0xFFF2EED2, MapColor.COLOR_YELLOW, 1600, 2000, 300, true),
	/** Naphthalene heated in sulfuric acid: a brown, syrupy acid that melts with caustic soda into naphthol. */
	NAPHTHALENESULFONIC_ACID("naphthalenesulfonic_acid", 0xFFB48A5A, MapColor.COLOR_BROWN, 1440, 2400, 300, false),
	// Power Grid's parts made as real ones are (0.40.0, Taran)
	/**
	 * Crude silicon worked by hydrogen chloride in a Steel Furnace: a clear, thin liquid that boils just under blood
	 * heat, still carrying the iron the silicon brought with it as ferric chloride. A still takes the iron out.
	 */
	CRUDE_TRICHLOROSILANE("crude_trichlorosilane", 0xFFDCD6C2, MapColor.SNOW, 1340, 350, 300, true),
	/** Trichlorosilane distilled clean: water-clear. Run with hydrogen through a Blazing Steel Furnace, it lays down polysilicon. */
	TRICHLOROSILANE("trichlorosilane", 0xFFEEF0EC, MapColor.SNOW, 1340, 330, 300, true),
	/**
	 * Eighteen parts in a million of the air, too light to condense in the air column: drawn off its very top a drop at a
	 * time. Sealed in a bulb, it glows red-orange. Let loose, it hisses away harmlessly.
	 */
	NEON("neon", 0xFFF2E6DE, MapColor.NONE, 0, 9, 290, true, true),
	// the rocket (0.46.0): oxygen liquefied as air and nitrogen are, the oxidiser a rocket engine burns kerosene in
	/** Oxygen squeezed hot in a Pressurizer, for the liquefier, as air and nitrogen are. */
	HOT_COMPRESSED_OXYGEN("hot_compressed_oxygen", 0xFFF0EAE8, MapColor.NONE, 2, 10, 420, true, true),
	/** Squeezed oxygen chilled on coolant, for the expansion valve to turn a fifth of into liquid oxygen. */
	COMPRESSED_OXYGEN("compressed_oxygen", 0xFFDAE4F6, MapColor.NONE, 3, 10, 290, true, true),
	/**
	 * Oxygen liquefied at 90 K: a clear pale blue, heavier than water, and what a rocket engine burns its kerosene in.
	 * It cracks steel, iron and PVC as liquid air does, and poured out it boils away into oxygen.
	 */
	LIQUID_OXYGEN("liquid_oxygen", 0xFF96BEEE, MapColor.COLOR_LIGHT_BLUE, 1141, 190, 90, true),
	// the off-roader (0.48.0): its tyres' rubber
	/** The milky sap a tree tap drips from a living jungle tree. Vinegar sets it into raw rubber. */
	LATEX("latex", 0xFFF2EEE2, MapColor.SNOW, 980, 1800, 300, false),
	// the blast furnace (0.53.0)
	/**
	 * What a blast furnace gives off at its top, 800 mB for every coke it burns: mostly nitrogen, with a quarter carbon
	 * monoxide. A lean fuel, Warm as it leaves the top: hot blast stoves burn it, and a Steel Furnace up to Hot. Let
	 * loose it is a faint grey cloud that poisons and flashes at a flame ({@link BlastFurnaceGasCloud}).
	 */
	BLAST_FURNACE_GAS("blast_furnace_gas", 0xFFD6D4CE, MapColor.NONE, 1, 10, 450, true, true),
	/** Air heated to 1,100 °C through a hot blast stove's bricks: Searing, so only steel pipes and pumps carry it. */
	HOT_BLAST("hot_blast", 0xFFF6E4CE, MapColor.NONE, 1, 10, 1373, true, true),
	// the rocket's upgrades (0.54.0): hydrogen liquefied for a second fuel, and helium-3 from the moon's dust
	/** Hydrogen squeezed hot in a Pressurizer, for the liquefier, as air, nitrogen and oxygen are. */
	HOT_COMPRESSED_HYDROGEN("hot_compressed_hydrogen", 0xFFF2EEEA, MapColor.NONE, 1, 9, 420, true, true),
	/**
	 * Squeezed hydrogen chilled on coolant. Let through an expansion valve it warms rather than cools, as hydrogen
	 * does above about 200 K, so the valve takes it only with liquid nitrogen chilling it first.
	 */
	COMPRESSED_HYDROGEN("compressed_hydrogen", 0xFFE6EEF8, MapColor.NONE, 1, 9, 290, true, true),
	/**
	 * Hydrogen liquefied at 20 K: water-clear and so light that a tank of it weighs a fifteenth of one of kerosene. A
	 * rocket engine burns it in liquid oxygen, getting more from each kilogram than from kerosene. It boils off in its
	 * tank as it waits, and spilt, it boils away in a moment into hydrogen.
	 */
	LIQUID_HYDROGEN("liquid_hydrogen", 0xFFEAF2FA, MapColor.SNOW, 71, 20, 20, true),
	/**
	 * Helium with one neutron short: the moon's dust holds it from billions of years of the solar wind, and a
	 * Furnace firing the dust Blazing drives it out. It fuels the fusion heater.
	 */
	HELIUM_3("helium_3", 0xFFF4EEF6, MapColor.NONE, 0, 9, 290, true, true),
	// gasoline engines (0.55.0)
	/**
	 * Naphtha reformed over alumina in a Steel Furnace at Hot, giving off hydrogen, as refineries make high-octane
	 * gasoline (Taran's card): a clear, pale orange spirit, what a gasoline engine runs on at its full power.
	 */
	GASOLINE("gasoline", 0xFFF0A860, MapColor.COLOR_ORANGE, 745, 400, 300, true),
	// synthetic rubber (0.71.0)
	/**
	 * Ethanol run over the zinc catalyst at Hot, giving off hydrogen, as Lebedev first made it in 1932: a colourless gas
	 * twice as heavy as air. Squeezed with a touch of molten sodium it sets into polybutadiene, a synthetic rubber. Let
	 * loose, it sinks and flashes at a flame ({@link ButadieneCloud}).
	 */
	BUTADIENE("butadiene", 0xFFEEEAE0, MapColor.NONE, 2, 10, 300, true, true),
	// silicon wafers (0.116.0)
	/**
	 * Fluorite worked with sulfuric acid in a heated basin, the hydrogen fluoride taken up in water: water-clear, and it
	 * eats glass, so it is kept in steel and plastic. It etches the windows an etched wafer's oxide is opened in. A
	 * windowed pipe or lab glass holding it is etched through in seconds ({@link Etching}).
	 */
	HYDROFLUORIC_ACID("hydrofluoric_acid", 0xFFE8F0EC, MapColor.SNOW, 1150, 1000, 300, true),
	/**
	 * A wafer's light-sensitive coat: phenol and formaldehyde stirred into a novolac resin with a naphthyl diazo salt
	 * for the part light changes, thinned with acetone, as the first positive resists were. A clear amber varnish.
	 */
	PHOTORESIST("photoresist", 0xFFC8822E, MapColor.COLOR_ORANGE, 1050, 2200, 300, true),
	// the old metals (0.121.0, the element goal's first stage): what roasting cinnabar and arsenopyrite gives off
	/**
	 * Quicksilver, the one metal that is liquid at room temperature: bright, so heavy that iron floats on it, and as
	 * runny as water. Roasting cinnabar drives it off as a vapour, which a steel condenser turns back into it.
	 */
	MERCURY("mercury", 0xFFBEC2C8, MapColor.METAL, 13534, 1530, 300, false),
	/**
	 * Mercury boiled off cinnabar roasting in a Furnace, Warm: unseen in life, a faint shimmer here. A steel condenser
	 * turns it into mercury; let loose it sinks and poisons whatever breathes it ({@link MercuryVapourCloud}).
	 */
	MERCURY_VAPOUR("mercury_vapour", 0xFFD6DAE0, MapColor.NONE, 9, 12, 600, true, true),
	/**
	 * White arsenic, arsenic trioxide, as a fume off arsenopyrite roasting in a Furnace, Warm. A steel condenser
	 * settles it out as white arsenic powder; let loose it is a sinking white smoke that poisons and kills plants, as
	 * old arsenic works' smoke did ({@link ArsenicFumeCloud}).
	 */
	ARSENIC_FUMES("arsenic_fumes", 0xFFECEAE4, MapColor.NONE, 17, 12, 600, true, true),
	// the earths (0.122.0, the element goal's second stage): what the sea leaves after its salt, the chlorides the
	// Electrolyser splits into magnesium, calcium, strontium and barium, and potassium
	/**
	 * What salt water boiled down leaves beside its salt: a bitter, faintly yellow brine thick with magnesium chloride,
	 * the nigari Japanese tofu makers set their tofu with. Slaked lime stirred into it brings down magnesium hydroxide.
	 */
	BITTERN("bittern", 0xFFE4DEB8, MapColor.SAND, 1250, 1600, 300, true),
	/** Magnesium chloride melted Hot (714 °C) in a crucible: a clear melt glowing a dull orange, which an Electrolyser splits. */
	MOLTEN_MAGNESIUM_CHLORIDE("molten_magnesium_chloride", 0xFFE8803A, MapColor.COLOR_ORANGE, 1680, 1400, 1000, false),
	/** Calcium chloride melted Hot (772 °C): a clear melt glowing orange. */
	MOLTEN_CALCIUM_CHLORIDE("molten_calcium_chloride", 0xFFEE9240, MapColor.COLOR_ORANGE, 2085, 1400, 1060, false),
	/** Strontium chloride melted Hot (874 °C): a clear melt glowing a brighter orange. */
	MOLTEN_STRONTIUM_CHLORIDE("molten_strontium_chloride", 0xFFF2A448, MapColor.COLOR_ORANGE, 2730, 1400, 1160, false),
	/** Barium chloride melted Hot (962 °C), as hot as a crucible over Hot heat goes: a clear melt glowing yellow-orange. */
	MOLTEN_BARIUM_CHLORIDE("molten_barium_chloride", 0xFFF6B652, MapColor.COLOR_ORANGE, 3170, 1400, 1250, false),
	/**
	 * Potassium boiled out of sylvite by molten sodium in a Steel Furnace (it boils at 759 °C, under the furnace's
	 * Searing heat): a hot vapour that a steel condenser turns into molten potassium. Let loose, it burns off in the air
	 * in a lilac flash.
	 */
	POTASSIUM_VAPOUR("potassium_vapour", 0xFFD8C4EC, MapColor.NONE, 2, 12, 1100, true, true),
	/**
	 * Potassium, condensed out of its vapour: a soft, bright metal that melts at 63 °C, kept Warm as molten sodium is,
	 * and fiercer than sodium where it touches water, going up in a lilac flame ({@link SodiumBlock}).
	 */
	MOLTEN_POTASSIUM("molten_potassium", 0xFFC7C9D4, MapColor.METAL, 828, 500, 380, false),
	// salts and air (0.123.0, the element goal's third stage): bromine out of bittern, iodine out of kelp ash, and the
	// air column's heavy cut, krypton and xenon
	/**
	 * Bittern with chlorine stirred through it in a vat: the chlorine takes the bromide's place and frees the bromine,
	 * which turns the liquor orange. Boiled in a still at Warm, the bromine comes over first.
	 */
	BROMINE_LIQUOR("bromine_liquor", 0xFFE6A040, MapColor.COLOR_ORANGE, 1250, 1600, 300, true),
	/**
	 * Bromine, one of the two elements liquid at room temperature: dark red-brown, three times as heavy as water, and
	 * fuming a choking red-brown vapour, which its name (Greek for stench) is for. Spilt, it fumes away as a heavy cloud
	 * ({@link BromineBlock}, {@link BromineCloud}), and aluminium carrying it burns through ({@link FluidHeat#attacks}).
	 */
	BROMINE("bromine", 0xFF7A200E, MapColor.TERRACOTTA_RED, 3102, 940, 300, false),
	/** Bromine liquor once its bromine has boiled off: bittern again, still rich in magnesium, but no bromine. */
	SPENT_BITTERN("spent_bittern", 0xFFDCD6C0, MapColor.SAND, 1240, 1500, 300, true),
	/**
	 * Kelp ash soaked in water: a murky olive liquor of the sea's salts the kelp gathered, iodide among them. Heated
	 * with sulfuric acid, it gives off iodine as a violet vapour.
	 */
	KELP_LIQUOR("kelp_liquor", 0xFF948C54, MapColor.COLOR_BROWN, 1100, 1100, 300, true),
	/**
	 * The air column's heavy cut: krypton and xenon, which boil well above oxygen and so gather in the bottom of the column,
	 * drawn off liquid from under it. An air column of its own splits it.
	 */
	CRUDE_KRYPTON("crude_krypton", 0xFFE4E0F0, MapColor.SNOW, 2410, 400, 120, true),
	/** Krypton, about a millionth of the air: a heavy gas that does next to nothing, glowing white in a discharge tube. */
	KRYPTON("krypton", 0xFFE8E4F2, MapColor.NONE, 4, 10, 290, true, true),
	/** Xenon, about a ten-millionth of the air: heavier still, glowing blue in a discharge tube. */
	XENON("xenon", 0xFFE0E6F6, MapColor.NONE, 6, 10, 290, true, true),
	// the refinery leftovers (0.124.0, the element goal's fourth stage): what the Bayer, zinc and acid works and gold
	// quartz leave, out of which vanadium, gallium, cadmium, germanium, indium, selenium, thallium and tellurium come
	/**
	 * Bauxite liquor once its aluminium hydroxide has settled out: caustic soda again, browned by the bauxite's humus
	 * and carrying its gallium round and round. It dissolves bauxite as caustic soda does, and an Electrolyser plates
	 * the gallium out of it.
	 */
	SPENT_LIQUOR("spent_liquor", 0xFFD6B07A, MapColor.TERRACOTTA_YELLOW, 1250, 1400, 300, true),
	/** Water that has leached roasted vanadium slag: sodium vanadate, a clear yellow. */
	VANADATE_LIQUOR("vanadate_liquor", 0xFFE8C244, MapColor.COLOR_YELLOW, 1100, 1100, 300, true),
	/** Zinc calcine dissolved in sulfuric acid: zinc sulfate, faintly green with the calcine's iron and cadmium. */
	ZINC_LIQUOR("zinc_liquor", 0xFFCAD6BA, MapColor.COLOR_LIGHT_GREEN, 1300, 1300, 300, true),
	/** Zinc liquor with its cadmium cemented out by zinc dust: what an Electrolyser plates zinc out of. */
	PURIFIED_ZINC_LIQUOR("purified_zinc_liquor", 0xFFE4EAE8, MapColor.SNOW, 1300, 1300, 300, true),
	/** The zinc leach residue in hydrochloric acid: a yellow-brown iron chloride carrying germanium and indium. */
	RESIDUE_LIQUOR("residue_liquor", 0xFFC6942E, MapColor.TERRACOTTA_ORANGE, 1250, 1200, 300, true),
	/** Germanium chloride, the still's first cut of residue liquor (it boils at 86 °C): a colourless liquid that fumes. */
	GERMANIUM_CHLORIDE("germanium_chloride", 0xFFEEF0F0, MapColor.SNOW, 1880, 800, 300, true),
	/** What the still leaves of residue liquor: indium chloride, with the iron, in water. */
	INDIUM_LIQUOR("indium_liquor", 0xFFE2CE90, MapColor.SAND, 1200, 1100, 300, true),
	/**
	 * Selenium dioxide, given off by acid sludge fired Hot: a yellow-green vapour with a sour stench. Sulfur dioxide and
	 * water bring it down as red selenium; let loose, it sinks and poisons ({@link SeleniumDioxideCloud}).
	 */
	SELENIUM_DIOXIDE("selenium_dioxide", 0xFFD6DE9E, MapColor.NONE, 5, 12, 600, true, true),
	/** Telluride frit leached with water: sodium telluride, a clear wine red, which the air turns into tellurium. */
	TELLURIDE_LIQUOR("telluride_liquor", 0xFF8C3C6C, MapColor.COLOR_PURPLE, 1150, 1100, 300, true),
	// the refinery leftovers' uses (0.125.0): the vanadium flow battery's electrolyte
	/**
	 * Vanadium oxide dissolved in sulfuric acid, sulfur dioxide bringing it down to vanadyl sulfate: a clear blue acid,
	 * vanadium(IV). A Flow Cell between two tanks of it charges it, the negative side's going green and then violet,
	 * the positive side's yellow, and gives the power back ({@link com.mcremix.flow.FlowCellBlock}).
	 */
	VANADIUM_ELECTROLYTE("vanadium_electrolyte", 0xFF2A5FC4, MapColor.COLOR_BLUE, 1350, 2400, 300, true),
	// the platinum metals (0.126.0, the element goal's fifth stage): aqua regia, the liquors crude platinum gives in it,
	// the black residue's tetroxides, and the methane a palladium membrane parts from fuel gas
	/**
	 * Aqua regia: one part nitric acid to three of hydrochloric, a clear orange that fumes. It dissolves gold and
	 * platinum, which neither acid can alone: the nitric acid takes the metal and the chloride holds it.
	 */
	AQUA_REGIA("aqua_regia", 0xFFE89A3C, MapColor.COLOR_ORANGE, 1200, 1100, 300, true),
	/** Crude platinum dissolved in aqua regia: chloroplatinic acid, orange-red, with the palladium and rhodium in it. */
	PLATINUM_LIQUOR("platinum_liquor", 0xFFCC6626, MapColor.COLOR_ORANGE, 1300, 1200, 300, true),
	/** Platinum liquor once ammonium chloride has brought its platinum down: palladium's, a browner red. */
	PALLADIUM_LIQUOR("palladium_liquor", 0xFFA4562E, MapColor.COLOR_BROWN, 1250, 1150, 300, true),
	/** What ammonia leaves of palladium liquor: rhodium chloride, rose-red, the colour rhodium is named for. */
	RHODIUM_LIQUOR("rhodium_liquor", 0xFFC4466A, MapColor.COLOR_PINK, 1200, 1100, 300, true),
	/**
	 * Osmium tetroxide, which chlorine drives out of the fused black residue: a faintly yellow vapour nine times as
	 * heavy as air that reeks sharply, as chlorine does. Let loose, it sinks, and what breathes it is blinded a while,
	 * as it clouds the eye ({@link OsmiumTetroxideCloud}). Hydrogen in a Steel Furnace leaves osmium of it.
	 */
	OSMIUM_TETROXIDE("osmium_tetroxide", 0xFFEEE8B8, MapColor.NONE, 9, 12, 300, true, true),
	/**
	 * Ruthenium tetroxide, which comes off with osmium's: a golden vapour that stings, and breaks down into black
	 * ruthenium oxide on what it meets ({@link RutheniumTetroxideCloud}). Hydrogen in a Steel Furnace leaves ruthenium.
	 */
	RUTHENIUM_TETROXIDE("ruthenium_tetroxide", 0xFFE6B652, MapColor.NONE, 6, 12, 300, true, true),
	/**
	 * Methane: what a palladium membrane leaves of fuel gas once the hydrogen has gone through. A clean gas that burns
	 * in a Steel Furnace as hot as fuel gas; let loose, it flashes at a flame as fuel gas does ({@link FuelGasCloud}).
	 */
	METHANE("methane", 0xFFEAEEF0, MapColor.NONE, 0, 10, 300, true, true),
	// ---------------------------------------------------------------- the hard metals (0.127.0, gen_hard_metals)
	/**
	 * Carbon monoxide: carbon dioxide run over Blazing coke in a Steel Furnace gives twice its volume of it. A gas with
	 * no colour and no smell that takes nickel up, cold, as nickel carbonyl, and gives it back over heat. Let loose, it
	 * slows and weakens what breathes it, with nothing to warn of it ({@link CarbonMonoxideCloud}).
	 */
	CARBON_MONOXIDE("carbon_monoxide", 0xFFECEEF0, MapColor.NONE, 1, 10, 300, true, true),
	/**
	 * Nickel carbonyl: crude nickel stirred with carbon monoxide in a vat goes off as this, a colourless vapour that
	 * lays its nickel down on anything Warm and gives the carbon monoxide back. Six times as heavy as air, with a musty
	 * smell, and one of the deadliest gases there is: it does little at first and a great deal later
	 * ({@link NickelCarbonylCloud}).
	 */
	NICKEL_CARBONYL("nickel_carbonyl", 0xFFF2EFE0, MapColor.NONE, 6, 10, 300, true, true),
	/**
	 * Fluorine: split out of potassium bifluoride in a nickel vat. A pale yellow gas, the most reactive element there
	 * is: it eats every pipe, pump and tank but nickel's ({@link FluidHeat#attacks}) and glass ({@link Etching}), and
	 * let loose it burns what breathes it and sets alight what burns ({@link FluorineCloud}).
	 */
	FLUORINE("fluorine", 0xFFF2EEA6, MapColor.NONE, 1, 10, 300, true, true),
	/**
	 * What roasting molybdenite gives off: sulfur dioxide carrying a little rhenium oxide, which water in a vat takes
	 * up. Let loose, it chokes as sulfur dioxide does.
	 */
	MOLYBDENITE_FUMES("molybdenite_fumes", 0xFFE6E2CC, MapColor.NONE, 3, 12, 300, true, true),
	/** A manganese nodule leached in hot sulfuric acid: manganese sulfate, the palest pink. */
	MANGANESE_LIQUOR("manganese_liquor", 0xFFF0D2D8, MapColor.COLOR_PINK, 1150, 1050, 300, true),
	/** Cobalt residue leached in hot sulfuric acid: cobalt sulfate, a clear rose red. */
	COBALT_LIQUOR("cobalt_liquor", 0xFFD0506E, MapColor.COLOR_PINK, 1150, 1050, 300, true),
	/** Molybdenite's fumes taken up in water: perrhenic acid, all but colourless, with the rhenium in it. */
	RHENIUM_LIQUOR("rhenium_liquor", 0xFFEDE9D2, MapColor.SNOW, 1050, 1000, 300, true),
	/**
	 * Potassium fluoride melted into hydrofluoric acid: potassium bifluoride, a clear melt at about 85 °C that fluorine
	 * is split out of, eating glass as the acid does.
	 */
	POTASSIUM_BIFLUORIDE("potassium_bifluoride", 0xFFE6EEE6, MapColor.SNOW, 2000, 1400, 360, true),
	// the pegmatites (0.128.0, the element goal's seventh stage): lithium out of spodumene, rubidium and caesium out of
	// lepidolite and pollucite, and the lithium cell's electrolyte
	/**
	 * Roasted spodumene stirred into hot sulfuric acid: lithium sulfate, clear, the rock left behind. Soda ash brings
	 * its lithium down as the carbonate; what lepidolite's liquor leaves when its alum is out is the same.
	 */
	LITHIUM_LIQUOR("lithium_liquor", 0xFFE8EEF0, MapColor.SNOW, 1100, 1050, 300, true),
	/**
	 * Lepidolite in hot sulfuric acid: the sulfates of its lithium, potassium, rubidium and caesium, and its aluminium,
	 * a faint lilac. Let stand, the alum of the heavy alkalis crystallises out of it as it cools.
	 */
	LEPIDOLITE_LIQUOR("lepidolite_liquor", 0xFFE8DEEC, MapColor.COLOR_PINK, 1150, 1050, 300, true),
	/** Pollucite in hot sulfuric acid: caesium alum, the least soluble alum there is, so the first out as it cools. */
	POLLUCITE_LIQUOR("pollucite_liquor", 0xFFECEAE2, MapColor.SNOW, 1150, 1050, 300, true),
	/**
	 * Mixed alum dissolved again in hot water. Let stand, rubidium alum crystallises out ahead of potassium's, the less
	 * soluble of the two, as rubidium was won from lepidolite's alums by crystallising them over and over.
	 */
	ALUM_LIQUOR("alum_liquor", 0xFFEEEEEA, MapColor.SNOW, 1080, 1000, 300, true),
	/** Rubidium alum and slaked lime in water: rubidium hydroxide, its aluminium and sulfate left as solids. */
	RUBIDIUM_HYDROXIDE("rubidium_hydroxide", 0xFFEDEFEF, MapColor.SNOW, 1150, 1000, 300, true),
	/** Caesium alum and slaked lime in water: caesium hydroxide, the strongest of the alkalis. */
	CAESIUM_HYDROXIDE("caesium_hydroxide", 0xFFEFEFEC, MapColor.SNOW, 1200, 1000, 300, true),
	/**
	 * Lithium chloride melted: it melts at 605 °C, so pipes need to stand Hot, and the Electrolyser splits it into
	 * molten lithium and chlorine as it splits molten salt.
	 */
	MOLTEN_LITHIUM_CHLORIDE("molten_lithium_chloride", 0xFFF08A3C, MapColor.COLOR_ORANGE, 1500, 1400, 900, false),
	/**
	 * Rubidium boiled out of its chloride by molten calcium in a Steel Furnace (it boils at 688 °C, under the furnace's
	 * Searing heat): a steel condenser turns it into molten rubidium. Let loose, it burns off at once in a red-violet
	 * flash.
	 */
	RUBIDIUM_VAPOUR("rubidium_vapour", 0xFFE2C8E6, MapColor.NONE, 3, 12, 1000, true, true),
	/** Caesium boiled out the same way (it boils at 671 °C): let loose, it burns off in a blue-violet flash. */
	CAESIUM_VAPOUR("caesium_vapour", 0xFFD2D0F0, MapColor.NONE, 5, 12, 1000, true, true),
	/**
	 * Rubidium, condensed out of its vapour: it melts at 39 °C, so it runs in any pipe. Poured out it catches fire in
	 * the air, and in water it goes off harder than potassium, in a red-violet flame ({@link AlkaliMetalBlock}).
	 */
	MOLTEN_RUBIDIUM("molten_rubidium", 0xFFC9C7CF, MapColor.METAL, 1460, 600, 320, false),
	/**
	 * Caesium, condensed out of its vapour: the softest metal, pale gold, melting at 28 °C. Poured out it catches fire
	 * in the air, and in water it goes off hard enough to break blocks ({@link AlkaliMetalBlock}).
	 */
	MOLTEN_CAESIUM("molten_caesium", 0xFFDAC28E, MapColor.GOLD, 1840, 650, 310, false),
	/**
	 * Red phosphorus burned in fluorine in a nickel vat: a heavy colourless gas that fumes white in damp air as it
	 * breaks down into hydrogen fluoride ({@link PhosphorusPentafluorideCloud}).
	 */
	PHOSPHORUS_PENTAFLUORIDE("phosphorus_pentafluoride", 0xFFEEF0EE, MapColor.NONE, 4, 10, 300, true, true),
	/**
	 * Ethylene and oxygen run over silver in a Steel Furnace at Warm: a sweet-smelling gas, half again as heavy as air,
	 * that burns as readily as ethylene and makes whoever breathes it sick ({@link EthyleneOxideCloud}).
	 */
	ETHYLENE_OXIDE("ethylene_oxide", 0xFFF0F0EC, MapColor.NONE, 2, 10, 300, true, true),
	/** Ethylene oxide and carbon dioxide in a vat: a clear, oily solvent that melts at 36 °C. */
	ETHYLENE_CARBONATE("ethylene_carbonate", 0xFFF2F2EE, MapColor.SNOW, 1320, 1900, 320, true),
	/**
	 * Lithium hexafluorophosphate dissolved in ethylene carbonate: the electrolyte of a lithium cell, which carries
	 * lithium between its plates and nothing else.
	 */
	LITHIUM_ELECTROLYTE("lithium_electrolyte", 0xFFEDEEDC, MapColor.SNOW, 1300, 2000, 300, true),

	// ------------------------------------------------------------------------------------------------ the rare earths (0.129.0)

	/**
	 * Cracked monazite taken up in hydrochloric acid: the light rare earths' chlorides, cerium's among them, a faint
	 * pinkish grey.
	 */
	MONAZITE_LIQUOR("monazite_liquor", 0xFFEDE5E2, MapColor.SNOW, 1150, 1100, 300, true),
	/** Monazite's liquor once bleach has taken its cerium out: lanthanum, praseodymium, neodymium, samarium, gadolinium. */
	LIGHT_RARE_EARTH_LIQUOR("light_rare_earth_liquor", 0xFFE6E0EA, MapColor.SNOW, 1150, 1100, 300, true),
	/** Cracked xenotime taken up in sulfuric acid: yttrium and the heavy rare earths, a faint warm yellow. */
	HEAVY_RARE_EARTH_LIQUOR("heavy_rare_earth_liquor", 0xFFF0E8D8, MapColor.SAND, 1150, 1100, 300, true),
	/** Zirconium tetrachloride in water, hafnium's few parts in fifty with it. */
	ZIRCONIUM_LIQUOR("zirconium_liquor", 0xFFEEF0EC, MapColor.SNOW, 1150, 1100, 300, true),
	/** Columbite taken up in hydrofluoric acid: niobium and tantalum fluorides, yellowed by the iron. */
	COLUMBITE_LIQUOR("columbite_liquor", 0xFFE6DEC2, MapColor.SAND, 1200, 1150, 300, true),
	/** Red mud taken up in hydrochloric acid: rusty with its iron, and carrying a trace of scandium. */
	RED_MUD_LIQUOR("red_mud_liquor", 0xFFB8653E, MapColor.TERRACOTTA_ORANGE, 1200, 1200, 300, true),
	/** Lanthanum's chloride in water, as the separation bank parts it out. */
	LANTHANUM_LIQUOR("lanthanum_liquor", 0xFFEEEEEA, MapColor.SNOW, 1150, 1100, 300, true),
	/** Praseodymium's chloride in water, as the separation bank parts it out: praseodymium's chloride is leek green. */
	PRASEODYMIUM_LIQUOR("praseodymium_liquor", 0xFFCFE8AA, MapColor.COLOR_LIGHT_GREEN, 1150, 1100, 300, true),
	/**
	 * Neodymium's chloride in water, as the separation bank parts it out: neodymium's is lilac, and pinker in daylight than in lamplight.
	 */
	NEODYMIUM_LIQUOR("neodymium_liquor", 0xFFD9C2E2, MapColor.COLOR_PINK, 1150, 1100, 300, true),
	/** Samarium's chloride in water, as the separation bank parts it out. */
	SAMARIUM_LIQUOR("samarium_liquor", 0xFFF0E8BC, MapColor.SAND, 1150, 1100, 300, true),
	/** Gadolinium's chloride in water, as the separation bank parts it out. */
	GADOLINIUM_LIQUOR("gadolinium_liquor", 0xFFEEEEEE, MapColor.SNOW, 1150, 1100, 300, true),
	/** Terbium's chloride in water, as the separation bank parts it out. */
	TERBIUM_LIQUOR("terbium_liquor", 0xFFF0EBE8, MapColor.SNOW, 1150, 1100, 300, true),
	/** Dysprosium's chloride in water, as the separation bank parts it out. */
	DYSPROSIUM_LIQUOR("dysprosium_liquor", 0xFFEBEFC6, MapColor.SAND, 1150, 1100, 300, true),
	/** Holmium's chloride in water, as the separation bank parts it out: holmium's is a warm yellow. */
	HOLMIUM_LIQUOR("holmium_liquor", 0xFFF0E2B6, MapColor.SAND, 1150, 1100, 300, true),
	/** Erbium's chloride in water, as the separation bank parts it out: erbium's is rose pink. */
	ERBIUM_LIQUOR("erbium_liquor", 0xFFF2D2DC, MapColor.COLOR_PINK, 1150, 1100, 300, true),
	/** Thulium's chloride in water, as the separation bank parts it out. */
	THULIUM_LIQUOR("thulium_liquor", 0xFFDAEBDA, MapColor.COLOR_LIGHT_GREEN, 1150, 1100, 300, true),
	/** Ytterbium's chloride in water, as the separation bank parts it out. */
	YTTERBIUM_LIQUOR("ytterbium_liquor", 0xFFEEEEE8, MapColor.SNOW, 1150, 1100, 300, true),
	/** Lutetium's chloride in water, as the separation bank parts it out. */
	LUTETIUM_LIQUOR("lutetium_liquor", 0xFFEDEEF0, MapColor.SNOW, 1150, 1100, 300, true),
	/** Yttrium's chloride in water, as the separation bank parts it out. */
	YTTRIUM_LIQUOR("yttrium_liquor", 0xFFEFF0F0, MapColor.SNOW, 1150, 1100, 300, true),
	/** Scandium's chloride in water, as the separation bank parts it out. */
	SCANDIUM_LIQUOR("scandium_liquor", 0xFFEFEFEC, MapColor.SNOW, 1150, 1100, 300, true),
	/** Hafnium's chloride in water, as the separation bank parts it out. */
	HAFNIUM_LIQUOR("hafnium_liquor", 0xFFEEEEF0, MapColor.SNOW, 1150, 1100, 300, true),
	/** Niobium's fluoride in water, as the separation bank parts it out of columbite's liquor. */
	NIOBIUM_LIQUOR("niobium_liquor", 0xFFEDEFEA, MapColor.SNOW, 1150, 1100, 300, true),
	/** Tantalum's fluoride in water, as the separation bank parts it out of columbite's liquor. */
	TANTALUM_LIQUOR("tantalum_liquor", 0xFFEEEDEF, MapColor.SNOW, 1150, 1100, 300, true),
	/**
	 * The column's warm kerosene washed with caustic soda: the naphthenic acids in it come out as their sodium soap, a
	 * brown, foaming water.
	 */
	NAPHTHENIC_SOAP("naphthenic_soap", 0xFFC49A5E, MapColor.TERRACOTTA_BROWN, 1050, 1800, 300, false),
	/** The soap soured with sulfuric acid: naphthenic acid, a dark, oily, rank-smelling liquid. */
	NAPHTHENIC_ACID("naphthenic_acid", 0xFF8A6632, MapColor.COLOR_BROWN, 960, 2600, 300, false),
	/**
	 * Naphthenic acid thinned in kerosene (card 73's pick): the separation bank's solvent, a pale straw oil that floats
	 * on the liquor and takes the rare earths over into itself, each as readily as its size lets it.
	 */
	EXTRACTANT("extractant", 0xFFE4D29C, MapColor.SAND, 820, 1600, 300, true),
	/** Zircon's briquettes chlorinated Blazing: zirconium tetrachloride, a white vapour that fumes in damp air. */
	ZIRCONIUM_TETRACHLORIDE("zirconium_tetrachloride", 0xFFF2F0EA, MapColor.NONE, 8, 12, 300, true, true),
	/** Hafnia's briquettes chlorinated the same way. */
	HAFNIUM_TETRACHLORIDE("hafnium_tetrachloride", 0xFFF0F0EE, MapColor.NONE, 11, 12, 300, true, true),
	// the uranium ores (0.131.0, the element goal's ninth stage): what uraninite and carnotite give in acid, what the
	// residue left of them gives, radium in water and in mercury, the gases radium gives off, and helium
	/**
	 * Uraninite or carnotite taken up in sulfuric acid: uranyl sulfate in water, a clear yellow-green. Caustic soda
	 * brings its uranium down as yellowcake.
	 */
	URANIUM_LIQUOR("uranium_liquor", 0xFFD6E07A, MapColor.COLOR_YELLOW, 1150, 1100, 300, true),
	/**
	 * Uraninite's leach residue taken up in hydrochloric acid, once its radium has gone out with barium: a murky grey
	 * liquor holding the last traces of protactinium and actinium, which the separation bank finds.
	 */
	TAILINGS_LIQUOR("tailings_liquor", 0xFFB6B0A4, MapColor.TERRACOTTA_WHITE, 1150, 1100, 300, true),
	/** Protactinium's chloride in water, as the separation bank parts it out of the tailings liquor. */
	PROTACTINIUM_LIQUOR("protactinium_liquor", 0xFFEEEEE8, MapColor.SNOW, 1150, 1100, 300, true),
	/** Actinium's chloride in water, parted out the same way: so radioactive it glows a faint blue in the dark. */
	ACTINIUM_LIQUOR("actinium_liquor", 0xFFE4ECF8, MapColor.SNOW, 1150, 1100, 300, true),
	/**
	 * Radium chloride in water: clear, with the faint blue glow the Curies saw in their shed at night. Left in a vat it
	 * fills the vat's top with radon-laden gas ({@link com.mcremix.uranium.Emanation}), and the Electrolyser takes its
	 * radium into mercury.
	 */
	RADIUM_SOLUTION("radium_solution", 0xFFE2ECF8, MapColor.SNOW, 1050, 1000, 300, true),
	/** Radium taken up in the mercury of the Electrolyser's cathode, as Curie and Debierne took it in 1910. */
	RADIUM_AMALGAM("radium_amalgam", 0xFFBEC0C4, MapColor.METAL, 13000, 1700, 300, false),
	/**
	 * What gathers over radium solution in a vat: the hydrogen and oxygen its rays split from the water, laden with
	 * radon, the "emanation" Rutherford named. Liquid nitrogen freezes the radon out of it.
	 */
	RADIUM_EMANATION("radium_emanation", 0xFFEEF0F6, MapColor.NONE, 1, 10, 290, true, true),
	/**
	 * Radon, the heaviest of the noble gases, eight times as dense as air, and radioactive. Let loose from a vat or a
	 * pipe it is an unseen cloud that sinks and lingers ({@link RadonCloud}); in still cave air by bare uranium ore it is
	 * simply there ({@link com.mcremix.radiation.Radiation}).
	 */
	RADON("radon", 0xFFF2ECEE, MapColor.NONE, 10, 10, 290, true, true),
	/**
	 * Helium, the light gas the sun was found to hold before anything on Earth did: in 1895 Ramsay found it bubbling
	 * out of a uranium mineral dissolving in acid, as it bubbles out of uraninite here.
	 */
	HELIUM("helium", 0xFFF6F0EC, MapColor.NONE, 0, 9, 290, true, true),
	// the accelerator (0.134.0, the element goal's last stage, card 131's pick): helium liquefied to keep superconducting
	// coils cold, squeezed, chilled and let through the expansion valve as hydrogen is, but chilled first with liquid
	// hydrogen, as Kamerlingh Onnes did at Leiden in 1908
	/** Helium squeezed hot in a Pressurizer, for the liquefier. */
	HOT_COMPRESSED_HELIUM("hot_compressed_helium", 0xFFF4EEEA, MapColor.NONE, 1, 9, 420, true, true),
	/**
	 * Squeezed helium chilled on coolant. Let through an expansion valve it warms rather than cools, as helium does above
	 * about 40 K, so the valve takes it only with liquid hydrogen chilling it first.
	 */
	COMPRESSED_HELIUM("compressed_helium", 0xFFF2EEEC, MapColor.NONE, 1, 9, 290, true, true),
	/**
	 * Helium liquefied at 4 K, the coldest liquid there is: so thin and clear it barely shows in its tank, and a tank
	 * of it weighs an eighth of one of water. Superconducting coils sit in it, and with none left they warm and stop.
	 * Spilt, it boils away at once.
	 */
	LIQUID_HELIUM("liquid_helium", 0xFFF2F4FA, MapColor.SNOW, 125, 3, 4, true),
	// the graphite pile (0.132.0, the element goal's tenth stage): spent fuel and irradiated targets taken up in nitric
	// acid, the element liquors the separation bank parts out of them, the waste left, and polonium in hydrochloric acid
	/**
	 * Spent slugs dissolved in hot nitric acid, as at Hanford's B Plant: uranyl nitrate with the plutonium, the
	 * neptunium and every fission product in it, a murky green-brown, warm with its own radioactivity.
	 */
	SPENT_FUEL_LIQUOR("spent_fuel_liquor", 0xFF7E7A4C, MapColor.COLOR_BROWN, 1300, 1100, 310, true),
	/** Plutonium's nitrate in nitric acid, parted out by the bank: plutonium in this state is a deep olive brown. */
	PLUTONIUM_LIQUOR("plutonium_liquor", 0xFF7C6A3A, MapColor.COLOR_BROWN, 1200, 1100, 300, true),
	/** Neptunium as the neptunyl ion, green, the bank's second find. */
	NEPTUNIUM_LIQUOR("neptunium_liquor", 0xFF7FB07A, MapColor.COLOR_GREEN, 1200, 1100, 300, true),
	/** Pertechnetic acid in water: clear, though no element so light had ever been found without a stable form. */
	TECHNETIUM_LIQUOR("technetium_liquor", 0xFFF0EEF2, MapColor.SNOW, 1100, 1100, 300, true),
	/** Promethium's nitrate: rose pink, and glowing a faint blue-green in the dark by its own rays. */
	PROMETHIUM_LIQUOR("promethium_liquor", 0xFFF2C6D2, MapColor.COLOR_PINK, 1150, 1100, 300, true),
	/**
	 * What the bank leaves when everything worth having is out of spent fuel: the fission products in nitric acid, dark,
	 * hot and deadly. Roasted dry it is calcined waste, to be fired into glass.
	 */
	FISSION_WASTE_LIQUOR("fission_waste_liquor", 0xFF5A4630, MapColor.TERRACOTTA_BROWN, 1300, 1100, 320, true),
	/** An irradiated plutonium target dissolved in nitric acid: plutonium, americium and curium together. */
	PLUTONIUM_TARGET_LIQUOR("plutonium_target_liquor", 0xFF8C7444, MapColor.COLOR_BROWN, 1250, 1100, 310, true),
	/** An irradiated curium target dissolved: curium with the elements past it, a pinch each. */
	CURIUM_TARGET_LIQUOR("curium_target_liquor", 0xFFB4B094, MapColor.TERRACOTTA_WHITE, 1250, 1100, 310, true),
	/** Americium's nitrate: a pale pink. */
	AMERICIUM_LIQUOR("americium_liquor", 0xFFF2D0D0, MapColor.COLOR_PINK, 1150, 1100, 300, true),
	/** Curium's nitrate: almost colourless, and warm, so fiercely radioactive is it. */
	CURIUM_LIQUOR("curium_liquor", 0xFFF2F0E2, MapColor.SNOW, 1150, 1100, 310, true),
	/** Berkelium's nitrate: a yellow-green. */
	BERKELIUM_LIQUOR("berkelium_liquor", 0xFFD8E2A0, MapColor.COLOR_LIGHT_GREEN, 1150, 1100, 300, true),
	/** Californium's nitrate: emerald green. */
	CALIFORNIUM_LIQUOR("californium_liquor", 0xFF66C48C, MapColor.EMERALD, 1150, 1100, 300, true),
	/** Einsteinium's nitrate: a pale rose, glowing blue in the dark. */
	EINSTEINIUM_LIQUOR("einsteinium_liquor", 0xFFF0DCE4, MapColor.COLOR_PINK, 1150, 1100, 310, true),
	/** Fermium's nitrate: no one has made enough to see its colour, so it is shown clear. */
	FERMIUM_LIQUOR("fermium_liquor", 0xFFEEEEF0, MapColor.SNOW, 1150, 1100, 300, true),
	/**
	 * An irradiated bismuth target dissolved in hydrochloric acid: bismuth chloride with polonium's in it, pale yellow.
	 * Polonium plates itself onto silver put in it, as it did for the Curies' successors.
	 */
	POLONIUM_LIQUOR("polonium_liquor", 0xFFF2EAB8, MapColor.COLOR_YELLOW, 1200, 1100, 300, true),
	/**
	 * An irradiated neptunium target dissolved in nitric acid (0.133.0): the neptunyl ion's green, browned by the
	 * plutonium-238 the neutrons made in it.
	 */
	NEPTUNIUM_TARGET_LIQUOR("neptunium_target_liquor", 0xFF6E8A5A, MapColor.COLOR_GREEN, 1250, 1100, 310, true),
	/**
	 * Plutonium-238's nitrate, parted out by the bank (0.133.0): plutonium's olive brown, and warm by its own heat, as
	 * plutonium-238 is three hundred times hotter than the pile's own plutonium.
	 */
	PLUTONIUM_238_LIQUOR("plutonium_238_liquor", 0xFF8A6E3C, MapColor.COLOR_BROWN, 1200, 1100, 340, true);

	public final String id;
	/** Its colour as seen through it, from inside. */
	public final int color;
	public final MapColor mapColor;
	public final int density;
	public final int viscosity;
	/** In kelvin; under 350 is Cold to {@link FluidHeat}, so any pipe carries it. */
	public final int temperature;
	public final boolean clear;
	public final boolean gas;

	Chemical(String id, int color, MapColor mapColor, int density, int viscosity, int temperature, boolean clear) {
		this(id, color, mapColor, density, viscosity, temperature, clear, false);
	}

	Chemical(String id, int color, MapColor mapColor, int density, int viscosity, int temperature, boolean clear,
		boolean gas) {
		this.id = id;
		this.color = color;
		this.mapColor = mapColor;
		this.density = density;
		this.viscosity = viscosity;
		this.temperature = temperature;
		this.clear = clear;
		this.gas = gas;
	}

	public boolean thick() {
		return viscosity >= 3000;
	}

	/**
	 * Whether it is so cold it cracks steel, iron and PVC, and boils away when poured out: liquid air, liquid nitrogen and,
	 * since 0.46.0, liquid oxygen.
	 * Other mods' fluids are rated by the {@code esoterra_core:cryogenic} tag ({@link FluidHeat#cryogenic}).
	 */
	public boolean cryogenic() {
		return temperature < FluidHeat.CRYOGENIC_BELOW;
	}

	/**
	 * The blue salt, warm and cold water are drawn in: they use vanilla's own water textures, tinted (0.88.0, Taran:
	 * "the types of water should just get the water textures"). Salt water is a sea's blue-green, warm water vanilla's
	 * lukewarm ocean and cold water its cold ocean. 0 for every other chemical, drawn in its own textures
	 * (tools/gen_fluids.py) and not tinted.
	 */
	public int waterTint() {
		return switch (this) {
			case SALT_WATER -> 0x2F83B8;
			case WARM_WATER -> 0x45ADF2;
			case COLD_WATER -> 0x3D57D6;
			default -> 0;
		};
	}

	/** Whether it burns where it stands in the world, rather than putting out what is alight in it: crude oil. */
	public boolean flammable() {
		return this == CRUDE_OIL;
	}

	/** The light it gives, poured out or seen in a tank: molten salt glows as lava does, if a little dimmer. */
	public int light() {
		if (this == MOLTEN_SULFUR || this == INDIGO_MELT)
			return 6;
		// (0.131.0) radium's and actinium's solutions glow a faint blue; (0.132.0) promethium's and einsteinium's too
		if (this == RADIUM_SOLUTION || this == ACTINIUM_LIQUOR || this == PROMETHIUM_LIQUOR || this == EINSTEINIUM_LIQUOR)
			return 3;
		return FluidHeat.fromKelvin(temperature).ordinal() >= HeatLevel.HOT.ordinal() ? 12 : 0;
	}

	/** An acid that strips rust and patina where it is poured, and soaks away ({@link AcidBlock}). */
	public boolean acid() {
		return this == HYDROCHLORIC_ACID || this == NITRIC_ACID || this == SULFURIC_ACID || this == MIXED_ACID
			|| this == HYDROFLUORIC_ACID || this == VANADIUM_ELECTROLYTE || this == AQUA_REGIA;
	}

	/**
	 * What it turns straight into poured out into the world, where it takes the temperature of everything round it, or
	 * null if it stays as it is: warm and cold water turn into water, hot coolant into coolant, and the steel column's
	 * warm cuts into their plain forms.
	 */
	@Nullable
	public Supplier<FlowingFluid> poursAs() {
		return switch (this) {
			case WARM_WATER, COLD_WATER -> () -> Fluids.WATER;
			case HOT_COOLANT -> () -> ModFluids.chemical(COOLANT).source().get();
			case HOT_CARBOLIC_OIL -> () -> ModFluids.chemical(CARBOLIC_OIL).source().get();
			case HOT_CREOSOTE -> () -> ModFluids.chemical(CREOSOTE).source().get();
			case HOT_VINEGAR -> () -> ModFluids.chemical(VINEGAR).source().get();
			case HOT_KEROSENE -> () -> ModFluids.chemical(KEROSENE).source().get();
			case HOT_DIESEL -> () -> ModFluids.chemical(DIESEL).source().get();
			case HOT_HEAVY_OIL -> () -> ModFluids.chemical(HEAVY_OIL).source().get();
			default -> null;
		};
	}

	public Fluid fluid() {
		return ModFluids.chemical(this).source().get();
	}

	public FluidStack stack(int amount) {
		return new FluidStack(fluid(), amount);
	}

	/** The chemical a fluid is, still or running, or null if it is none of them. */
	@Nullable
	public static Chemical of(Fluid fluid) {
		for (Chemical chemical : values())
			if (fluid.isSame(chemical.fluid()))
				return chemical;
		return null;
	}

	/** Whether a fluid is one of the gases, which escape from anything open, such as a basin. */
	public static boolean isGas(FluidStack stack) {
		Chemical chemical = stack.isEmpty() ? null : of(stack.getFluid());
		return chemical != null && chemical.gas;
	}
}
