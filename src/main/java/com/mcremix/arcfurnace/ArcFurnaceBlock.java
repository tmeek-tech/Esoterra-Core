package com.mcremix.arcfurnace;

import java.util.List;

import org.patryk3211.powergrid.electricity.base.HorizontalElectricBlock;
import org.patryk3211.powergrid.electricity.base.IDecoratedTerminal;
import org.patryk3211.powergrid.electricity.base.TerminalBoundingBox;

import com.mcremix.electrolysis.CarbonElectrodeItem;
import com.mcremix.fluids.Patina;
import com.mcremix.registry.ModBlockEntities;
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
 * The Arc Furnace's core (0.49.0): the transformer on the east end of its gantry, with the furnace's two terminals on
 * top, where Power Grid's wires go. It is the furnace's Power Grid device and holds everything the furnace holds
 * ({@link ArcFurnaceBlockEntity}); its other blocks are {@link ArcFurnacePartBlock}s. Since 0.63.0 its item sets down
 * the furnace's core, and the rest is built round it ({@link ArcFurnaceLayout#BLUEPRINT}); taking any block of it away
 * turns the rest back into what they were built from. The copper on its vessel, arms and bus bars
 * weathers by its {@link Patina}, for looks only (Taran, 0.23.0), which every part carries alike: the core alone takes
 * random ticks for it, so the whole weathers as fast as one block, and waxing or scraping any part does them all.
 */
public class ArcFurnaceBlock extends HorizontalElectricBlock implements IBE<ArcFurnaceBlockEntity> {
	/** Whether the arc is burning hot enough to melt, lighting the furnace white. */
	public static final BooleanProperty LIT = BooleanProperty.create("lit");

	/** The terminals on top of the transformer, one behind the other, as drawn facing north. */
	private static final TerminalBoundingBox[] TERMINALS = {
		new TerminalBoundingBox(IDecoratedTerminal.CONNECTOR, 6, 14, 3, 10, 16, 7),
		new TerminalBoundingBox(IDecoratedTerminal.CONNECTOR, 6, 14, 8, 10, 16, 12) };

	public ArcFurnaceBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(LIT, false).setValue(Patina.PROPERTY, Patina.NONE));
		setTerminalCollection(horizontalNorthTerminals(this, TERMINALS,
			ArcFurnaceLayout.shape(ArcFurnaceLayout.CORE, Direction.NORTH)));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(LIT, Patina.PROPERTY);
	}

	/** It carries a heavy current, so it takes any of Power Grid's wires. */
	@Override
	public boolean accepts(ItemStack wireStack) {
		return true;
	}

	public static Direction facing(BlockState state) {
		return state.getValue(HORIZONTAL_FACING);
	}

	/** The furnace's square's lowest north-west corner. */
	public static BlockPos origin(BlockPos core, BlockState state) {
		return ArcFurnaceLayout.origin(core, ArcFurnaceLayout.CORE, facing(state));
	}

	@Override
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
		BlockHitResult hit) {
		return ArcFurnaceParts.use(level, pos, player, hand, hit);
	}

	/**
	 * Taking it away turns the rest of the furnace back into what it was built from, and it drops the transformer core
	 * built into its place. Not while moving, when Create lifts a contraption's blocks one at a time.
	 */
	@Override
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
		ArcFurnaceLayout.BLUEPRINT.removed(state, level, pos, newState, moving);
		// Power Grid's block hands this on to the block entity, which drops what the furnace holds
		super.onRemove(state, level, pos, newState, moving);
	}

	@Override
	public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
		return ArcFurnaceLayout.BLUEPRINT.drops(state, params);
	}

	/** Weathered, waxed or scraped, the whole furnace follows. */
	@Override
	public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
		super.onPlace(state, level, pos, old, moving);
		if (old.is(this) && old.getValue(Patina.PROPERTY) != state.getValue(Patina.PROPERTY))
			ArcFurnaceParts.patinaChanged(level, origin(pos, state), facing(state), state.getValue(Patina.PROPERTY));
	}

	@Override
	public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return ArcFurnaceLayout.shape(ArcFurnaceLayout.CORE, facing(state));
	}

	@Override
	public InteractionResult onWrenched(BlockState state, UseOnContext context) {
		return InteractionResult.PASS;
	}

	@Override
	public ItemStack getCloneItemStack(BlockState state, HitResult target, BlockGetter level, BlockPos pos,
		Player player) {
		return ArcFurnaceLayout.BLUEPRINT.pick(state);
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

	/** Whether {@code stack} is a Carbon Electrode, which goes into a clamp rather than the vessel. */
	static boolean isElectrode(ItemStack stack) {
		return stack.getItem() instanceof CarbonElectrodeItem;
	}

	@Override
	public Class<ArcFurnaceBlockEntity> getBlockEntityClass() {
		return ArcFurnaceBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends ArcFurnaceBlockEntity> getBlockEntityType() {
		return ModBlockEntities.ARC_FURNACE.get();
	}
}
