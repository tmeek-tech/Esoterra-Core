package com.mcremix.hardmetals;

import com.mcremix.ores.LooseLumpsBlock;

/**
 * Manganese nodules lying loose on a deep ocean floor (0.127.0, the element goal's sixth stage, card 58's pick): black,
 * knobbly lumps of manganese and iron oxides that grew round a shark's tooth or a shell over millions of years, a few
 * millimetres in a million years, with cobalt, nickel and copper in them. They lie by the billion on the abyssal plains,
 * half sunk in the ooze ({@link ManganeseNoduleFeature}). One to three to a block, each nodule its own item. Leached in
 * sulfuric acid, they give manganese, and now and then a cobalt residue.
 */
public class ManganeseNoduleBlock extends LooseLumpsBlock {
	/** Each count's lumps facing north, as tools/gen_hard_metals.py models them (LUMPS). */
	private static final int[][][] LUMPS = {
		{ { 5, 5, 11, 11, 4 } },
		{ { 3, 4, 8, 9, 4 }, { 9, 8, 13, 12, 3 } },
		{ { 2, 3, 7, 8, 4 }, { 9, 4, 13, 8, 3 }, { 5, 10, 9, 14, 3 } } };

	public ManganeseNoduleBlock(Properties properties) {
		super(properties, LUMPS);
	}
}
