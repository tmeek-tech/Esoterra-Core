package com.mcremix.earths;

/**
 * What a sacrificial anode is cast from (0.122.0, card 29's pick). A metal more eager to corrode than iron, bolted to
 * iron or steel, corrodes in its place: magnesium is the more eager of the two, so it reaches twice as far along the
 * metal and is eaten twice as fast; zinc reaches half as far and lasts twice as long.
 */
public enum AnodeMetal {
	MAGNESIUM("magnesium", 16, 1000),
	ZINC("zinc", 8, 2000);

	public final String id;
	/** How far along joined iron and steel it reaches, in blocks, counted from the block it is bolted to. */
	public final int reach;
	/**
	 * Steps of rust it takes in the iron's place before it is eaten away, over its four looks (card 30's pick): a block
	 * rusts through in three, so magnesium takes the rust of about 330 blocks and zinc of about 660. Wet iron rusts a
	 * step every 200 seconds or so with fast weathering on, so a magnesium anode covering 17 wet blocks lasts about
	 * three hours of play, and zinc covering 9 about twelve.
	 */
	public final int life;

	AnodeMetal(String id, int reach, int life) {
		this.id = id;
		this.reach = reach;
		this.life = life;
	}

	/** The chance each step of rust it takes eats it a look further. */
	public float wearChance() {
		return (SacrificialAnodeBlock.LOOKS) / (float) life;
	}
}
