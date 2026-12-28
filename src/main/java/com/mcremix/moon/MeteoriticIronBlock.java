package com.mcremix.moon;

import com.mcremix.ores.LooseLumpsBlock;

/**
 * Pieces of an iron meteorite lying loose in and round the crater it dug on the moon (0.160.0; {@link Meteorite}):
 * iron torn into sharp-edged shards, with a sixteenth or so of nickel in it and a trace of osmium and iridium. One to
 * three to a block, each piece its own item, the same one a lump of the meteorite breaks into. In a vat, carbon
 * monoxide carries its nickel off and leaves a residue with the osmium and iridium in it.
 */
public class MeteoriticIronBlock extends LooseLumpsBlock {
	/** Each count's pieces facing north, boxed as tools/gen_meteorites.py models them (PIECES, turned). */
	private static final int[][][] PIECES_AT = {
		{ { 3, 5, 12, 11, 5 } },
		{ { 1, 2, 8, 8, 5 }, { 9, 9, 14, 13, 3 } },
		{ { 1, 1, 7, 7, 4 }, { 8, 5, 15, 10, 5 }, { 3, 10, 8, 14, 3 } } };

	public MeteoriticIronBlock(Properties properties) {
		super(properties, PIECES_AT);
	}
}
