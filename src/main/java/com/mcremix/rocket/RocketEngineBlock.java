package com.mcremix.rocket;

import java.util.List;

import javax.annotation.Nullable;

import com.mcremix.registry.ModItems;
import com.mcremix.registry.ModRocket;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The engine section (0.47.0): the rocket's bottom, three blocks across and two tall. One big engine, a titanium
 * chamber and turbopump over a steel bell, inside a body standing on four fins that are its legs, so it lands where
 * there is no pad. It burns while {@link #LIT}, Blazing hot: the nose lights it three seconds before lift-off, and it
 * goes out when the rocket lands.
 * <p>
 * Since 0.54.0 its bell glows hotter the longer it burns ({@link #HEAT}, red through to white), and a landing faster
 * than {@link RocketPlan#SOFT_LANDING} crumples its legs ({@link #CRUMPLED}): it can't launch again until they're
 * mended with {@link #MEND_SHEETS} titanium sheets (Taran's card). Broken and placed again, it stays crumpled.
 */
public class RocketEngineBlock extends RocketSectionBlock<RocketPartBlockEntity> {
	public static final BooleanProperty LIT = BlockStateProperties.LIT;
	/** How hot its bell glows while it burns: 0 as it lights, up to 3, white hot. */
	public static final IntegerProperty HEAT = IntegerProperty.create("heat", 0, 3);
	public static final BooleanProperty CRUMPLED = BooleanProperty.create("crumpled");
	/** Titanium sheets its legs take to mend, one each. */
	public static final int MEND_SHEETS = 4;

	public RocketEngineBlock(Properties properties) {
		super(properties, RocketSection.Kind.ENGINE);
	}

	@Override
	protected IntegerProperty partProperty() {
		return PART_18;
	}

	@Override
	protected BlockState defaults(BlockState state) {
		return state.setValue(LIT, false).setValue(HEAT, 0).setValue(CRUMPLED, false);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(LIT, HEAT, CRUMPLED));
	}

	public static boolean isEngine(BlockState state) {
		return state.getBlock() instanceof RocketEngineBlock;
	}

	public static boolean isLit(BlockState state) {
		return isEngine(state) && state.getValue(LIT);
	}

	public static boolean isCrumpled(BlockState state) {
		return isEngine(state) && state.getValue(CRUMPLED);
	}

	/**
	 * How bright a part is: the core, where the bell is, glows while it burns. Asked of every state as the block is
	 * made, before it knows its kind, so it goes by the engine's.
	 */
	public static int light(BlockState state) {
		return isLit(state) && state.getValue(PART_18) == RocketSection.Kind.ENGINE.core() ? 15 : 0;
	}

	/** Lit or put out, cooling as it goes out. */
	public static BlockState lit(BlockState state, boolean on) {
		return state.setValue(LIT, on).setValue(HEAT, 0);
	}

	// ------------------------------------------------------------------------------------------------ crumpled

	/** A crumpled engine's item stays crumpled, as its loot table keeps the state. */
	@Override
	public BlockState placedState(BlockState state, ItemStack stack) {
		return crumpled(stack) ? state.setValue(CRUMPLED, true) : state;
	}

	public static boolean crumpled(ItemStack stack) {
		CompoundTag tag = stack.getTag();
		return tag != null && "true".equals(tag.getCompound("BlockStateTag").getString(CRUMPLED.getName()));
	}

	/** Titanium sheets used on a crumpled engine, at any part, mend its legs; anything else does what it always has. */
	@Override
	@SuppressWarnings("deprecation")
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
		BlockHitResult hit) {
		ItemStack held = player.getItemInHand(hand);
		if (!state.getValue(CRUMPLED) || !held.is(ModItems.TITANIUM_SHEET.get()))
			return super.use(state, level, pos, player, hand, hit);
		if (held.getCount() < MEND_SHEETS && !player.getAbilities().instabuild) {
			if (!level.isClientSide)
				player.displayClientMessage(Component.translatable("esoterra_core.rocket.mend_short", MEND_SHEETS)
					.withStyle(ChatFormatting.GOLD), true);
			return InteractionResult.sidedSuccess(level.isClientSide);
		}
		if (level instanceof ServerLevel server) {
			mend(server, origin(pos, state));
			if (!player.getAbilities().instabuild)
				held.shrink(MEND_SHEETS);
			player.displayClientMessage(Component.translatable("esoterra_core.rocket.mended")
				.withStyle(ChatFormatting.GREEN), true);
		}
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	/** Its legs straight again, every part of it. */
	public void mend(ServerLevel level, BlockPos origin) {
		for (BlockPos part : RocketSection.parts(kind, origin)) {
			BlockState state = level.getBlockState(part);
			if (state.is(this) && state.getValue(CRUMPLED))
				level.setBlock(part, state.setValue(CRUMPLED, false), Block.UPDATE_ALL);
		}
		BlockPos middle = origin.offset(1, 0, 1);
		level.playSound(null, middle, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.8f, 1.2f);
		level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, defaultBlockState()), middle.getX() + .5,
			middle.getY() + .3, middle.getZ() + .5, 24, 1.2, 0.2, 1.2, 0.1);
	}

	@Override
	public void appendHoverText(ItemStack stack, @Nullable BlockGetter level, List<Component> tooltip,
		TooltipFlag flag) {
		super.appendHoverText(stack, level, tooltip, flag);
		if (crumpled(stack))
			tooltip.add(Component.translatable("esoterra_core.rocket.crumpled_item", MEND_SHEETS)
				.withStyle(ChatFormatting.GOLD));
	}

	@Override
	public Class<RocketPartBlockEntity> getBlockEntityClass() {
		return RocketPartBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends RocketPartBlockEntity> getBlockEntityType() {
		return ModRocket.ENGINE_BE.get();
	}
}
