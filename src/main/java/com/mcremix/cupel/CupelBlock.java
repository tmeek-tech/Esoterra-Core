package com.mcremix.cupel;

import java.util.ArrayList;
import java.util.List;

import com.mcremix.registry.ModOldMetals;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A cupel (0.121.0, the element goal's first stage, card 17's pick): a little dish of pressed bone ash, as assayers have
 * used since the Bronze Age to part silver from lead. Set on something Searing, a Furnace heated from below, a Beehive
 * Oven, a fed Blaze Burner or a soul campfire, it takes molten lead poured or piped in, and the lead turns to litharge
 * and soaks into the bone ash, leaving the silver it carried as a bead in the hollow, which flashes bright as the last of
 * the lead goes ({@link CupelBlockEntity}). An empty hand takes the bead. The litharge it soaks up stains it from white
 * to orange ({@link #SOAK}); once it has soaked up {@link CupelBlockEntity#LIFE} mB it is spent, and mined it comes away
 * as a spent cupel, which crushes back into some bone ash.
 */
public class CupelBlock extends Block implements IBE<CupelBlockEntity> {
	/** How much litharge it has soaked up: 0 none, 1 and 2 some, 3 spent. Its colour goes white, cream, buff, orange. */
	public static final IntegerProperty SOAK = IntegerProperty.create("soak", 0, 3);
	/** The dish, in pixels: x0, y0, z0, x1, y1, z1. */
	public static final float[] DISH = { 3, 0, 3, 13, 4, 13 };
	/** The hollow in its top the lead pools in and the bead sits in, in pixels. */
	public static final float[] HOLLOW = { 5, 2, 5, 11, 4, 11 };
	private static final VoxelShape SHAPE = Block.box(DISH[0], DISH[1], DISH[2], DISH[3], DISH[4], DISH[5]);

	public CupelBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(SOAK, 0));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(SOAK));
	}

	@Override
	@SuppressWarnings("deprecation")
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	@SuppressWarnings("deprecation")
	public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
		return false;
	}

	/** An empty hand takes the bead of silver once the last of the lead is gone. */
	@Override
	@SuppressWarnings("deprecation")
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
		BlockHitResult hit) {
		if (!player.getItemInHand(hand).isEmpty() || !(level.getBlockEntity(pos) instanceof CupelBlockEntity cupel)
			|| !cupel.beadReady())
			return InteractionResult.PASS;
		if (!level.isClientSide)
			player.getInventory().placeItemBackInInventory(cupel.takeBead());
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	/**
	 * A cupel no lead has soaked into comes away as itself; one that has any in it as a spent cupel, as an assayer's is
	 * thrown out after one use. Either way the silver in its hollow comes with it.
	 */
	@Override
	@SuppressWarnings("deprecation")
	public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
		List<ItemStack> drops = new ArrayList<>();
		BlockEntity be = params.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
		boolean used = be instanceof CupelBlockEntity cupel ? cupel.soaked() > 0 : state.getValue(SOAK) > 0;
		drops.add(new ItemStack(used ? ModOldMetals.SPENT_CUPEL.get() : asItem()));
		if (be instanceof CupelBlockEntity cupel && cupel.bead() > 0)
			drops.add(new ItemStack(ModOldMetals.SILVER_NUGGET.get(), cupel.bead()));
		return drops;
	}

	/** Its flash, sent to every client watching ({@link CupelBlockEntity#triggerEvent}). */
	@Override
	@SuppressWarnings("deprecation")
	public boolean triggerEvent(BlockState state, Level level, BlockPos pos, int id, int param) {
		BlockEntity be = level.getBlockEntity(pos);
		return be != null && be.triggerEvent(id, param);
	}

	@Override
	public Class<CupelBlockEntity> getBlockEntityClass() {
		return CupelBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends CupelBlockEntity> getBlockEntityType() {
		return ModOldMetals.CUPEL_BE.get();
	}
}
