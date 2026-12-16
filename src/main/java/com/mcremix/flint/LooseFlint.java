package com.mcremix.flint;

import javax.annotation.Nullable;

import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraftforge.common.Tags;

/**
 * Flint is placeable (0.108.0, Taran's ask): used on a block it goes down as {@link LooseFlintBlock} where a block
 * would, a little dark grey cube, or adds a second cube to one already there. Vanilla's flint is no block item, so
 * {@code ItemMixin} sends its {@code useOn} here, after the block clicked has had its say (a chest still opens) and
 * after {@link Knapping}, which takes a click on stone unless the player is sneaking. Forge's placing events and block
 * snapshots wrap it as they wrap any block item, so claims and the like still stop it. A Deployer holding flint sets it
 * down too, wherever it isn't knapping.
 */
public final class LooseFlint {
	private LooseFlint() {}

	/**
	 * What a chunk generating puts in place of {@code state} at {@code pos}, or null for {@code state} itself: a stone
	 * button pressed flat on a floor, as WWOO scatters over its deserts and badlands for pebbles, becomes loose flint
	 * (Taran, 2026-12-08: "replace stone buttons with WWOO installed"), turned as the button was, two cubes one time in
	 * three by where it lies. A button that isn't pressed is one that works, as in a structure's door, so it stays. In a
	 * desert ({@code #forge:is_desert}) the pebble goes down as nothing at all (Taran, 2026-12-16: "take the flint out of
	 * deserts on the surface"), so it comes back as air. {@code WorldGenRegionMixin} asks it of every block set while a
	 * chunk generates.
	 */
	@Nullable
	public static BlockState fromButton(BlockState state, BlockPos pos, Holder<Biome> biome) {
		if (!state.is(Blocks.STONE_BUTTON) || state.getValue(ButtonBlock.FACE) != AttachFace.FLOOR
			|| !state.getValue(ButtonBlock.POWERED))
			return null;
		if (biome.is(Tags.Biomes.IS_DESERT))
			return Blocks.AIR.defaultBlockState();
		return FlintTools.LOOSE_FLINT.get().defaultBlockState()
			.setValue(LooseFlintBlock.PIECES, Math.floorMod(Mth.getSeed(pos), 3) == 0 ? 2 : 1)
			.setValue(LooseFlintBlock.FACING, state.getValue(ButtonBlock.FACING));
	}

	/**
	 * Places loose flint as {@code BlockItem#place} places a block, with the flint in hand as the item. Where it won't go
	 * (no floor under it, no room) it passes, as flint always did, so an item in the other hand can be used instead.
	 */
	public static InteractionResult place(UseOnContext use) {
		BlockPlaceContext context = new BlockPlaceContext(use);
		Level level = context.getLevel();
		if (!context.canPlace())
			return InteractionResult.PASS;
		BlockPos pos = context.getClickedPos();
		Player player = context.getPlayer();
		LooseFlintBlock block = FlintTools.LOOSE_FLINT.get();
		BlockState state = block.getStateForPlacement(context);
		if (state == null || !state.canSurvive(level, pos)
			|| !level.isUnobstructed(state, pos, player == null ? CollisionContext.empty() : CollisionContext.of(player)))
			return InteractionResult.PASS;
		if (!level.setBlock(pos, state, Block.UPDATE_ALL_IMMEDIATE))
			return InteractionResult.PASS;

		ItemStack held = context.getItemInHand();
		if (player instanceof ServerPlayer server)
			CriteriaTriggers.PLACED_BLOCK.trigger(server, pos, held);
		SoundType sound = state.getSoundType(level, pos, player);
		level.playSound(player, pos, sound.getPlaceSound(), SoundSource.BLOCKS, (sound.getVolume() + 1f) / 2f,
			sound.getPitch() * .8f);
		level.gameEvent(GameEvent.BLOCK_PLACE, pos, GameEvent.Context.of(player, state));
		if (player == null || !player.getAbilities().instabuild)
			held.shrink(1);
		return InteractionResult.sidedSuccess(level.isClientSide);
	}
}
