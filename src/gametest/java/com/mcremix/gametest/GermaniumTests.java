package com.mcremix.gametest;

import static com.mcremix.gametest.GT.p;
import static com.mcremix.gametest.PowerGridRecipeTests.ours;
import static com.mcremix.gametest.PowerGridRecipeTests.takes;

import java.util.List;

import org.patryk3211.powergrid.circuits.components.ComponentRegistry;
import org.patryk3211.powergrid.collections.ModdedItems;

import com.mcremix.McRemix;
import com.mcremix.fluids.Chemical;
import com.mcremix.germanium.GermaniumTransistorComponent;
import com.mcremix.heat.HeatLevel;
import com.mcremix.kiln.KilnProcessing;
import com.mcremix.registry.ModItems;
import com.mcremix.registry.ModMetals;
import com.mcremix.registry.ModOldMetals;
import com.mcremix.registry.ModRefinery;
import com.mcremix.registry.ModRefineryUses;
import com.mcremix.silicon.CrystalPullerBlockEntity;
import com.mcremix.silicon.CrystalPullerBlockEntity.Status;
import com.mcremix.silicon.CrystalPullingRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;

/**
 * Germanium transistors (0.125.0, cards 44 and 45), made as the first ones were: germanium pulled at Hot out of a
 * carbon crucible under hydrogen, which mostly goes back in for the next pull, N-type with antimony and P-type with
 * gallium; sawn into dies, dotted with indium or with lead and antimony, fired Hot into PNP and NPN junctions and
 * canned; on Power Grid's circuit boards, parts that switch on at about 0.3 V and burn out at 90 C.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class GermaniumTests {
	private static final String N_TYPE = "crystal_pulling/n_type_germanium_boule",
		P_TYPE = "crystal_pulling/p_type_germanium_boule";
	/** Power Grid's silicon BJT's saturation current, in amps (BJTComponent), and a BJT's thermal voltage. */
	private static final double SILICON_SATURATION = 5.47e-12, THERMAL_VOLTAGE = .025;

	static int count(List<ItemStack> stacks, Item item) {
		return stacks.stream().filter(s -> s.is(item)).mapToInt(ItemStack::getCount).sum();
	}

	/**
	 * A carbon crucible is an unbaked electrode pressed into a pot and fired Hot. Germanium is pulled at Hot, out of a
	 * carbon crucible that comes back four pulls in five, under hydrogen: two germanium and antimony for N-type, gallium
	 * for P-type. Silicon's crucible is quartz and never comes back. A saw cuts a crystal into 32 dies.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void germaniumIsPulledAtHotFromACarbonCrucible(GameTestHelper h) {
		var access = h.getLevel().registryAccess();
		var pressed = ours(h, "pressing/unbaked_carbon_crucible");
		h.assertTrue(takes(pressed, ModItems.UNBAKED_CARBON_ELECTRODE.asStack())
			&& pressed.getResultItem(access).is(ModRefineryUses.UNBAKED_CARBON_CRUCIBLE.get()),
			"an unbaked electrode should press into an unbaked crucible");
		KilnProcessing baked = KilnProcessing.find(h.getLevel(), ModRefineryUses.UNBAKED_CARBON_CRUCIBLE.asStack())
			.orElseThrow();
		h.assertTrue(baked.result().is(ModRefineryUses.CARBON_CRUCIBLE.get()) && baked.minHeat() == HeatLevel.HOT,
			"it should bake Hot into a carbon crucible");
		for (String path : List.of(N_TYPE, P_TYPE)) {
			CrystalPullingRecipe pull = (CrystalPullingRecipe) ours(h, path);
			boolean n = path.equals(N_TYPE);
			Item dopant = n ? ModOldMetals.ANTIMONY_NUGGET.get() : ModRefinery.GALLIUM_NUGGET.get();
			Item boule = n ? ModRefineryUses.N_TYPE_GERMANIUM_BOULE.get()
				: ModRefineryUses.P_TYPE_GERMANIUM_BOULE.get();
			h.assertTrue(pull.heat() == HeatLevel.HOT && pull.inCarbon() && takes(pull, new ItemStack(dopant))
				&& pull.getIngredients().stream().filter(i -> i.test(ModRefinery.GERMANIUM.asStack())).count() == 2
				&& pull.gas() != null && pull.gas().test(Chemical.HYDROGEN.stack(1)) && pull.boule().is(boule),
				path + " should pull two germanium and " + dopant + " at Hot from a carbon crucible under hydrogen");
			List<ProcessingOutput> kept = pull.kept();
			h.assertTrue(kept.size() == 1 && kept.get(0).getStack().is(ModRefineryUses.CARBON_CRUCIBLE.get())
				&& Math.abs(kept.get(0).getChance() - .8f) < 1e-4, "its crucible should come back four pulls in five");
			var sawn = (ProcessingRecipe<?>) ours(h, "cutting/" + path.substring(path.indexOf('/') + 1));
			h.assertTrue(takes(sawn, new ItemStack(boule)) && sawn.getRollableResults().get(0).getStack().getCount() == 32,
				"a saw should cut a germanium crystal into 32 dies");
		}
		CrystalPullingRecipe silicon = (CrystalPullingRecipe) ours(h, "crystal_pulling/p_type_boule");
		h.assertTrue(!silicon.inCarbon() && silicon.kept().isEmpty() && silicon.heat() == HeatLevel.BLAZING,
			"silicon should still be pulled at Blazing from quartz that never comes back");
		h.succeed();
	}

	/**
	 * A germanium charge fed in by funnel, over a plain fire's Searing heat, goes into the crucible and melts, where
	 * silicon's would wait for Blazing.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 60)
	public static void aGermaniumChargeMeltsOverAPlainFire(GameTestHelper h) {
		BlockPos at = p(4, 3, 4);
		CrystalPullerBlockEntity puller = SiliconTests.puller(h, at, false, 0);
		IItemHandler funnel = h.getBlockEntity(at.above()).getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.EAST)
			.orElseThrow(IllegalStateException::new);
		for (ItemStack stack : List.of(ModRefinery.GERMANIUM.asStack(2), ModOldMetals.ANTIMONY_NUGGET.asStack(),
			ModRefineryUses.CARBON_CRUCIBLE.asStack()))
			h.assertTrue(ItemHandlerHelper.insertItem(funnel, stack, false).isEmpty(), "a funnel should put " + stack + " in");
		h.assertTrue(SiliconTests.gas(puller).fill(Chemical.HYDROGEN.stack(1000), FluidAction.EXECUTE) == 1000,
			"it should take hydrogen to pull germanium under");
		h.runAtTickTime(20, () -> {
			h.assertTrue(puller.loadedRecipe() != null
				&& puller.loadedRecipe().boule().is(ModRefineryUses.N_TYPE_GERMANIUM_BOULE.get()),
				"antimony's charge should go in for an N-type germanium boule");
			h.assertTrue(puller.status() == Status.MELTING, "over a plain fire it should melt, is " + puller.status());
			h.succeed();
		});
	}

	/**
	 * Ten pulls in a row, each finishing a crystal: the boules wait in the pull chamber, and the carbon crucible goes
	 * back in with the charge waiting most times (that none of ten would is one chance in ten million).
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 200)
	public static void theCarbonCrucibleGoesBackInForTheNextCharge(GameTestHelper h) {
		BlockPos at = p(4, 3, 4);
		CrystalPullerBlockEntity puller = SiliconTests.puller(h, at, false, 16);
		SiliconTests.gas(puller).fill(Chemical.HYDROGEN.stack(1000), FluidAction.EXECUTE);
		IItemHandler slots = puller.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.WEST)
			.orElseThrow(IllegalStateException::new);
		int pulls = 10;
		for (int i = 0; i < pulls; i++)
			h.runAtTickTime(5 + 12 * i, () -> SiliconTests.melted(puller, N_TYPE, .999f));
		h.runAtTickTime(5 + 12 * pulls + 10, () -> {
			h.assertTrue(puller.made().is(ModRefineryUses.N_TYPE_GERMANIUM_BOULE.get()) && puller.made().getCount() == pulls,
				"ten pulls should leave ten boules, left " + puller.made());
			int back = 0;
			for (int slot = 0; slot < CrystalPullerBlockEntity.CHARGE_SLOTS; slot++)
				if (slots.getStackInSlot(slot).is(ModRefineryUses.CARBON_CRUCIBLE.get()))
					back += slots.getStackInSlot(slot).getCount();
			h.assertTrue(back >= 1 && back <= pulls, "the crucible should have gone back in with the charge, " + back
				+ " times in ten");
			h.succeed();
		});
	}

	/**
	 * Indium dotted on an N die, or lead with antimony on a P die, fires Hot into a PNP or an NPN junction, which canned
	 * on copper wire in iron is the transistor.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void junctionsAreDottedFiredAndCanned(GameTestHelper h) {
		ItemStack indium = GT.craft(h, ModRefineryUses.N_TYPE_GERMANIUM_DIE.get(), ModRefinery.INDIUM_NUGGET.get(),
			ModRefinery.INDIUM_NUGGET.get());
		h.assertTrue(indium.is(ModRefineryUses.INDIUM_DOTTED_GERMANIUM_DIE.get()), "indium should dot an N die, made " + indium);
		ItemStack lead = GT.craft(h, ModRefineryUses.P_TYPE_GERMANIUM_DIE.get(), ModMetals.LEAD_NUGGET.get(),
			ModMetals.LEAD_NUGGET.get(), ModOldMetals.ANTIMONY_NUGGET.get());
		h.assertTrue(lead.is(ModRefineryUses.LEAD_ANTIMONY_DOTTED_GERMANIUM_DIE.get()),
			"lead and antimony should dot a P die, made " + lead);
		for (var pair : List.of(List.of(ModRefineryUses.INDIUM_DOTTED_GERMANIUM_DIE.get(),
			ModRefineryUses.PNP_GERMANIUM_JUNCTION.get(), ModRefineryUses.GERMANIUM_PNP_TRANSISTOR.get()),
			List.of(ModRefineryUses.LEAD_ANTIMONY_DOTTED_GERMANIUM_DIE.get(), ModRefineryUses.NPN_GERMANIUM_JUNCTION.get(),
				ModRefineryUses.GERMANIUM_NPN_TRANSISTOR.get()))) {
			KilnProcessing fired = KilnProcessing.find(h.getLevel(), new ItemStack(pair.get(0))).orElseThrow();
			h.assertTrue(fired.result().is(pair.get(1)) && fired.minHeat() == HeatLevel.HOT,
				pair.get(0) + " should fire Hot into " + pair.get(1));
			ItemStack canned = GT.craft(h, pair.get(1), ModdedItems.WIRE.get(), Items.IRON_NUGGET);
			h.assertTrue(canned.is(pair.get(2)), pair.get(1) + " canned should be " + pair.get(2) + ", made " + canned);
		}
		h.succeed();
	}

	/**
	 * Each transistor is a Power Grid part, its item the part's: it switches on at about 0.2 V for a milliamp and 0.3 V
	 * for a hundred, where silicon wants about 0.5 and 0.6, and burns out at 90 C, where Power Grid's parts last to 175.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void theTransistorsArePowerGridParts(GameTestHelper h) {
		for (var part : List.of(ModRefineryUses.GERMANIUM_NPN, ModRefineryUses.GERMANIUM_PNP)) {
			GermaniumTransistorComponent component = part.get();
			ResourceLocation id = ComponentRegistry.getId(component);
			h.assertTrue(id.equals(part.getId()), "the part should be registered as " + part.getId() + ", is " + id);
			Item item = ComponentRegistry.getItem(h.getLevel(), component);
			Item expected = component.pnp() ? ModRefineryUses.GERMANIUM_PNP_TRANSISTOR.get()
				: ModRefineryUses.GERMANIUM_NPN_TRANSISTOR.get();
			h.assertTrue(item == expected, id + " should be placed from " + expected + ", is " + item);
			h.assertTrue(id.equals(ComponentRegistry.getComponentId(h.getLevel(), new ItemStack(expected))),
				expected + " should place " + id);
		}
		h.assertTrue(!ModRefineryUses.GERMANIUM_NPN.get().pnp() && ModRefineryUses.GERMANIUM_PNP.get().pnp(),
			"NPN and PNP should be what their names say");
		double milliamp = vbe(GermaniumTransistorComponent.SATURATION_CURRENT, 1e-3);
		double tenth = vbe(GermaniumTransistorComponent.SATURATION_CURRENT, .1);
		double silicon = vbe(SILICON_SATURATION, .1);
		h.assertTrue(milliamp > .18 && milliamp < .25 && tenth > .3 && tenth < .36 && silicon > .55,
			"germanium should switch on at about 0.3 V and silicon 0.6, not " + tenth + " and " + silicon);
		h.assertTrue(GermaniumTransistorComponent.BURNS_OUT_AT == 90f, "it should burn out at 90 C");
		h.succeed();
	}

	/** The voltage across base and emitter that passes {@code current}, by the diode equation. */
	private static double vbe(double saturation, double current) {
		return THERMAL_VOLTAGE * Math.log(current / saturation);
	}
}
