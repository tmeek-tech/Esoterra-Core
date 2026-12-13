package com.mcremix.registry;

import static com.mcremix.McRemix.REGISTRATE;

import java.util.List;
import java.util.function.Supplier;

import com.mcremix.accelerator.CyclotronLayout;
import com.mcremix.accelerator.IonInjectorLayout;
import com.mcremix.accelerator.RfCavityLayout;
import com.mcremix.accelerator.TargetStationLayout;
import com.mcremix.arcfurnace.ArcFurnaceLayout;
import com.mcremix.assembly.Blueprint;
import com.mcremix.assembly.BlueprintIcon;
import com.mcremix.blastfurnace.BlastFurnaceSection;
import com.mcremix.blastfurnace.HotBlastStove;
import com.mcremix.oven.BeehiveOven;
import com.mcremix.rocket.RocketSection;
import com.tterrag.registrate.util.entry.ItemEntry;
import com.tterrag.registrate.util.nullness.NonNullSupplier;

import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/**
 * Multiblocks built a block at a time from ordinary blocks (0.63.0; with no blocks of their own since 0.70.0): every
 * multiblock's blueprint, and the items they are shown as ({@link BlueprintIcon}), registered beside them.
 */
public final class ModAssembly {
	private ModAssembly() {}

	private static List<Blueprint> blueprints;

	/**
	 * Every multiblock's blueprint. A blast furnace's stack ring comes before its top, so that of the two that could go
	 * on a ring, the ring is guessed first.
	 */
	public static List<Blueprint> blueprints() {
		if (blueprints == null)
			blueprints = List.of(ArcFurnaceLayout.BLUEPRINT,
				BlastFurnaceSection.blueprint(BlastFurnaceSection.Kind.HEARTH),
				BlastFurnaceSection.blueprint(BlastFurnaceSection.Kind.BOSH),
				BlastFurnaceSection.blueprint(BlastFurnaceSection.Kind.STACK),
				BlastFurnaceSection.blueprint(BlastFurnaceSection.Kind.TOP), HotBlastStove.BLUEPRINT,
				RocketSection.PAD, BeehiveOven.BLUEPRINT, CyclotronLayout.COPPER, CyclotronLayout.SUPERCONDUCTING,
				RfCavityLayout.BLUEPRINT, IonInjectorLayout.BLUEPRINT, TargetStationLayout.BLUEPRINT);
		return blueprints;
	}

	/** The item a multiblock is shown as, named after its formed block {@code named}. */
	public static ItemEntry<BlueprintIcon> icon(String name, Supplier<Blueprint> blueprint,
		NonNullSupplier<? extends Block> named) {
		return REGISTRATE.item(name, p -> new BlueprintIcon(p, blueprint, named)).register();
	}

	/** Whether an item is one of these, which no creative tab holds. */
	public static boolean isIcon(Item item) {
		return item instanceof BlueprintIcon;
	}

	public static void register() {}
}
