package com.mcremix.accelerator;

import java.util.List;

import org.patryk3211.powergrid.electricity.base.HorizontalElectricBlock;
import org.patryk3211.powergrid.electricity.base.IDecoratedTerminal;
import org.patryk3211.powergrid.electricity.base.TerminalBoundingBox;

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
 * A cyclotron's core (0.134.0): the RF resonator on its west side, with the cyclotron's two terminals on its outer face,
 * where Power Grid's wires go. It is the cyclotron's Power Grid device and holds everything the cyclotron holds
 * ({@link CyclotronBlockEntity}); its other blocks are {@link CyclotronPartBlock}s. It forms when the last block of a
 * cyclotron goes in ({@link CyclotronLayout}), and taking any block of it away turns the rest back into what they were
 * built from.
 */
public class CyclotronBlock extends HorizontalElectricBlock implements IBE<CyclotronBlockEntity> {
	/** Whether its coils are superconducting ones, which bend any beam but need liquid helium. */
	public static final BooleanProperty SUPERCONDUCTING = BooleanProperty.create("superconducting");
	/** Set while the beam runs: the target chamber, the ion source and the viewport glow. */
	public static final BooleanProperty LIT = BooleanProperty.create("lit");

	/** The terminals on the resonator's outer face, one in front of the other, as drawn facing north. */
	private static final TerminalBoundingBox[] TERMINALS = {
		new TerminalBoundingBox(IDecoratedTerminal.CONNECTOR, 0, 7, 3, 1, 11, 7),
		new TerminalBoundingBox(IDecoratedTerminal.CONNECTOR, 0, 7, 9, 1, 11, 13) };

	public CyclotronBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(SUPERCONDUCTING, false).setValue(LIT, false));
		setTerminalCollection(horizontalNorthTerminals(this, TERMINALS,
			CyclotronLayout.shape(CyclotronLayout.CORE, Direction.NORTH)));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(SUPERCONDUCTING, LIT);
	}

	/** It takes any of Power Grid's wires: it draws up to 50 A. */
	@Override
	public boolean accepts(ItemStack wireStack) {
		return true;
	}

	public static Direction facing(BlockState state) {
		return state.getValue(HORIZONTAL_FACING);
	}

	/** The cyclotron's square's lowest north-west corner. */
	public static BlockPos origin(BlockPos core, BlockState state) {
		return CyclotronLayout.origin(core, CyclotronLayout.CORE, facing(state));
	}

	@Override
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
		BlockHitResult hit) {
		return CyclotronParts.use(level, pos, player, hand, hit);
	}

	/**
	 * Taking it away turns the rest of the cyclotron back into what it was built from, and it drops the resonator built
	 * into its place. Not while moving, when Create lifts a contraption's blocks one at a time.
	 */
	@Override
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
		CyclotronLayout.blueprint(state).removed(state, level, pos, newState, moving);
		// Power Grid's block hands this on to the block entity, which drops what the cyclotron holds
		super.onRemove(state, level, pos, newState, moving);
	}

	@Override
	public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
		return CyclotronLayout.blueprint(state).drops(state, params);
	}

	@Override
	public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return CyclotronLayout.shape(CyclotronLayout.CORE, facing(state));
	}

	@Override
	public InteractionResult onWrenched(BlockState state, UseOnContext context) {
		return InteractionResult.PASS;
	}

	@Override
	public ItemStack getCloneItemStack(BlockState state, HitResult target, BlockGetter level, BlockPos pos,
		Player player) {
		return CyclotronLayout.blueprint(state).pick(state);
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
