package com.mcremix.magnets;

import java.util.Locale;

/**
 * The three rare-earth magnets (0.130.0, card 80's pick), each by its real grade: how strong a field it gives a Power
 * Grid rotor, how much of that it gives up as it warms and gets back as it cools, the temperature past which it loses
 * its magnetization for good, and where it has none left (its Curie point).
 * <ul>
 * <li>Neodymium-iron-boron (an N grade): the strongest magnet there is, but it fades 0.12% a degree, and past 80 °C it
 * starts to lose its magnetism for good, all of it by 310 °C.</li>
 * <li>With dysprosium in place of a little of its neodymium (a UH grade): a shade weaker, but good to 180 °C. That is
 * what the world's dysprosium goes into, the magnets of electric cars and wind turbines that run hot.</li>
 * <li>Samarium-cobalt (Sm2Co17): weaker still, but it fades only 0.03% a degree and holds to 300 °C, its Curie point
 * past 800 °C.</li>
 * </ul>
 * A Power Grid winding gives a rotor about 10.5 at saturation, so even samarium-cobalt beats a winding, with no current
 * spent on it.
 */
public enum MagnetKind {
	NEODYMIUM(14f, 0.0012f, 80f, 310f),
	NEODYMIUM_DYSPROSIUM(13.5f, 0.0011f, 180f, 350f),
	SAMARIUM_COBALT(11.5f, 0.0003f, 300f, 820f);

	/** The room temperature its field is given at. */
	public static final float ROOM = 20f;

	/** Its field at room temperature, fully magnetized, as a Power Grid rotor counts field. */
	public final float field;
	/** The share of its field it gives up for each degree over {@link #ROOM}, and gets back as it cools. */
	public final float fade;
	/** Past this, in degrees Celsius, it loses magnetization for good. */
	public final float limit;
	/** Its Curie point: here it has lost all its magnetization. */
	public final float curie;

	MagnetKind(float field, float fade, float limit, float curie) {
		this.field = field;
		this.fade = fade;
		this.limit = limit;
		this.curie = curie;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	/** The share of its field it keeps at {@code celsius} while magnetized, before any lasting loss. */
	public float warmShare(float celsius) {
		return Math.max(0f, 1f - fade * Math.max(0f, celsius - ROOM));
	}

	/**
	 * The most magnetization it can keep once it has been as hot as {@code celsius}: all of it up to its limit, then
	 * less and less, none at its Curie point.
	 */
	public float lastingShare(float celsius) {
		if (celsius <= limit)
			return 1f;
		return Math.max(0f, 1f - (celsius - limit) / (curie - limit));
	}
}
