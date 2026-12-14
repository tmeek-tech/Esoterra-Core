package com.mcremix.polonium;

import com.mcremix.heat.HeatLevel;
import com.mcremix.kiln.KilnBlockEntity;
import com.mcremix.registry.ModPileUses;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The polonium heater (0.133.0, cards 125 to 127): a squat steel drum, finned, with a window in each side through which
 * its polonium's faint blue glow shows, the air round it lit by its rays. Heat with no fuel and no power, for a few
 * months: Lunokhod kept warm through the lunar nights by one. Set a basin, a boiler or a kiln on it as on a fire of its
 * heat ({@link #HEAT}), which falls by itself as its polonium turns to lead. See {@link PoloniumHeaterBlockEntity}.
 */
public class PoloniumHeaterBlock extends Block implements IBE<PoloniumHeaterBlockEntity>, IWrenchable {
	/** How hot it is now, as everything set on it reads it ({@code HeatSources}, the basin mixin, boilers). */
	public static final EnumProperty<HeatLevel> HEAT = EnumProperty.create("heat", HeatLevel.class, HeatLevel.COLD,
		HeatLevel.WARM, HeatLevel.HOT, HeatLevel.SEARING);

	public PoloniumHeaterBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(HEAT, HeatLevel.COLD));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(HEAT));
	}

	/** Set down holding polonium, it shows its heat at once, not cold for a tick until it looks. */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(HEAT,
			PoloniumHeaterBlockEntity.heatOfItem(context.getItemInHand(), context.getLevel()));
	}

	/** Its glow through its windows, brighter the hotter: never much, as polonium's own is faint. */
	public static int lightLevel(BlockState state) {
		return switch (state.getValue(HEAT)) {
			case COLD -> 0;
			case WARM -> 3;
			case HOT -> 5;
			default -> 7;
		};
	}

	/** Create's boilers read its heat as a fire's of the same heat: Searing boils like a fed blaze burner. */
	public static float boilerHeat(Level level, BlockPos pos, BlockState state) {
		return KilnBlockEntity.boilerHeatOf(state.getValue(HEAT));
	}

	/** A polonium bead in hand goes in. */
	@Override
	@SuppressWarnings("deprecation")
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
		BlockHitResult hit) {
		ItemStack held = player.getItemInHand(hand);
		if (!PoloniumHeaterBlockEntity.feeds(held))
			return InteractionResult.PASS;
		return onBlockEntityUse(level, pos, be -> be.feed(player, held));
	}

	@Override
	@SuppressWarnings("deprecation")
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
		IBE.onRemove(state, level, pos, newState);
	}

	@Override
	public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
		return false;
	}

	@Override
	public Class<PoloniumHeaterBlockEntity> getBlockEntityClass() {
		return PoloniumHeaterBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends PoloniumHeaterBlockEntity> getBlockEntityType() {
		return ModPileUses.POLONIUM_HEATER_BE.get();
	}
}
