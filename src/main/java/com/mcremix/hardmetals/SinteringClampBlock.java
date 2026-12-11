package com.mcremix.hardmetals;

import org.patryk3211.powergrid.electricity.base.HorizontalElectricBlock;
import org.patryk3211.powergrid.electricity.base.IDecoratedTerminal;
import org.patryk3211.powergrid.electricity.base.TerminalBoundingBox;

import com.mcremix.registry.ModHardMetals;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The Sintering Clamp (0.127.0, the element goal's sixth stage, card 56's pick): two water-cooled copper jaws on a steel
 * bed, a terminal on each, that grip a bar of pressed metal powder by its ends so that a Power Grid circuit's current
 * runs through the bar itself. Tungsten melts at 3,422 °C, hotter than any furnace, so it is never melted: its powder is
 * pressed into a bar and the bar heated from within by a heavy current until its grains weld into one, as Coolidge did
 * in 1910 and the lamp works did for a century after. See {@link SinteringClampBlockEntity}.
 * <p>
 * With nothing in its jaws it is an open circuit. It faces whoever set it down, the bar lying across them; a pressed
 * bar goes in by hand or from a funnel, chute or hopper, and a finished one comes out the same ways. {@link #BAR} shows
 * what is clamped, and {@link #LIT} that it is glowing.
 */
public class SinteringClampBlock extends HorizontalElectricBlock implements IBE<SinteringClampBlockEntity> {
	public enum Bar implements StringRepresentable {
		NONE, PRESSED, SINTERED;

		@Override
		public String getSerializedName() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	public static final EnumProperty<Bar> BAR = EnumProperty.create("bar", Bar.class);
	public static final BooleanProperty LIT = BlockStateProperties.LIT;

	/** The terminals on the jaws' tops, facing north: one at the west jaw, one at the east. */
	private static final TerminalBoundingBox[] TERMINALS_NORTH = {
		new TerminalBoundingBox(IDecoratedTerminal.CONNECTOR, 2, 11, 6.5, 4, 13, 9.5),
		new TerminalBoundingBox(IDecoratedTerminal.CONNECTOR, 12, 11, 6.5, 14, 13, 9.5) };
	/** The steel bed and the two jaws on it, facing north (tools/gen_hard_metals.py draws the same boxes). */
	private static final VoxelShape SHAPE_NORTH = Shapes.or(box(0, 0, 2, 16, 3, 14), box(1, 3, 4, 5, 10, 12),
		box(11, 3, 4, 15, 10, 12), box(2, 10, 7, 4, 12, 9), box(12, 10, 7, 14, 12, 9));

	public SinteringClampBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(BAR, Bar.NONE).setValue(LIT, false));
		setTerminalCollection(horizontalNorthTerminals(this, TERMINALS_NORTH, SHAPE_NORTH));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(BAR, LIT);
	}

	/** Clamping takes a heavy current: any of Power Grid's wires will do. */
	@Override
	public boolean accepts(ItemStack wireStack) {
		return true;
	}

	/** A pressed bar in hand goes into empty jaws; an empty hand takes out what is clamped. */
	@Override
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
		BlockHitResult hit) {
		ItemStack held = player.getItemInHand(hand);
		if (!held.isEmpty() && SinteringRecipe.of(level, held).isEmpty())
			return InteractionResult.PASS;
		return onBlockEntityUse(level, pos, be -> held.isEmpty() ? be.takeOut(player) : be.clamp(player, held));
	}

	@Override
	public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
		return false;
	}

	@Override
	public Class<SinteringClampBlockEntity> getBlockEntityClass() {
		return SinteringClampBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends SinteringClampBlockEntity> getBlockEntityType() {
		return ModHardMetals.SINTERING_CLAMP_BE.get();
	}
}
