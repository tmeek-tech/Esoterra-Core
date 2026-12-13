package com.mcremix.accelerator;

import java.util.List;

import org.patryk3211.powergrid.electricity.base.HorizontalElectricBlock;
import org.patryk3211.powergrid.electricity.base.IDecoratedTerminal;
import org.patryk3211.powergrid.electricity.base.TerminalBoundingBox;

import com.mcremix.assembly.Blueprint;
import com.mcremix.registry.ModAccelerator;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A cyclotron magnet's heart (0.135.0): the middle of its upper plate's back, with the magnet's two terminals on its
 * back face, where Power Grid's wires go to feed copper coils. It is the magnet's Power Grid device and the whole
 * cyclotron's controller ({@link CyclotronBlockEntity}); the magnet's other blocks are {@link CyclotronPartBlock}s. It
 * forms when the last block of a magnet goes in ({@link CyclotronLayout}), and taking any block of it away turns the
 * rest back into what they were built from.
 */
public class CyclotronBlock extends HorizontalElectricBlock implements IBE<CyclotronBlockEntity>, FormedBlock {
	/** Whether its coils are superconducting ones, which bend any beam but need liquid helium. */
	public static final BooleanProperty SUPERCONDUCTING = BooleanProperty.create("superconducting");
	/** Set while the beam runs. */
	public static final BooleanProperty LIT = FormedPartBlock.LIT;

	/** The terminals on the back of the upper plate, side by side, as drawn facing north. */
	private static final TerminalBoundingBox[] TERMINALS = {
		new TerminalBoundingBox(IDecoratedTerminal.CONNECTOR, 3, 8, 15, 7, 12, 16),
		new TerminalBoundingBox(IDecoratedTerminal.CONNECTOR, 9, 8, 15, 13, 12, 16) };

	public CyclotronBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(SUPERCONDUCTING, false).setValue(LIT, false));
		setTerminalCollection(horizontalNorthTerminals(this, TERMINALS,
			CyclotronLayout.MAGNET.shape(CyclotronLayout.HEART, Direction.NORTH)));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(SUPERCONDUCTING, LIT);
	}

	/** It takes any of Power Grid's wires: copper coils draw 6 kW. */
	@Override
	public boolean accepts(ItemStack wireStack) {
		return true;
	}

	@Override
	public Footprint footprint() {
		return CyclotronLayout.MAGNET;
	}

	@Override
	public int heart() {
		return CyclotronLayout.HEART;
	}

	@Override
	public int part(BlockState state) {
		return CyclotronLayout.HEART;
	}

	@Override
	public Direction facing(BlockState state) {
		return state.getValue(HORIZONTAL_FACING);
	}

	@Override
	public Blueprint blueprint(BlockState state) {
		return CyclotronLayout.blueprint(state);
	}

	@Override
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
		BlockHitResult hit) {
		return level.getBlockEntity(pos) instanceof CyclotronBlockEntity be ? be.use(player, hand)
			: InteractionResult.PASS;
	}

	/**
	 * Taking it away turns the rest of the magnet back into what it was built from. Not while moving, when Create lifts
	 * a contraption's blocks one at a time.
	 */
	@Override
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
		blueprint(state).removed(state, level, pos, newState, moving);
		// Power Grid's block hands this on to the block entity, which lets go of its liquids
		super.onRemove(state, level, pos, newState, moving);
	}

	@Override
	public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
		return blueprint(state).drops(state, params);
	}

	@Override
	public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return CyclotronLayout.MAGNET.shape(CyclotronLayout.HEART, facing(state));
	}

	@Override
	public InteractionResult onWrenched(BlockState state, UseOnContext context) {
		return InteractionResult.PASS;
	}

	@Override
	public ItemStack getCloneItemStack(BlockState state, HitResult target, BlockGetter level, BlockPos pos,
		Player player) {
		return blueprint(state).pick(state);
	}

	@Override
	public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
		return true;
	}

	@Override
	public float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
		return 1;
	}

	@Override
	public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
		return false;
	}

	@Override
	public Class<CyclotronBlockEntity> getBlockEntityClass() {
		return CyclotronBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends CyclotronBlockEntity> getBlockEntityType() {
		return ModAccelerator.CYCLOTRON_BE.get();
	}
}
