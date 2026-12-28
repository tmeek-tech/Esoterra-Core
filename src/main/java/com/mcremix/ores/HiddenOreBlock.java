package com.mcremix.ores;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * An ore that can't be told from the rock round it until ultraviolet shines on it (0.158.0; Taran, 2026-12-28): scheelite
 * and powellite, pale grains nobody would look at twice by torchlight, as scheelite is easily taken for quartz in real
 * rock. It is drawn with its rock's own models, picked as the rock's are, and breaks as its rock does, no harder, with
 * its sound; Jade gives it the rock's name ({@link com.mcremix.compat.jade.HiddenOreLooks}). Only a UV Lamp shows it
 * (client/uv). Mined, it gives its mineral whether or not anyone knew it was there.
 */
public class HiddenOreBlock extends Block {
	public final Mineral mineral;
	public final Host host;

	public HiddenOreBlock(Properties properties, Mineral mineral, Host host) {
		super(properties);
		this.mineral = mineral;
		this.host = host;
	}

	/** The rock it looks like, or itself where that rock is not in the game. */
	public BlockState rock() {
		Block rock = ForgeRegistries.BLOCKS.getValue(host.block);
		return rock == null || rock.defaultBlockState().isAir() ? defaultBlockState() : rock.defaultBlockState();
	}
}
