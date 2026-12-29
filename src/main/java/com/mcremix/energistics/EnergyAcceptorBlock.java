package com.mcremix.energistics;

import java.util.List;

import org.jetbrains.annotations.Nullable;
import org.patryk3211.powergrid.electricity.base.HorizontalElectricBlock;
import org.patryk3211.powergrid.electricity.base.IDecoratedTerminal;
import org.patryk3211.powergrid.electricity.base.TerminalBoundingBox;

import com.mcremix.registry.ModEnergistics;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The Energy Acceptor (0.166.0; Taran, 2026-12-29: "Change the energy accepter so that it takes power from Power Grid"):
 * where Power Grid's wires end and Applied Energistics' network begins. Its two terminals stand on porcelain on its top,
 * either way round, as there is a rectifier inside; the network joins any other side, by cable or block to block. It
 * replaces that mod's own, which knows only Forge Energy and has no post to tie a wire to. See
 * {@link EnergyAcceptorBlockEntity}. Only loaded where that mod is.
 */
public class EnergyAcceptorBlock extends HorizontalElectricBlock implements IBE<EnergyAcceptorBlockEntity> {
	/** Set while it feeds its network: the coil in its window glows. */
	public static final BooleanProperty LIT = BlockStateProperties.LIT;

	/** The casing's height: the rest of the block is the terminals', and air. */
	private static final double CASE = 12;
	private static final TerminalBoundingBox[] TERMINALS = {
		new TerminalBoundingBox(IDecoratedTerminal.CONNECTOR, 2, 12, 6, 6, 16, 10),
		new TerminalBoundingBox(IDecoratedTerminal.CONNECTOR, 10, 12, 6, 14, 16, 10) };
	private static final VoxelShape SHAPE = Shapes.or(box(0, 0, 0, 16, CASE, 16), box(2, CASE, 6, 6, 16, 10),
		box(10, CASE, 6, 14, 16, 10));

	public EnergyAcceptorBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(HORIZONTAL_FACING, Direction.NORTH).setValue(LIT, false));
		setTerminalCollection(horizontalNorthTerminals(this, TERMINALS, SHAPE));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(LIT);
	}

	/** Its window faces whoever sets it down. */
	@Override
	public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(HORIZONTAL_FACING, context.getHorizontalDirection().getOpposite());
	}

	/** The network is whoever's set this down, as that mod keeps it for its own blocks. */
	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
		super.setPlacedBy(level, pos, state, placer, stack);
		if (placer instanceof Player player)
			withBlockEntityDo(level, pos, acceptor -> acceptor.ownedBy(player));
	}

	/** Any of Power Grid's wires goes on it. */
	@Override
	public boolean accepts(ItemStack wireStack) {
		return true;
	}

	/** Itself: a loot table for a block that only some games have would be an error in the rest. */
	@Override
	public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
		return List.of(new ItemStack(this));
	}

	@Override
	public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
		return false;
	}

	@Override
	public Class<EnergyAcceptorBlockEntity> getBlockEntityClass() {
		return EnergyAcceptorBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends EnergyAcceptorBlockEntity> getBlockEntityType() {
		return ModEnergistics.ENERGY_ACCEPTOR_BE.get();
	}
}
