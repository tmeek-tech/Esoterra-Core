package com.mcremix.accelerator;

import java.util.List;

import javax.annotation.Nullable;

import com.mcremix.registry.ModAccelerator;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * An Atom Trap set down (0.134.0, the design's trap): a sealed glass cell between two samarium-cobalt magnets, with
 * gold-plated ring electrodes round it and an etched die under it to hold their voltages. It stands on a block or hangs
 * under one as a lantern does, and filled it glows faintly, its atom tracing loops inside it in its element's colour
 * ({@link com.mcremix.client.AtomTrapRenderer}). Broken, it drops intact, atom and all: sealed, the atom never decays.
 */
public class AtomTrapBlock extends LanternBlock implements IBE<AtomTrapBlockEntity> {
	/** Whether it holds an atom: filled ones glow faintly. */
	public static final BooleanProperty FILLED = BooleanProperty.create("filled");

	private static final VoxelShape STANDING = Shapes.or(Block.box(4, 0, 4, 12, 1, 12),
		Block.box(5, 1, 5, 11, 11, 11));
	private static final VoxelShape HANGING_SHAPE = Shapes.or(Block.box(4, 3, 4, 12, 4, 12),
		Block.box(5, 4, 5, 11, 14, 11), Block.box(6.5, 14, 6.5, 9.5, 16, 9.5));

	public AtomTrapBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(FILLED, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(FILLED);
	}

	public static int light(BlockState state) {
		return state.getValue(FILLED) ? 4 : 0;
	}

	@Nullable
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockState state = super.getStateForPlacement(context);
		return state == null ? null
			: state.setValue(FILLED, AtomTraps.element(context.getItemInHand()) != null);
	}

	@Override
	@SuppressWarnings("deprecation")
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return state.getValue(HANGING) ? HANGING_SHAPE : STANDING;
	}

	/** It drops as it was: the trap holding its atom, or an empty one. */
	@Override
	@SuppressWarnings("deprecation")
	public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
		BlockEntity be = params.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
		return List.of(item(be));
	}

	@Override
	public ItemStack getCloneItemStack(BlockState state, HitResult target, BlockGetter level, BlockPos pos,
		Player player) {
		return item(level.getBlockEntity(pos));
	}

	private static ItemStack item(@Nullable BlockEntity be) {
		if (be instanceof AtomTrapBlockEntity trap && trap.element() != null)
			return AtomTraps.trap(trap.element());
		return new ItemStack(ModAccelerator.ATOM_TRAP.get());
	}

	@Override
	public Class<AtomTrapBlockEntity> getBlockEntityClass() {
		return AtomTrapBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends AtomTrapBlockEntity> getBlockEntityType() {
		return ModAccelerator.ATOM_TRAP_BE.get();
	}
}
