package com.mcremix.magnets;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import org.patryk3211.powergrid.kinetics.generator.inductionrotor.InductionRotorBlock;

import com.mcremix.registry.ModRareEarthUses;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A field magnet (0.130.0, card 79's pick): a rare-earth magnet on a steel yoke, set beside a Power Grid rotor in place
 * of a winding, its face ({@link #FACING}) toward the rotor. It gives the rotor a field as a winding does, but with no
 * current spent on it and stronger than any winding: a permanent-magnet generator, which turns out power the moment it
 * spins. Its voltage follows its speed alone, as nothing can turn a magnet's field down.
 * <p>
 * Heat weakens it ({@link FieldMagnetBlockEntity}): its rotor's current warms it, and so does anything hot beside it.
 * What it loses past its kind's limit stays lost until Power Grid's Electromagnet magnetizes it again; broken, it keeps
 * what it has left ({@link #MAGNETIZATION} on the item).
 */
public class FieldMagnetBlock extends DirectionalBlock implements IBE<FieldMagnetBlockEntity>, IWrenchable {
	/** Where a broken magnet keeps what it has left of its magnetization, 0 to 1, in its item's block entity tag. */
	public static final String MAGNETIZATION = "Magnetization";

	/** Its slab of magnet, a pixel in from the edges on the half it faces, and the steel yoke filling the other half. */
	private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Direction.class);

	static {
		for (Direction facing : Direction.values()) {
			double front = facing.getAxisDirection() == Direction.AxisDirection.NEGATIVE ? 0 : 8, back = 8 - front;
			SHAPES.put(facing, switch (facing.getAxis()) {
				case X -> Shapes.or(box(front, 1, 1, front + 8, 15, 15), box(back, 0, 0, back + 8, 16, 16));
				case Y -> Shapes.or(box(1, front, 1, 15, front + 8, 15), box(0, back, 0, 16, back + 8, 16));
				case Z -> Shapes.or(box(1, 1, front, 15, 15, front + 8), box(0, 0, back, 16, 16, back + 8));
			});
		}
	}

	public final MagnetKind kind;

	public FieldMagnetBlock(Properties properties, MagnetKind kind) {
		super(properties);
		this.kind = kind;
		registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
	}

	/** Whether {@code state} is a field magnet facing {@code toward}. */
	public static boolean faces(BlockState state, Direction toward) {
		return state.getBlock() instanceof FieldMagnetBlock && state.getValue(FACING) == toward;
	}

	/**
	 * It faces a rotor beside it if there is one across its own side, else the block it was set against, so one set
	 * against a rotor's side faces the rotor.
	 */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		Direction against = context.getClickedFace().getOpposite();
		if (rotorAcross(level, pos, against))
			return defaultBlockState().setValue(FACING, against);
		for (Direction side : context.getNearestLookingDirections())
			if (rotorAcross(level, pos, side))
				return defaultBlockState().setValue(FACING, side);
		return defaultBlockState().setValue(FACING, against);
	}

	/** Whether a rotor lies beside {@code pos} toward {@code side}, its shaft across that side. */
	private static boolean rotorAcross(Level level, BlockPos pos, Direction side) {
		BlockState state = level.getBlockState(pos.relative(side));
		return state.getBlock() instanceof InductionRotorBlock
			&& state.getValue(InductionRotorBlock.AXIS) != side.getAxis();
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(FACING));
	}

	@Override
	public BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	public BlockState mirror(BlockState state, Mirror mirror) {
		return state.rotate(mirror.getRotation(state.getValue(FACING)));
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPES.get(state.getValue(FACING));
	}

	@Override
	public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
		return false;
	}

	/**
	 * Broken, it keeps what it has left of its magnetization on its item, if it has lost any: one with all of it is a
	 * plain item, and stacks with new ones.
	 */
	@Override
	public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
		List<ItemStack> drops = super.getDrops(state, params);
		if (params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof FieldMagnetBlockEntity magnet
			&& magnet.magnetization() < 0.995f)
			for (ItemStack drop : drops)
				if (drop.is(asItem()))
					setMagnetization(drop, magnet.magnetization());
		return drops;
	}

	/** Marks a magnet's item as having {@code left} of its magnetization. */
	public static ItemStack setMagnetization(ItemStack stack, float left) {
		stack.getOrCreateTagElement("BlockEntityTag").putFloat(MAGNETIZATION, left);
		return stack;
	}

	/** What a magnet's item has left of its magnetization: all of it unless it was broken weakened. */
	public static float magnetization(ItemStack stack) {
		CompoundTag tag = stack.getTagElement("BlockEntityTag");
		return tag != null && tag.contains(MAGNETIZATION) ? tag.getFloat(MAGNETIZATION) : 1f;
	}

	@Override
	public void appendHoverText(ItemStack stack, @Nullable BlockGetter level, List<Component> tooltip,
		TooltipFlag flag) {
		super.appendHoverText(stack, level, tooltip, flag);
		float left = magnetization(stack);
		if (left < 0.995f) {
			tooltip.add(Component.translatable(left <= 0.005f ? "esoterra_core.field_magnet.dead"
				: "esoterra_core.field_magnet.weakened", Math.round(left * 100)).withStyle(ChatFormatting.RED));
			tooltip.add(Component.translatable("esoterra_core.field_magnet.magnetize", StrongField.CURRENT)
				.withStyle(ChatFormatting.GRAY));
		}
	}

	@Override
	public Class<FieldMagnetBlockEntity> getBlockEntityClass() {
		return FieldMagnetBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends FieldMagnetBlockEntity> getBlockEntityType() {
		return ModRareEarthUses.FIELD_MAGNET_BE.get();
	}
}
