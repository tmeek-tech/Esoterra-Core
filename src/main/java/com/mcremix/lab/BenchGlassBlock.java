package com.mcremix.lab;

import java.util.List;

import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;

/**
 * A piece of bench glassware ({@link BenchGlassBlockEntity}): filled and emptied with a bucket or by pipe, and tipped
 * out by sneaking with an empty hand; what else a right-click does is the piece's own, and an empty hand it has no use
 * for lifts it out. What items it holds drop when it shatters; lifted out whole, its item keeps them
 * ({@link KeepsContents}).
 */
public abstract class BenchGlassBlock<T extends BenchGlassBlockEntity> extends LabGlassBlock implements IBE<T> {
	private final VoxelShape shape;

	protected BenchGlassBlock(Properties properties, VoxelShape shape) {
		super(properties);
		this.shape = shape;
		registerDefaultState(defaultBlockState().setValue(LabGlass.CRACKED, false));
	}

	@Override
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
		BlockHitResult hit) {
		ItemStack held = player.getItemInHand(hand);
		T glass = getBlockEntity(level, pos);
		if (glass == null)
			return InteractionResult.PASS;
		if (held.isEmpty() && player.isShiftKeyDown()) {
			if (!level.isClientSide)
				glass.tipOut();
			return InteractionResult.sidedSuccess(level.isClientSide);
		}
		// an emptied stack, as the last flask set into a bench leaves in the hand, still has a flask's capability
		if (!held.isEmpty() && held.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).isPresent()) {
			if (!level.isClientSide)
				LabGlass.useContainer(player, hand, glass.handler(), glass.handTanks());
			return InteractionResult.sidedSuccess(level.isClientSide);
		}
		InteractionResult used = glass.use(player, hand, held);
		return used == InteractionResult.PASS ? lift(state, level, pos, player, hand) : used;
	}

	@Override
	protected List<FluidStack> held(Level level, BlockPos pos) {
		T glass = getBlockEntity(level, pos);
		return glass == null ? List.of() : glass.contents();
	}

	/** What items it holds drop where it stood, unless it went whole into its item, which holds them. */
	@Override
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
		if (!level.isClientSide && !state.is(newState.getBlock()))
			withBlockEntityDo(level, pos, glass -> {
				if (glass.wentWhole())
					return;
				for (ItemStack stack : glass.items())
					Containers.dropItemStack(level, pos.getX() + .5, pos.getY() + .3, pos.getZ() + .5, stack.copy());
			});
		IBE.onRemove(state, level, pos, newState);
	}

	@Override
	protected VoxelShape glassShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return shape;
	}
}
