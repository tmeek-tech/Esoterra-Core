package com.mcremix.lab;

import java.util.ArrayList;
import java.util.List;

import com.mcremix.registry.ModBlocks;
import com.simibubi.create.content.equipment.wrench.IWrenchable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.fluids.FluidStack;

/**
 * A piece of the lab's glassware: it can crack ({@link LabGlass#CRACKED}), and once cracked it shatters when its
 * scheduled tick comes round, spilling what it held. Every piece is solid to fluids (registered so), so water or lava
 * running into it never washes it away.
 * <p>
 * It stands in a {@link LabBenchBlock lab bench} or on its own ({@link #BENCH}): in one, it is drawn clamped to the
 * bench's rod, on the bench's andesite casing base unless a bench is under it ({@link #BASE}) or it hangs from one
 * beside it ({@link #HANG}), and whatever happens to the glass, the bench stays. If nothing holds the bench up, it comes
 * down, glass and all ({@link #comeDown}). An empty hand lifts it out whole ({@link #lift}), keeping what it holds
 * ({@link KeepsContents}), as a sneaking wrench and Silk Touch do. Broken any other way the glass shatters: no glass
 * comes of it (Taran, 2026-11-30), what it held spills, and the items in it drop loose. A cracked piece always
 * shatters.
 */
public abstract class LabGlassBlock extends Block implements IWrenchable {
	/** Whether it stands in a lab bench, clamped to the bench's rod. */
	public static final BooleanProperty BENCH = BooleanProperty.create("bench");
	/** In a bench, whether the bench has its own base: it does on anything but a bench, air or a liquid. */
	public static final BooleanProperty BASE = LabBenchBlock.BASE;
	/** In a bench with nothing under it, which bench beside it that bench hangs from. */
	public static final EnumProperty<BenchSupport.Hang> HANG = BenchSupport.HANG;

	protected LabGlassBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(BENCH, false).setValue(BASE, true)
			.setValue(HANG, BenchSupport.Hang.NONE));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(LabGlass.CRACKED, BENCH, BASE, HANG));
	}

	/** A box drawn for a block facing north, turned to face {@code side} as a blockstate turns its model. */
	protected static VoxelShape turned(Direction side, double x0, double y0, double z0, double x1, double y1, double z1) {
		return switch (side) {
			case EAST -> Block.box(16 - z1, y0, x0, 16 - z0, y1, x1);
			case SOUTH -> Block.box(16 - x1, y0, 16 - z1, 16 - x0, y1, 16 - z0);
			case WEST -> Block.box(z0, y0, 16 - x1, z1, y1, 16 - x0);
			default -> Block.box(x0, y0, z0, x1, y1, z1);
		};
	}

	/** How it is set down, before the bench it may go into: each piece's own facing and so on. */
	protected BlockState placedState(BlockPlaceContext context) {
		return defaultBlockState();
	}

	/** Clicked onto a lab bench, it goes into it, the bench held up as it was: on its base, a bench or one beside. */
	@Override
	public final BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockState state = placedState(context);
		if (state == null)
			return null;
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		BlockState bench = level.getBlockState(pos);
		if (!(bench.getBlock() instanceof LabBenchBlock))
			return state.setValue(BENCH, false);
		// keeping to the bench it hangs from, so its bar stays put
		return BenchSupport.of(level, pos, bench.getValue(LabBenchBlock.HANG)).shape(state.setValue(BENCH, true));
	}

	/** In a bench, only where something holds the bench up; on its own, anywhere. */
	@Override
	public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		return !state.getValue(BENCH) || BenchSupport.held(level, pos);
	}

	@Override
	public BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level,
		BlockPos pos, BlockPos neighbourPos) {
		return state.getValue(BENCH) ? BenchSupport.reshape(state, direction, level, pos) : state;
	}

	/**
	 * Turned as a structure or contraption turns it, the bench it hangs from turning with it. Pieces that face a way
	 * turn that too, on top of this.
	 */
	@Override
	public BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(HANG, state.getValue(HANG).rotate(rotation));
	}

	@Override
	public BlockState mirror(BlockState state, Mirror mirror) {
		return state.setValue(HANG, state.getValue(HANG).mirror(mirror));
	}

	/** The glass itself, without the bench it may stand in. */
	protected abstract VoxelShape glassShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context);

	@Override
	public final VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		VoxelShape glass = glassShape(state, level, pos, context);
		return state.getValue(BENCH) ? Shapes.or(glass, LabBenchBlock.shape(state.getValue(BASE))) : glass;
	}

	/** What is left where it stood once the glass is gone: its bench, held up as it was, or nothing. */
	public static BlockState emptied(BlockState state) {
		return state.getBlock() instanceof LabGlassBlock && state.getValue(BENCH)
			? ModBlocks.LAB_BENCH.getDefaultState().setValue(LabBenchBlock.BASE, state.getValue(BASE))
				.setValue(LabBenchBlock.HANG, state.getValue(HANG))
			: Blocks.AIR.defaultBlockState();
	}

	/**
	 * Its bench, with nothing left to hold it up, comes down with it in it, as scaffolding does ({@link BenchSupport}):
	 * the glass breaks as it does without Silk Touch, what it held spilling where it stood and the items in it dropping
	 * loose, and the bench drops as a bench.
	 */
	public void comeDown(BlockState state, ServerLevel level, BlockPos pos) {
		List<FluidStack> spilled = new ArrayList<>();
		for (FluidStack held : held(level, pos))
			spilled.add(held.copy());
		level.destroyBlock(pos, true);
		LabGlass.spill(level, pos, spilled);
	}

	/**
	 * Its item, holding what it holds ({@link LabGlassItem#keep}), as it comes away whole: what it would have dropped
	 * loose as it went goes with the item instead.
	 */
	protected ItemStack whole(BlockState state, Level level, BlockPos pos) {
		ItemStack item = new ItemStack(asItem());
		if (level.getBlockEntity(pos) instanceof KeepsContents piece) {
			keepIn(item, state, piece);
			piece.goesWhole();
		}
		return item;
	}

	/**
	 * Puts what {@code piece} holds into {@code item}, its item come away whole, and says whether it held anything: as
	 * its save ({@link LabGlassItem#keep}), unless a piece keeps it otherwise (a hand flask, as a flask holds it).
	 */
	protected boolean keepIn(ItemStack item, BlockState state, KeepsContents piece) {
		CompoundTag kept = piece.kept();
		if (kept == null)
			return false;
		LabGlassItem.keep(item, kept, state);
		return true;
	}

	/** What it holds, to spill when it shatters. */
	protected List<FluidStack> held(Level level, BlockPos pos) {
		return List.of();
	}

	/** Right-clicked with nothing a piece uses: an empty hand lifts it out. */
	@Override
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
		BlockHitResult hit) {
		return lift(state, level, pos, player, hand);
	}

	/**
	 * Lifts it out into the player's empty hand (Taran, 2026-11-30: "pick up flasks by right clicking with an empty
	 * hand and the bench is left behind"), whole and holding what it holds; its bench, if it stands in one, stays. Only
	 * the main hand, so a click with something in hand never lifts it into the other; never a cracked piece, about to
	 * give way; and only where the player could break it.
	 */
	protected InteractionResult lift(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand) {
		if (hand != InteractionHand.MAIN_HAND || !player.getItemInHand(hand).isEmpty() || player.isShiftKeyDown()
			|| LabGlass.cracked(state) || !player.mayBuild())
			return InteractionResult.PASS;
		if (level.isClientSide)
			return InteractionResult.SUCCESS;
		BlockEvent.BreakEvent event = new BlockEvent.BreakEvent(level, pos, state, player);
		if (MinecraftForge.EVENT_BUS.post(event))
			return InteractionResult.FAIL;
		ItemStack item = whole(state, level, pos);
		level.setBlock(pos, emptied(state), Block.UPDATE_ALL);
		level.gameEvent(player, GameEvent.BLOCK_DESTROY, pos);
		player.setItemInHand(hand, item);
		level.playSound(null, pos, SoundEvents.GLASS_HIT, SoundSource.PLAYERS, 0.5f, 1.3f);
		return InteractionResult.SUCCESS;
	}

	/**
	 * The glass breaks where it stands, with the sound and shards of glass breaking: the bench it stands in, if any,
	 * stays.
	 */
	public static void breakGlass(Level level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (!(state.getBlock() instanceof LabGlassBlock) || !state.getValue(BENCH)) {
			level.destroyBlock(pos, false);
			return;
		}
		level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(state));
		level.setBlock(pos, emptied(state), Block.UPDATE_ALL);
		level.gameEvent(GameEvent.BLOCK_DESTROY, pos, GameEvent.Context.of(state));
	}

	/**
	 * Its loot table gives its item only to Silk Touch, and never for a cracked piece, and a bench under it drops as a
	 * bench. Its item, if it drops, holds what it held ({@link #keepIn}).
	 */
	@Override
	public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
		List<ItemStack> drops = super.getDrops(state, params);
		BlockEntity be = params.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
		if (!(be instanceof KeepsContents piece) || LabGlass.cracked(state))
			return drops;
		for (ItemStack drop : drops)
			if (drop.is(asItem())) {
				if (keepIn(drop, state, piece))
					piece.goesWhole();
				break;
			}
		return drops;
	}

	/**
	 * Broken by a player: with Silk Touch it comes away whole, holding what it held; otherwise the glass shatters, what
	 * it held spilling where it stood. In a bench, only the glass goes and the bench stays where it was, as it does when
	 * the glass is lifted out.
	 */
	@Override
	public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player, boolean willHarvest,
		FluidState fluid) {
		if (level.isClientSide)
			return !state.getValue(BENCH) && super.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid);
		boolean silk = willHarvest && !LabGlass.cracked(state)
			&& EnchantmentHelper.hasSilkTouch(player.getMainHandItem());
		List<FluidStack> spilled = new ArrayList<>();
		if (!silk && !player.isCreative())
			for (FluidStack held : held(level, pos))
				spilled.add(held.copy());
		if (!state.getValue(BENCH)) {
			// what it holds goes into the item its loot table gives Silk Touch, so nothing it holds falls out loose
			if (silk && level.getBlockEntity(pos) instanceof KeepsContents piece && piece.kept() != null)
				piece.goesWhole();
			boolean removed = super.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid);
			if (removed && level instanceof ServerLevel server)
				LabGlass.spill(server, pos, spilled);
			return removed;
		}
		if (silk && !player.isCreative())
			Block.popResource(level, pos, whole(state, level, pos));
		breakGlass(level, pos);
		if (level instanceof ServerLevel server)
			LabGlass.spill(server, pos, spilled);
		return false;
	}

	/**
	 * A sneaking wrench lifts it out whole into the inventory, as an empty hand does, leaving its bench; a cracked piece
	 * comes apart as Create's parts do, glass and all.
	 */
	@Override
	public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		Player player = context.getPlayer();
		if (player == null || LabGlass.cracked(state))
			return IWrenchable.super.onSneakWrenched(state, context);
		if (!(level instanceof ServerLevel))
			return InteractionResult.SUCCESS;
		if (MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, pos, state, player)))
			return InteractionResult.SUCCESS;
		ItemStack item = whole(state, level, pos);
		level.setBlock(pos, emptied(state), Block.UPDATE_ALL);
		if (!player.isCreative())
			player.getInventory().placeItemBackInInventory(item);
		IWrenchable.playRemoveSound(level, pos);
		return InteractionResult.SUCCESS;
	}

	@Override
	public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (LabGlass.cracked(state))
			LabGlass.shatter(level, pos, held(level, pos));
	}

	/**
	 * A cracked piece set down anywhere, as a piston or contraption moving it does, still gives way: its shatter is
	 * scheduled again where it now stands, unless one already is. Set down in a bench nothing holds up, it comes down
	 * once the tick is over.
	 */
	@Override
	public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
		super.onPlace(state, level, pos, old, moving);
		if (!level.isClientSide && LabGlass.cracked(state) && !level.getBlockTicks().hasScheduledTick(pos, this))
			level.scheduleTick(pos, this, LabGlass.SHATTERS_AFTER);
		if (state.getValue(BENCH) && !old.is(this))
			BenchSupport.fall(level, pos);
	}

	@Override
	public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
		return false;
	}

	@Override
	public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
		return true;
	}
}
