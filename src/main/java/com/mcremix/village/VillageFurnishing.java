package com.mcremix.village;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mcremix.config.RemixConfig;
import com.mcremix.kiln.KilnBlock;
import com.mcremix.lantern.Lanterns;
import com.mcremix.registry.ModBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import net.minecraftforge.items.ItemStackHandler;

/**
 * What a village is furnished with, ruined or not (Taran, 2026-12-14): this mod's Furnace stands where its furnaces,
 * smokers and blast furnaces stood (Taran's card), cold, about a third of them with one to three charcoal left in the
 * firebox (Taran's card); and its lanterns are unlit, as every lantern the world generates is ({@link Lanterns}). Done
 * here as well as at world generation so that a village placed by command is the same.
 */
final class VillageFurnishing {
	/** The share of village Furnaces with a little charcoal left in them, and the most they have. */
	private static final float CHARCOAL_LEFT = 1 / 3f;
	private static final int MOST_CHARCOAL = 3;
	private static final long CHARCOAL = 0x6A09E667F3BCC909L;

	private VillageFurnishing() {}

	static StructureBlockInfo process(StructureBlockInfo info) {
		BlockState state = info.state();
		if (RemixConfig.get(RemixConfig.VILLAGE_FURNACES)
			&& (state.is(Blocks.FURNACE) || state.is(Blocks.SMOKER) || state.is(Blocks.BLAST_FURNACE))) {
			BlockState furnace = ModBlocks.KILN.getDefaultState()
				.setValue(KilnBlock.FACING, state.getValue(KilnBlock.FACING));
			return new StructureBlockInfo(info.pos(), furnace, charcoal(info.pos()));
		}
		if (Lanterns.enabled()) {
			BlockState unlit = Lanterns.unlit(state);
			if (unlit != state)
				return new StructureBlockInfo(info.pos(), unlit, null);
		}
		return info;
	}

	/** What a village Furnace has left in it: a third have a little charcoal in the firebox, the rest nothing. */
	private static CompoundTag charcoal(BlockPos pos) {
		RandomSource random = Collapse.roll(pos, CHARCOAL);
		if (random.nextFloat() >= CHARCOAL_LEFT)
			return null;
		ItemStackHandler firebox = new ItemStackHandler(1);
		firebox.setStackInSlot(0, new ItemStack(Items.CHARCOAL, 1 + random.nextInt(MOST_CHARCOAL)));
		CompoundTag tag = new CompoundTag();
		tag.put("Firebox", firebox.serializeNBT());
		return tag;
	}

	/**
	 * Sets each Furnace's chimney by what is left standing on it once the piece is worked, as placing one by hand does
	 * ({@link KilnBlock#chimneyClear}). Facings are read as the piece will be turned, since its blocks are not turned yet.
	 */
	static List<StructureBlockInfo> fitChimneys(List<StructureBlockInfo> infos, StructurePlaceSettings settings) {
		Block kiln = ModBlocks.KILN.get();
		Map<BlockPos, BlockState> at = null;
		List<StructureBlockInfo> out = infos;
		for (int i = 0; i < infos.size(); i++) {
			StructureBlockInfo info = infos.get(i);
			if (!info.state().is(kiln))
				continue;
			if (at == null) {
				at = new HashMap<>();
				for (StructureBlockInfo other : infos)
					at.put(other.pos(), other.state());
				out = new ArrayList<>(infos);
			}
			BlockState above = at.get(info.pos().above());
			Direction facing = info.state().mirror(settings.getMirror()).rotate(settings.getRotation())
				.getValue(KilnBlock.FACING);
			boolean clear = above == null || KilnBlock.chimneyClear(EmptyBlockGetter.INSTANCE, BlockPos.ZERO,
				above.mirror(settings.getMirror()).rotate(settings.getRotation()), facing);
			if (clear != info.state().getValue(KilnBlock.CHIMNEY))
				out.set(i, new StructureBlockInfo(info.pos(), info.state().setValue(KilnBlock.CHIMNEY, clear), info.nbt()));
		}
		return out;
	}
}
