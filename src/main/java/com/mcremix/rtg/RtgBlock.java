package com.mcremix.rtg;

import org.patryk3211.powergrid.electricity.base.ElectricBlock;
import org.patryk3211.powergrid.electricity.base.IDecoratedTerminal;
import org.patryk3211.powergrid.electricity.base.TerminalBoundingBox;
import org.patryk3211.powergrid.electricity.base.terminals.BlockStateTerminalCollection;

import com.mcremix.registry.ModPileUses;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The Radioisotope Generator (0.133.0, the pile's uses, cards 118 to 124): a dark column with eight fins, lead telluride
 * thermocouples between the plutonium-238 heat source set in its middle and the fins that carry its heat away, as in
 * Curiosity's MMRTG. Power with no fuel, for good: on the moon, where nothing burns, it keeps a base's lights on through
 * the night. Its + and - terminals stand on its top. See {@link RtgBlockEntity}.
 */
public class RtgBlock extends ElectricBlock implements IBE<RtgBlockEntity> {
	/** Whether a heat source is in it: the plug on its top glows. */
	public static final BooleanProperty LOADED = BooleanProperty.create("loaded");
	/** Power Grid's colours for the + and - terminals. */
	private static final int RED = 16726843, BLUE = 3899647;
	/** Its terminals, two short posts on its top cap: + to the west, - to the east. */
	private static final TerminalBoundingBox[] TERMINALS = {
		new TerminalBoundingBox(IDecoratedTerminal.POSITIVE, 3, 14, 7, 5, 16, 9).withColor(RED),
		new TerminalBoundingBox(IDecoratedTerminal.NEGATIVE, 11, 14, 7, 13, 16, 9).withColor(BLUE) };
	/** The column and its fins, which reach almost to its edges (tools/gen_pile_uses.py draws the same). */
	public static final VoxelShape SHAPE = Shapes.or(box(1, 0, 1, 15, 14, 15), box(3, 14, 3, 13, 15, 13));

	public RtgBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(LOADED, false));
		setTerminalCollection(BlockStateTerminalCollection.builder(this)
			.forAllStates(state -> TERMINALS)
			.withShapeMapper(state -> SHAPE)
			.build());
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(LOADED));
	}

	@Override
	@SuppressWarnings("deprecation")
	public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	/** A heat source in hand goes into an empty generator. */
	@Override
	@SuppressWarnings("deprecation")
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
		BlockHitResult hit) {
		ItemStack held = player.getItemInHand(hand);
		if (!RtgBlockEntity.fuels(held))
			return InteractionResult.PASS;
		return onBlockEntityUse(level, pos, be -> be.load(player, held));
	}

	/** A wrench takes the heat source out; sneaking with one still picks the generator up. */
	@Override
	public InteractionResult onWrenched(BlockState state, UseOnContext context) {
		Level level = context.getLevel();
		if (level.getBlockEntity(context.getClickedPos()) instanceof RtgBlockEntity rtg && rtg.loaded())
			return rtg.unload(context.getPlayer());
		return InteractionResult.PASS;
	}

	@Override
	public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
		return false;
	}

	@Override
	public Class<RtgBlockEntity> getBlockEntityClass() {
		return RtgBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends RtgBlockEntity> getBlockEntityType() {
		return ModPileUses.RTG_BE.get();
	}
}
