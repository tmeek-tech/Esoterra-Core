package com.mcremix.accelerator;

import javax.annotation.Nullable;

import com.mcremix.registry.ModAccelerator;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.fluids.FluidUtil;

/** What holds a cyclotron's blocks together: finding its core from any of them, and what a hand does on them. */
public final class CyclotronParts {
	private CyclotronParts() {}

	/** Whether {@code state} is a block of a cyclotron, its core or a part. */
	public static boolean isCyclotron(BlockState state) {
		return state.is(ModAccelerator.CYCLOTRON.get()) || state.is(ModAccelerator.CYCLOTRON_PART.get());
	}

	/** Which part of its cyclotron a block is, or -1 if it is none. */
	public static int part(BlockState state) {
		if (state.is(ModAccelerator.CYCLOTRON.get()))
			return CyclotronLayout.CORE;
		if (state.is(ModAccelerator.CYCLOTRON_PART.get()))
			return state.getValue(CyclotronPartBlock.PART);
		return -1;
	}

	public static Direction facing(BlockState state) {
		if (state.is(ModAccelerator.CYCLOTRON.get()))
			return CyclotronBlock.facing(state);
		return state.hasProperty(CyclotronPartBlock.FACING) ? state.getValue(CyclotronPartBlock.FACING)
			: Direction.NORTH;
	}

	/** Whether a cyclotron block is one wound with superconducting coils. */
	public static boolean superconducting(BlockState state) {
		return state.hasProperty(CyclotronBlock.SUPERCONDUCTING) && state.getValue(CyclotronBlock.SUPERCONDUCTING);
	}

	/** The core of the cyclotron a block at {@code pos} belongs to, or null if it is no cyclotron's. */
	@Nullable
	public static BlockPos corePos(BlockGetter level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		int part = part(state);
		if (part < 0)
			return null;
		Direction facing = facing(state);
		return CyclotronLayout.origin(pos, part, facing).offset(CyclotronLayout.offset(CyclotronLayout.CORE, facing));
	}

	/** The cyclotron's block entity, from any of its blocks, or null if its core is gone. */
	@Nullable
	public static CyclotronBlockEntity core(BlockGetter level, BlockPos pos) {
		BlockPos core = corePos(level, pos);
		return core != null && level.getBlockEntity(core) instanceof CyclotronBlockEntity be ? be : null;
	}

	/**
	 * Used on any block of it: a bucket or other fluid container pours liquid helium into its cryostat, or a beam's gas
	 * into its ion source; anything else goes where it fits (a target wheel into the target chamber, an empty Atom Trap
	 * into the port, a beam's element into the ion source); an empty hand takes out the atoms it has caught, then a bare
	 * or spent wheel, then the empty traps.
	 */
	public static InteractionResult use(Level level, BlockPos pos, Player player, InteractionHand hand,
		BlockHitResult hit) {
		CyclotronBlockEntity be = core(level, pos);
		if (be == null)
			return InteractionResult.PASS;
		ItemStack held = player.getItemInHand(hand);
		if (!held.isEmpty() && !be.takesItem(held) && FluidUtil.getFluidHandler(held).isPresent()) {
			if (!level.isClientSide)
				FluidUtil.interactWithFluidHandler(player, hand, be.fluids());
			return InteractionResult.sidedSuccess(level.isClientSide);
		}
		return held.isEmpty() ? be.takeOut(player) : be.putIn(player, hand, held);
	}

	/** The state of each of a cyclotron's blocks, faced {@code facing}, in part order. */
	public static BlockState partState(int part, Direction facing, boolean superconducting) {
		if (part == CyclotronLayout.CORE)
			return ModAccelerator.CYCLOTRON.getDefaultState().setValue(CyclotronBlock.HORIZONTAL_FACING, facing)
				.setValue(CyclotronBlock.SUPERCONDUCTING, superconducting);
		return ModAccelerator.CYCLOTRON_PART.getDefaultState().setValue(CyclotronPartBlock.PART, part)
			.setValue(CyclotronPartBlock.FACING, facing).setValue(CyclotronBlock.SUPERCONDUCTING, superconducting);
	}

	/** Sets a whole cyclotron down formed, with no questions asked, as a structure or a test would; returns its core. */
	public static BlockPos build(Level level, BlockPos origin, Direction facing, boolean superconducting) {
		return (superconducting ? CyclotronLayout.SUPERCONDUCTING : CyclotronLayout.COPPER).build(level, origin, facing);
	}
}
