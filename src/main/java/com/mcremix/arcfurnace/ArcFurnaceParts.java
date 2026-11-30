package com.mcremix.arcfurnace;

import javax.annotation.Nullable;

import com.mcremix.fluids.Patina;
import com.mcremix.registry.ModBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.fluids.FluidUtil;

/** What holds the Arc Furnace's blocks together: finding its core from any of them, and changing them all. */
public final class ArcFurnaceParts {
	/** Set while one block passes on a change of patina, so they don't each do the same. */
	private static final ThreadLocal<Boolean> BUSY = ThreadLocal.withInitial(() -> false);

	private ArcFurnaceParts() {}

	/** Whether {@code state} is a block of an Arc Furnace, its core or a part. */
	public static boolean isFurnace(BlockState state) {
		return state.is(ModBlocks.ARC_FURNACE.get()) || state.is(ModBlocks.ARC_FURNACE_PART.get());
	}

	/** Which part of its furnace a block is, or -1 if it is none. */
	public static int part(BlockState state) {
		if (state.is(ModBlocks.ARC_FURNACE.get()))
			return ArcFurnaceLayout.CORE;
		if (state.is(ModBlocks.ARC_FURNACE_PART.get()))
			return state.getValue(ArcFurnacePartBlock.PART);
		return -1;
	}

	public static Direction facing(BlockState state) {
		if (state.is(ModBlocks.ARC_FURNACE.get()))
			return ArcFurnaceBlock.facing(state);
		return state.getValue(ArcFurnacePartBlock.FACING);
	}

	/** The core of the furnace a block at {@code pos} belongs to, or null if it is no furnace's. */
	@Nullable
	public static BlockPos corePos(BlockGetter level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		int part = part(state);
		if (part < 0)
			return null;
		Direction facing = facing(state);
		return ArcFurnaceLayout.origin(pos, part, facing).offset(ArcFurnaceLayout.offset(ArcFurnaceLayout.CORE, facing));
	}

	/** The furnace's block entity, from any of its blocks, or null if its core is gone. */
	@Nullable
	public static ArcFurnaceBlockEntity core(BlockGetter level, BlockPos pos) {
		BlockPos core = corePos(level, pos);
		return core != null && level.getBlockEntity(core) instanceof ArcFurnaceBlockEntity be ? be : null;
	}

	/**
	 * Used on any block of it: a bucket or other fluid container fills or empties its water jacket, or pours argon in;
	 * a Carbon Electrode goes into an empty clamp, and what it melts into its vessel; an empty hand takes out what it has
	 * made, then what it has still to melt, then an electrode.
	 */
	public static InteractionResult use(Level level, BlockPos pos, Player player, InteractionHand hand,
		BlockHitResult hit) {
		ArcFurnaceBlockEntity be = core(level, pos);
		if (be == null)
			return InteractionResult.PASS;
		ItemStack held = player.getItemInHand(hand);
		if (!held.isEmpty() && !ArcFurnaceBlock.isElectrode(held) && FluidUtil.getFluidHandler(held).isPresent()) {
			if (!level.isClientSide)
				FluidUtil.interactWithFluidHandler(player, hand, be.fluids());
			return InteractionResult.sidedSuccess(level.isClientSide);
		}
		return held.isEmpty() ? be.takeOut(player) : be.putIn(player, held);
	}

	/** The state of each of a furnace's blocks, faced {@code facing}, in part order. */
	public static BlockState partState(int part, Direction facing) {
		if (part == ArcFurnaceLayout.CORE)
			return ModBlocks.ARC_FURNACE.getDefaultState().setValue(ArcFurnaceBlock.HORIZONTAL_FACING, facing);
		return ModBlocks.ARC_FURNACE_PART.getDefaultState().setValue(ArcFurnacePartBlock.PART, part)
			.setValue(ArcFurnacePartBlock.FACING, facing);
	}

	/** Sets a whole furnace down formed, with no questions asked, as a structure or a test would; returns its core. */
	public static BlockPos build(Level level, BlockPos origin, Direction facing) {
		return ArcFurnaceLayout.BLUEPRINT.build(level, origin, facing);
	}

	/** Whether the furnace block at {@code at} is this furnace's, set where it belongs and facing its way. */
	private static boolean belongs(Level level, BlockPos origin, Direction facing, BlockPos at) {
		BlockState state = level.getBlockState(at);
		return facing(state) == facing && ArcFurnaceLayout.origin(at, part(state), facing).equals(origin);
	}

	/** Weathered, waxed or scraped anywhere, every block of the furnace takes the same patina. */
	public static void patinaChanged(Level level, BlockPos origin, Direction facing, Patina patina) {
		if (level.isClientSide || BUSY.get())
			return;
		BUSY.set(true);
		try {
			for (BlockPos at : ArcFurnaceLayout.parts(origin, facing)) {
				BlockState state = level.getBlockState(at);
				if (isFurnace(state) && belongs(level, origin, facing, at) && state.getValue(Patina.PROPERTY) != patina)
					level.setBlock(at, state.setValue(Patina.PROPERTY, patina), Block.UPDATE_CLIENTS);
			}
		} finally {
			BUSY.set(false);
		}
	}
}
