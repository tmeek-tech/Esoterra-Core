package com.mcremix.pile;

import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A control rod (0.132.0, cards 105 and 109's picks): a length of neutron absorber in a steel sheath, a block that
 * Create's contraptions carry into a shaft through a graphite pile and out again. Anywhere inside the pile's box it
 * takes neutrons by the square of the flux where it is ({@link PileCore}), and it is counted while a piston, gantry or
 * rope pulley still has it moving. Each kind wears out as its absorber is used up, in sixteen steps, worth a little
 * less each step: boron carbide and cadmium soon, silver-indium-cadmium later, hafnium, whose isotopes take neutrons
 * one after another, last of all ({@link Kind}). A rod comes away with its wear.
 */
public class ControlRodBlock extends RotatedPillarBlock {
	public static final IntegerProperty WEAR = IntegerProperty.create("wear", 0, 15);
	public static final int STEPS = 16;
	private static final Map<Direction.Axis, VoxelShape> SHAPES = Map.of(Direction.Axis.Y, box(2, 0, 2, 14, 16, 14),
		Direction.Axis.X, box(0, 2, 2, 16, 14, 14), Direction.Axis.Z, box(2, 2, 0, 14, 14, 16));

	/**
	 * What each absorber is worth to the pile, a block of it fresh, and how much neutron flux, in kJ of a fresh slug's
	 * power where it stands, wears it a step: a step of boron carbide's lasts about an hour and a half of full power in
	 * the middle of an eight-block pile.
	 */
	public enum Kind {
		BORON_CARBIDE(1.0, 400_000), CADMIUM(1.0, 250_000), SILVER_INDIUM_CADMIUM(0.9, 800_000), HAFNIUM(0.85, 1_600_000);

		public final double worth;
		public final double wearsEvery;

		Kind(double worth, double wearsEvery) {
			this.worth = worth;
			this.wearsEvery = wearsEvery;
		}
	}

	public final Kind kind;

	public ControlRodBlock(Properties properties, Kind kind) {
		super(properties);
		this.kind = kind;
		registerDefaultState(defaultBlockState().setValue(WEAR, 0));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(WEAR));
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPES.get(state.getValue(AXIS));
	}

	/** What a block of this rod is worth to a pile now: less by a sixteenth of its fresh worth for each step of wear. */
	public double worth(BlockState state) {
		return kind.worth * (1 - state.getValue(WEAR) / (double) STEPS);
	}

	/** Its wear on an item, as its loot table copies it there ({@code BlockStateTag}). */
	public static int wear(ItemStack stack) {
		CompoundTag states = stack.getTagElement(BlockItem.BLOCK_STATE_TAG);
		if (states == null)
			return 0;
		try {
			return Math.max(0, Math.min(STEPS - 1, Integer.parseInt(states.getString(WEAR.getName()))));
		} catch (NumberFormatException e) {
			return 0;
		}
	}

	@Override
	public void appendHoverText(ItemStack stack, @Nullable BlockGetter level, List<Component> tooltip, TooltipFlag flag) {
		int wear = wear(stack);
		if (wear > 0)
			tooltip.add(Component.translatable("block.esoterra_core.control_rod.worn",
				Math.round(100.0 * wear / STEPS)).withStyle(ChatFormatting.GRAY));
	}
}
