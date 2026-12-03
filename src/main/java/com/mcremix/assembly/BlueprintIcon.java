package com.mcremix.assembly;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * What a multiblock built from ordinary blocks is shown as, in JEI, Ponder and the quests (0.70.0, Taran: "make them
 * form when you place the right blocks down, rather than being blocks of their own"): no recipe makes it, no creative
 * tab holds it and it sets nothing down. It is named after the formed multiblock, and its tooltip says what that is
 * built from.
 */
public class BlueprintIcon extends Item {
	private final Supplier<Blueprint> blueprint;
	/** The formed multiblock's block it is named after. */
	private final Supplier<? extends Block> named;

	public BlueprintIcon(Properties properties, Supplier<Blueprint> blueprint, Supplier<? extends Block> named) {
		super(properties);
		this.blueprint = blueprint;
		this.named = named;
	}

	public Blueprint blueprint() {
		return blueprint.get();
	}

	@Override
	public String getDescriptionId() {
		return named.get().getDescriptionId();
	}

	/** What it is built from, the most first: "9 Bricks, 8 Steel Casing, 1 Crucible". */
	public static MutableComponent bill(Blueprint blueprint) {
		MutableComponent list = Component.empty();
		boolean first = true;
		for (Map.Entry<Block, Integer> entry : blueprint.bill().entrySet()) {
			if (!first)
				list.append(", ");
			first = false;
			list.append(Component.translatable("esoterra_core.assembly.count", entry.getValue(), entry.getKey().getName()));
		}
		return list;
	}

	@Override
	public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
		tooltip.add(Component.translatable("esoterra_core.assembly.built_from", bill(blueprint()))
			.withStyle(ChatFormatting.GRAY));
	}
}
