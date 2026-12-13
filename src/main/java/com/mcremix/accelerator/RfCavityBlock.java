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
 * An RF cavity's heart (0.135.0): the RF amplifier in the cabinet at the foot of its back, its two terminals on the
 * cabinet's back, where Power Grid's wires go. It draws what the cyclotron's beam asks of it (card 148's pick: each
 * part wired on its own), {@link RfCavityBlockEntity}.
 */
public class RfCavityBlock extends HorizontalElectricBlock implements IBE<RfCavityBlockEntity>, FormedBlock {
	/** Set while it drives its dee: its valve glows. */
	public static final BooleanProperty LIT = FormedPartBlock.LIT;

	private static final TerminalBoundingBox[] TERMINALS = {
		new TerminalBoundingBox(IDecoratedTerminal.CONNECTOR, 3, 2, 15, 7, 6, 16),
		new TerminalBoundingBox(IDecoratedTerminal.CONNECTOR, 9, 2, 15, 13, 6, 16) };

	public RfCavityBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(LIT, false));
		setTerminalCollection(horizontalNorthTerminals(this, TERMINALS,
			RfCavityLayout.CAVITY.shape(RfCavityLayout.HEART, Direction.NORTH)));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(LIT);
	}

	@Override
	public boolean accepts(ItemStack wireStack) {
		return true;
	}

	@Override
	public Footprint footprint() {
		return RfCavityLayout.CAVITY;
	}

	@Override
	public int heart() {
		return RfCavityLayout.HEART;
	}

	@Override
	public int part(BlockState state) {
		return RfCavityLayout.HEART;
	}

	@Override
	public Direction facing(BlockState state) {
		return state.getValue(HORIZONTAL_FACING);
	}

	@Override
	public Blueprint blueprint(BlockState state) {
		return RfCavityLayout.BLUEPRINT;
	}

	@Override
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
		BlockHitResult hit) {
		return InteractionResult.PASS;
	}

	@Override
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
		blueprint(state).removed(state, level, pos, newState, moving);
		super.onRemove(state, level, pos, newState, moving);
	}

	@Override
	public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
		return blueprint(state).drops(state, params);
	}

	@Override
	public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return RfCavityLayout.CAVITY.shape(RfCavityLayout.HEART, facing(state));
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
	public Class<RfCavityBlockEntity> getBlockEntityClass() {
		return RfCavityBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends RfCavityBlockEntity> getBlockEntityType() {
		return ModAccelerator.RF_CAVITY_BE.get();
	}
}
