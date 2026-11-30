package com.mcremix.rocket;

import java.util.List;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import com.mcremix.assembly.Blueprint;
import com.mcremix.assembly.SectionCoreBlock;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * The engine section's core (0.63.0): it keeps an engine's crumpled legs ({@link RocketEngineBlock#CRUMPLED}) when the
 * engine is taken apart, in the block and in its item, and an engine built round it again stands crumpled until it is
 * mended.
 */
public class RocketEngineCoreBlock extends SectionCoreBlock {
	public static final BooleanProperty CRUMPLED = RocketEngineBlock.CRUMPLED;

	public RocketEngineCoreBlock(Properties properties, Supplier<Blueprint> blueprint, Supplier<? extends Block> named) {
		super(properties, blueprint, named);
	}

	@Override
	protected BlockState defaults(BlockState state) {
		return state.setValue(CRUMPLED, false);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(CRUMPLED));
	}

	public static boolean crumpled(BlockState core) {
		return core.hasProperty(CRUMPLED) && core.getValue(CRUMPLED);
	}

	@Override
	public BlockState unformed(Direction facing, BlockState formed) {
		return super.unformed(facing, formed).setValue(CRUMPLED, RocketEngineBlock.isCrumpled(formed));
	}

	@Override
	public ItemStack drop(BlockState state) {
		ItemStack stack = super.drop(state);
		if (crumpled(state)) {
			CompoundTag tag = new CompoundTag();
			tag.putString(CRUMPLED.getName(), "true");
			stack.getOrCreateTag().put("BlockStateTag", tag);
		}
		return stack;
	}

	@Override
	public void appendHoverText(ItemStack stack, @Nullable BlockGetter level, List<Component> tooltip,
		TooltipFlag flag) {
		super.appendHoverText(stack, level, tooltip, flag);
		if (RocketEngineBlock.crumpled(stack))
			tooltip.add(Component.translatable("mcremix.rocket.crumpled_item", RocketEngineBlock.MEND_SHEETS)
				.withStyle(ChatFormatting.GOLD));
	}
}
