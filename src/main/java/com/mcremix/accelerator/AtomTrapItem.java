package com.mcremix.accelerator;

import java.util.Map;
import java.util.function.Consumer;

import com.mcremix.element.Element;
import com.mcremix.element.PeriodicTable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/**
 * An Atom Trap holding one atom of its element (0.134.0): what a cyclotron makes. It is in its element's tag, so
 * holding it counts for the element's square in the Periodic Table; it sets down the same block an empty trap does,
 * holding its atom, and is drawn in slots and the hand with its atom moving (card 139's pick). Sealed, the atom keeps
 * for good, so its tooltip says how long it would last out of the trap.
 */
public class AtomTrapItem extends BlockItem {
	private final String element;

	public AtomTrapItem(Block block, Properties properties, String element) {
		super(block, properties);
		this.element = element;
	}

	public Element element() {
		return PeriodicTable.byId(element);
	}

	/** The empty trap is its block's item; a filled one only sets the block down. */
	@Override
	public void registerBlocks(Map<Block, Item> map, Item item) {}

	@Override
	public void removeFromBlockToItemMap(Map<Block, Item> map, Item item) {}

	@Override
	public String getDescriptionId() {
		return getOrCreateDescriptionId();
	}

	/** The block it sets down holds its atom. */
	@Override
	protected boolean updateCustomBlockEntityTag(BlockPos pos, Level level, Player player, ItemStack stack,
		BlockState state) {
		boolean changed = super.updateCustomBlockEntityTag(pos, level, player, stack, state);
		if (level.getBlockEntity(pos) instanceof AtomTrapBlockEntity trap) {
			trap.setElement(element());
			return true;
		}
		return changed;
	}

	@Override
	public void initializeClient(Consumer<IClientItemExtensions> consumer) {
		consumer.accept(com.mcremix.client.AtomTrapItemRenderer.EXTENSIONS);
	}
}
