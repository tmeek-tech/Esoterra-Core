package com.mcremix.hardmetals;

import java.util.List;
import java.util.function.DoubleSupplier;

import javax.annotation.Nullable;

import org.patryk3211.powergrid.collections.ModdedBlocks;
import org.patryk3211.powergrid.config.ResistanceValues;
import org.patryk3211.powergrid.electricity.basinheater.BasinHeaterBlock;
import org.patryk3211.powergrid.electricity.basinheater.BasinHeaterBlockEntity;

import com.mcremix.registry.ModHardMetals;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A basin heater wound of a better wire than Power Grid's iron (0.127.0, card 52's pick; {@link HeaterWire}): the
 * Nichrome Heater, which holds {@link com.mcremix.heat.HeatLevel#SEARING Searing} in plain air, and the Tungsten
 * Heater, which goes on to {@link com.mcremix.heat.HeatLevel#BLAZING Blazing} with argon piped into it and burns out
 * without ({@link ElementHeaterBlockEntity}). Each is Power Grid's basin heater in all else: the same shape and
 * terminals, the same resistance and the same heat for the same power, under a basin, a Furnace, a boiler or anything
 * else heated from below. A burnt-out tungsten heater ({@link #BURNT}) takes a Tungsten Filament to mend.
 */
public class ElementHeaterBlock extends BasinHeaterBlock {
	/** Its element has burnt away: no current passes until it is rewound. Only ever set on a tungsten heater. */
	public static final BooleanProperty BURNT = BooleanProperty.create("burnt");

	public final HeaterWire wire;

	public ElementHeaterBlock(Properties properties, HeaterWire wire) {
		super(properties);
		this.wire = wire;
		registerDefaultState(defaultBlockState().setValue(BURNT, false));
	}

	public static ElementHeaterBlock nichrome(Properties properties) {
		return new ElementHeaterBlock(properties, HeaterWire.NICHROME);
	}

	public static ElementHeaterBlock tungsten(Properties properties) {
		return new ElementHeaterBlock(properties, HeaterWire.TUNGSTEN);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(BURNT);
	}

	/** A Tungsten Filament mends a burnt-out tungsten heater. */
	@Override
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
		BlockHitResult hit) {
		ItemStack held = player.getItemInHand(hand);
		if (wire != HeaterWire.TUNGSTEN || held.isEmpty() || !held.is(ModHardMetals.TUNGSTEN_FILAMENT.get())
			|| !state.getValue(BURNT))
			return super.use(state, level, pos, player, hand, hit);
		if (!level.isClientSide && level.getBlockEntity(pos) instanceof ElementHeaterBlockEntity heater) {
			heater.mend();
			if (!player.getAbilities().instabuild)
				held.shrink(1);
		}
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	/** A burnt-out one, picked up, says so: it comes away burnt out (its loot table copies the state) and goes back so. */
	@Override
	public void appendHoverText(ItemStack stack, @Nullable BlockGetter level, List<Component> tooltip,
		TooltipFlag flag) {
		super.appendHoverText(stack, level, tooltip, flag);
		CompoundTag states = stack.getTagElement(BlockItem.BLOCK_STATE_TAG);
		if (states != null && "true".equals(states.getString(BURNT.getName())))
			tooltip.add(Component.translatable("esoterra_core.goggles.heater.burnt").withStyle(ChatFormatting.RED));
	}

	@Override
	public BlockEntityType<? extends BasinHeaterBlockEntity> getBlockEntityType() {
		return ModHardMetals.ELEMENT_HEATER_BE.get();
	}

	/** Both heaters take the resistance Power Grid's config gives its own basin heater. */
	public static void registerResistance() {
		ResistanceValues.register(new ResistanceValues.Provider() {
			@Override
			public DoubleSupplier get(Block block) {
				return block instanceof ElementHeaterBlock || block instanceof SinteringClampBlock
					? () -> ResistanceValues.get(ModdedBlocks.BASIN_HEATER.get()) : null;
			}

			@Override
			public DoubleSupplier get(Block block, String name) {
				return null;
			}
		});
	}
}
