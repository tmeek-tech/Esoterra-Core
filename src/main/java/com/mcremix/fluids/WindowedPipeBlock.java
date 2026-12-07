package com.mcremix.fluids;

import com.mcremix.registry.ModBlockEntities;
import com.mcremix.registry.ModFluidBlocks;
import com.simibubi.create.content.fluids.pipes.FluidPipeBlock;
import com.simibubi.create.content.fluids.pipes.GlassFluidPipeBlock;
import com.simibubi.create.content.fluids.pipes.StraightPipeBlockEntity;
import com.simibubi.create.content.schematics.requirement.ItemRequirement;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction.AxisDirection;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A straight length of brass, iron, steel or aluminium pipe with a window in it, as Create's glass pipe is of its copper
 * one (Taran, 0.106.0). A wrench on a pipe of the metal makes it, as Create's wrench does on its own pipe (the swap is in
 * {@code FluidPipeBlockMixin}), and a wrench on it makes it that pipe again, joined to what is round it. Through the
 * window shows what flows. It is the pipe in all but looks: it joins only its own metal ({@link PipeMetal}), holds as hot
 * a fluid as its metal does, brass is as thin and slows a line to half, iron and steel rust as the pipe does and iron
 * rusted through leaks ({@link Leaks}), and aluminium melts beside heat. Broken, it gives back the pipe, rust and all; it
 * has no item of its own. Create's copper casing does not go on it, as that would make it a copper pipe.
 */
public class WindowedPipeBlock extends GlassFluidPipeBlock implements FluidPartMaterial.Part {
	private final FluidPartMaterial material;

	protected WindowedPipeBlock(Properties properties, FluidPartMaterial material) {
		super(properties);
		this.material = material;
	}

	/** The windowed pipe for a material: iron and steel ones rust, brass ones are thin, as their pipes are. */
	public static WindowedPipeBlock create(Properties properties, FluidPartMaterial material) {
		if (material.rusts())
			return new Rusting(properties, material);
		if (material.thin())
			return new Thin(properties, material);
		return new WindowedPipeBlock(properties, material);
	}

	/**
	 * What a wrench makes of a pipe, where Create's own pipe would become its glass pipe: {@code glass}, unless the pipe
	 * is one of this mod's, which becomes its own metal's windowed pipe the same way round.
	 */
	public static BlockState windowFor(BlockState pipe, BlockState glass) {
		if (!(pipe.getBlock() instanceof RatedPipeBlock rated))
			return glass;
		return ModFluidBlocks.windowedPipe(rated.material()).getDefaultState()
			.setValue(AXIS, glass.getValue(AXIS))
			.setValue(BlockStateProperties.WATERLOGGED, glass.getValue(BlockStateProperties.WATERLOGGED));
	}

	@Override
	public FluidPartMaterial material() {
		return material;
	}

	/** The pipe of its metal, which a wrench makes of it again and which it drops. */
	public RatedPipeBlock pipe() {
		return ModFluidBlocks.pipe(material).get();
	}

	/**
	 * The pipe of its metal along its axis, joined up to what is round it, as Create's glass pipe gives back its copper
	 * pipe; Create's wrenching keeps its water, and its rust comes along ({@code GlassFluidPipeBlockMixin}).
	 */
	@Override
	public BlockState toRegularPipe(LevelAccessor level, BlockPos pos, BlockState state) {
		RatedPipeBlock pipe = pipe();
		Direction side = Direction.get(AxisDirection.POSITIVE, state.getValue(AXIS));
		BlockState straight = pipe.defaultBlockState()
			.setValue(FluidPipeBlock.PROPERTY_BY_DIRECTION.get(side), true)
			.setValue(FluidPipeBlock.PROPERTY_BY_DIRECTION.get(side.getOpposite()), true);
		return pipe.updateBlockState(straight, side, null, level, pos);
	}

	/** Create's glass pipe takes its copper casing and becomes a copper encased pipe: this one does not. */
	@Override
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
		BlockHitResult hit) {
		return InteractionResult.PASS;
	}

	@Override
	public ItemStack getCloneItemStack(BlockState state, HitResult target, BlockGetter level, BlockPos pos,
		Player player) {
		return new ItemStack(pipe());
	}

	/** A schematic builds it from a pipe of its metal, as Create's glass pipe from a copper one. */
	@Override
	public ItemRequirement getRequiredItems(BlockState state, BlockEntity be) {
		return ItemRequirement.of(pipe().defaultBlockState(), be);
	}

	@Override
	public BlockEntityType<? extends StraightPipeBlockEntity> getBlockEntityType() {
		return material.thin() ? ModBlockEntities.THIN_WINDOWED_PIPE.get() : ModBlockEntities.WINDOWED_PIPE.get();
	}

	/** An iron or steel windowed pipe, rusting by its {@link Patina} as the pipe does. */
	public static class Rusting extends WindowedPipeBlock {
		protected Rusting(Properties properties, FluidPartMaterial material) {
			super(properties, material);
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			super.createBlockStateDefinition(builder);
			builder.add(Patina.PROPERTY);
		}
	}

	/** A brass windowed pipe, six pixels across as a brass pipe is; its model is thinned to match. */
	public static class Thin extends WindowedPipeBlock {
		private static final VoxelShape X = Block.box(0, 5, 5, 16, 11, 11);
		private static final VoxelShape Y = Block.box(5, 0, 5, 11, 16, 11);
		private static final VoxelShape Z = Block.box(5, 5, 0, 11, 11, 16);

		protected Thin(Properties properties, FluidPartMaterial material) {
			super(properties, material);
		}

		@Override
		public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
			Axis axis = state.getValue(AXIS);
			return axis == Axis.X ? X : axis == Axis.Y ? Y : Z;
		}
	}
}
