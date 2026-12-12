package com.mcremix.gaslamp;

import java.util.Locale;

import com.mcremix.registry.ModRareEarthUses;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.capabilities.ForgeCapabilities;

/**
 * The Gas Lamp (0.130.0, card 86's pick): a square brass lantern on a burner, piped any gas that burns clean, as the
 * streets of the 1800s were lit. Bare, its flame gives a weak yellow light ({@link #BARE_LIGHT}); with a Welsbach
 * mantle over the burner it gives a white one ({@link #MANTLE_LIGHT}), the thoria glowing in the flame, as gas lit
 * the world until electric light took over. It stands on a block or a pipe, or hangs from one, like a lantern.
 * <p>
 * A mantle goes in by hand ({@link Mantle#NEW}); the first time the lamp lights, the cloth burns away and leaves the
 * ash ({@link Mantle#ASH}, card 87's pick), which glows but is so fragile that breaking the lamp loses it. A redstone
 * signal shuts its valve. See {@link GasLampBlockEntity}.
 */
public class GasLampBlock extends Block implements IBE<GasLampBlockEntity> {
	public enum Mantle implements StringRepresentable {
		/** No mantle: a bare flame. */
		NONE,
		/** A mantle as it goes in: the soaked stocking, still cloth. */
		NEW,
		/** The mantle burnt off to its ash, which glows white in the flame. */
		ASH;

		@Override
		public String getSerializedName() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	public static final BooleanProperty HANGING = BlockStateProperties.HANGING;
	public static final BooleanProperty LIT = BlockStateProperties.LIT;
	public static final EnumProperty<Mantle> MANTLE = EnumProperty.create("mantle", Mantle.class);
	/** The light of its bare flame, and of a glowing mantle. */
	public static final int BARE_LIGHT = 8, MANTLE_LIGHT = 15;

	/**
	 * Its floor, glass, brim and cap, and on top the vent, or hanging the pipe it hangs from (tools/gen_rare_earth_uses.py
	 * draws the same): hanging, all but that pipe a pixel higher.
	 */
	private static final VoxelShape STANDING = Shapes.or(box(3, 0, 3, 13, 2, 13), box(4, 2, 4, 12, 11, 12),
		box(3, 11, 3, 13, 13, 13), box(5, 13, 5, 11, 15, 11), box(7, 15, 7, 9, 16, 9)).optimize();
	private static final VoxelShape HANGING_SHAPE = Shapes.or(box(3, 1, 3, 13, 3, 13), box(4, 3, 4, 12, 12, 12),
		box(3, 12, 3, 13, 14, 13), box(5, 14, 5, 11, 15, 11), box(7, 15, 7, 9, 16, 9)).optimize();

	public GasLampBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(HANGING, false).setValue(LIT, false)
			.setValue(MANTLE, Mantle.NONE));
	}

	/** Its light: none unlit, the bare flame's, or a glowing mantle's. */
	public static int light(BlockState state) {
		if (!state.getValue(LIT))
			return 0;
		return state.getValue(MANTLE) == Mantle.ASH ? MANTLE_LIGHT : BARE_LIGHT;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(HANGING, LIT, MANTLE);
	}

	/** It hangs if set against a block's underside or if nothing below holds it, else it stands. */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		for (Direction look : context.getNearestLookingDirections()) {
			if (look.getAxis() != Direction.Axis.Y)
				continue;
			BlockState state = defaultBlockState().setValue(HANGING, look == Direction.UP);
			if (state.canSurvive(context.getLevel(), context.getClickedPos()))
				return state;
		}
		return null;
	}

	@Override
	public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		Direction toward = state.getValue(HANGING) ? Direction.UP : Direction.DOWN;
		return holds(level, pos.relative(toward), toward.getOpposite());
	}

	/** Whether the block at {@code pos} holds a lamp on its {@code face}: a sturdy middle, or a pipe or tank there. */
	private static boolean holds(LevelReader level, BlockPos pos, Direction face) {
		if (Block.canSupportCenter(level, pos, face))
			return true;
		BlockEntity be = level.getBlockEntity(pos);
		return be != null && be.getCapability(ForgeCapabilities.FLUID_HANDLER, face).isPresent();
	}

	@Override
	public BlockState updateShape(BlockState state, Direction side, BlockState neighbour, LevelAccessor level,
		BlockPos pos, BlockPos neighbourPos) {
		Direction toward = state.getValue(HANGING) ? Direction.UP : Direction.DOWN;
		if (side == toward && !state.canSurvive(level, pos))
			return net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
		return super.updateShape(state, side, neighbour, level, pos, neighbourPos);
	}

	/** A mantle in hand goes over a bare burner; an empty hand takes back a mantle not yet burnt. */
	@Override
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
		BlockHitResult hit) {
		ItemStack held = player.getItemInHand(hand);
		Mantle mantle = state.getValue(MANTLE);
		if (held.is(ModRareEarthUses.GAS_MANTLE.get()) && mantle == Mantle.NONE) {
			if (!level.isClientSide) {
				level.setBlock(pos, state.setValue(MANTLE, Mantle.NEW), 3);
				if (!player.getAbilities().instabuild)
					held.shrink(1);
				level.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.6f, 1.2f);
			}
			return InteractionResult.sidedSuccess(level.isClientSide);
		}
		if (held.isEmpty() && mantle == Mantle.NEW) {
			if (!level.isClientSide) {
				level.setBlock(pos, state.setValue(MANTLE, Mantle.NONE), 3);
				player.setItemInHand(hand, ModRareEarthUses.GAS_MANTLE.asStack());
				level.playSound(null, pos, SoundEvents.WOOL_BREAK, SoundSource.BLOCKS, 0.6f, 1.2f);
			}
			return InteractionResult.sidedSuccess(level.isClientSide);
		}
		return InteractionResult.PASS;
	}

	/** A new mantle burning away smokes out of the lamp's vent, flames licking up round it. */
	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (!state.getValue(LIT) || state.getValue(MANTLE) != Mantle.NEW)
			return;
		boolean hanging = state.getValue(HANGING);
		double x = pos.getX() + 0.5, z = pos.getZ() + 0.5;
		// the mantle's middle, and the top of the vent, or hanging the top of its cap, where the smoke finds its way out
		double mantle = pos.getY() + (hanging ? 7.5 : 6.5) / 16.0, vent = pos.getY() + (hanging ? 15 : 16) / 16.0;
		for (int i = 0; i < 2; i++) {
			double dx = (random.nextDouble() - 0.5) * (hanging ? 0.35 : 0.1), dz = (random.nextDouble() - 0.5)
				* (hanging ? 0.35 : 0.1);
			level.addParticle(ParticleTypes.SMOKE, x + dx, vent, z + dz, 0, 0.04, 0);
		}
		if (random.nextInt(2) == 0)
			level.addParticle(ParticleTypes.SMALL_FLAME, x + (random.nextDouble() - 0.5) * 0.15,
				mantle + random.nextDouble() * 0.12, z + (random.nextDouble() - 0.5) * 0.15, 0, 0.01, 0);
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return state.getValue(HANGING) ? HANGING_SHAPE : STANDING;
	}

	@Override
	public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
		return false;
	}

	@Override
	public Class<GasLampBlockEntity> getBlockEntityClass() {
		return GasLampBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends GasLampBlockEntity> getBlockEntityType() {
		return ModRareEarthUses.GAS_LAMP_BE.get();
	}
}
