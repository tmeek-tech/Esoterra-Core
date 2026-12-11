package com.mcremix.flow;

import java.util.function.DoubleSupplier;

import org.jetbrains.annotations.Nullable;
import org.patryk3211.powergrid.config.ThermalValues;
import org.patryk3211.powergrid.electricity.base.HorizontalElectricBlock;
import org.patryk3211.powergrid.electricity.base.IDecoratedTerminal;
import org.patryk3211.powergrid.electricity.base.TerminalBoundingBox;
import org.patryk3211.powergrid.electricity.battery.AbstractBatteryBlock;
import org.patryk3211.powergrid.electricity.battery.BatterySpec;
import org.patryk3211.powergrid.electricity.battery.SimpleBatterySpec;

import com.mcremix.registry.ModRefineryUses;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The Flow Cell (0.125.0, the vanadium flow battery from the element goal's uses, card 41's pick): a stack of ten cells
 * clamped between steel end plates, set between two tanks of vanadium electrolyte, one touching each end. The charge is
 * the electrolyte's, so the battery holds as much as its tanks do (card 42: 120 Wh for each bucket on each side, the
 * smaller side counting), and a second cell on the same tanks doubles the power, not the store: see
 * {@link FlowCellBlockEntity}.
 * <ul>
 * <li>It faces whoever sets it down. Seen from the front, its negative end is on your left and its positive end on
 * your right, marked by the terminals on top: blue for negative, red for positive, as Power Grid marks them.</li>
 * <li>Each face has a window into each half of the stack (card 43's pick), the electrolyte's colour in it the real
 * chemistry: the negative side green when flat, violet charged (vanadium(III) to vanadium(II)); the positive side blue
 * when flat, yellow charged (vanadium(IV) to vanadium(V)). {@link #CHARGE} keeps a fifth at a time for them.</li>
 * <li>A comparator reads its charge as Power Grid's Battery's does.</li>
 * </ul>
 */
public class FlowCellBlock extends AbstractBatteryBlock<FlowCellBlockEntity> {
	public static final DirectionProperty HORIZONTAL_FACING = BlockStateProperties.HORIZONTAL_FACING;
	/** 0 with no electrolyte in reach; 1 to 5 by how charged its electrolyte is, a fifth at a time. */
	public static final IntegerProperty CHARGE = IntegerProperty.create("charge", 0, 5);

	/** Ten cells in a stack: what one cell gives at half charge, and the Nernst slope of the pair, 2RT/F, at 25 C. */
	public static final int CELLS = 10;
	public static final float CELL_VOLTS = 1.25f, NERNST = .0514f;
	/** The stack's resistance in the middle of its charge; it climbs near empty and full, as the reactants run thin. */
	public static final float RESISTANCE = .08f, THIN = .4f;
	/**
	 * How much heat it can shed, in watts, and take before it warms a degree: the electrolyte through it carries its
	 * heat off to the tanks, so it runs cool at any sensible load and only a short across its terminals cooks it.
	 */
	public static final double RATED_POWER = 400, THERMAL_MASS = 8;

	/** Its voltage and resistance by charge; what it holds is its tanks' business, not the spec's. */
	public static final BatterySpec SPEC = new SimpleBatterySpec(1f, 0f, FlowCellBlock::voltage,
		FlowCellBlock::resistance);

	/** The terminals on top of the stack, facing north: positive at the west end, negative at the east. */
	private static final TerminalBoundingBox[] TERMINALS_NORTH = {
		new TerminalBoundingBox(IDecoratedTerminal.POSITIVE, 3, 14, 6.5, 5, 16, 9.5).withColor(0xFF3B3B),
		new TerminalBoundingBox(IDecoratedTerminal.NEGATIVE, 11, 14, 6.5, 13, 16, 9.5).withColor(0x3B80FF) };
	/** The end plates and the stack between them, facing north. */
	private static final VoxelShape SHAPE_NORTH = Shapes.or(box(0, 0, 1, 2, 14, 15), box(14, 0, 1, 16, 14, 15),
		box(2, 1, 2, 14, 13, 14));

	public FlowCellBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(HORIZONTAL_FACING, Direction.NORTH).setValue(CHARGE, 0));
		setTerminalCollection(HorizontalElectricBlock.horizontalNorthTerminals(this, TERMINALS_NORTH, SHAPE_NORTH));
	}

	/**
	 * Ten cells' open-circuit voltage: 1.25 V each at half charge, by the Nernst equation either side of it, the charge
	 * taken as no less than a tenth and no more than nine tenths, so 11.4 V empty and 13.6 V full, about what Power
	 * Grid's Battery runs at.
	 */
	public static Float voltage(Float charge) {
		float c = Mth.clamp(charge, .1f, .9f);
		return CELLS * (CELL_VOLTS + NERNST * (float) Math.log(c / (1 - c)));
	}

	/** Low through the middle of its charge, climbing as one side's reactant runs out, near empty or full. */
	public static Float resistance(Float charge) {
		float c = Mth.clamp(charge, 0f, 1f);
		return RESISTANCE + THIN * (float) (Math.exp(-25 * c) + Math.exp(-25 * (1 - c)));
	}

	/** Which way the stack's negative end faces: on your left, seen from its front. */
	public static Direction negativeSide(BlockState state) {
		return state.getValue(HORIZONTAL_FACING).getClockWise();
	}

	/** Which way the stack's positive end faces: on your right, seen from its front. */
	public static Direction positiveSide(BlockState state) {
		return state.getValue(HORIZONTAL_FACING).getCounterClockWise();
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(HORIZONTAL_FACING, CHARGE);
	}

	/** It faces whoever places it, so its ends go left and right, toward the tanks either side. */
	@Override
	public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(HORIZONTAL_FACING, context.getHorizontalDirection().getOpposite());
	}

	@Override
	public BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(HORIZONTAL_FACING, rotation.rotate(state.getValue(HORIZONTAL_FACING)));
	}

	@Override
	public BlockState mirror(BlockState state, Mirror mirror) {
		return state.rotate(mirror.getRotation(state.getValue(HORIZONTAL_FACING)));
	}

	@Override
	public BatterySpec getSpec() {
		return SPEC;
	}

	@Override
	public Class<FlowCellBlockEntity> getBlockEntityClass() {
		return FlowCellBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends FlowCellBlockEntity> getBlockEntityType() {
		return ModRefineryUses.FLOW_CELL_BE.get();
	}

	@Override
	public boolean hasAnalogOutputSignal(BlockState state) {
		return true;
	}

	@Override
	public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
		return level.getBlockEntity(pos) instanceof FlowCellBlockEntity cell ? signal(cell.charge()) : 0;
	}

	/** A charge as Power Grid's Battery gives its own to a comparator: 1 the moment there is any, 15 full. */
	public static int signal(double fill) {
		return Mth.floor(fill * 14) + (fill > .001 ? 1 : 0);
	}

	/** Its heat settings, as the lead-acid battery gives its own ({@link com.mcremix.battery.LeadAcidBatteryBlock}). */
	public static void registerThermals() {
		ThermalValues.register(new ThermalValues.Provider() {
			@Override
			public DoubleSupplier getPower(Block block) {
				return block instanceof FlowCellBlock ? () -> RATED_POWER : null;
			}

			@Override
			public DoubleSupplier getMass(Block block) {
				return block instanceof FlowCellBlock ? () -> THERMAL_MASS : null;
			}
		});
	}
}
