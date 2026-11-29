package com.mcremix.moon;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/**
 * Lunar soil, the moon's grey dust, dug with a shovel. Walking on it presses footprints into its top, pointing the way
 * the walker went, and with no wind or rain to wear them they stay, as on the real moon.
 */
public class RegolithBlock extends Block {
	public enum Footprints implements StringRepresentable {
		NONE, NORTH, EAST, SOUTH, WEST;

		@Override
		public String getSerializedName() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}

		static Footprints of(Direction direction) {
			return switch (direction) {
				case EAST -> EAST;
				case SOUTH -> SOUTH;
				case WEST -> WEST;
				default -> NORTH;
			};
		}
	}

	public static final EnumProperty<Footprints> FOOTPRINTS = EnumProperty.create("footprints", Footprints.class);

	public RegolithBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(FOOTPRINTS, Footprints.NONE));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FOOTPRINTS);
	}

	/** Something walking over it, not creeping, leaves its prints, once. */
	@Override
	public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
		super.stepOn(level, pos, state, entity);
		if (level.isClientSide || state.getValue(FOOTPRINTS) != Footprints.NONE)
			return;
		if (!(entity instanceof LivingEntity) || entity.isSteppingCarefully())
			return;
		if (entity.getDeltaMovement().horizontalDistanceSqr() < 1e-4 && entity.xo == entity.getX()
			&& entity.zo == entity.getZ())
			return;
		level.setBlock(pos, state.setValue(FOOTPRINTS, Footprints.of(entity.getDirection())), Block.UPDATE_CLIENTS);
	}
}
