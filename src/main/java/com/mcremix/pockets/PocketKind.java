package com.mcremix.pockets;

import javax.annotation.Nullable;

import com.mcremix.McRemix;
import com.mcremix.ores.Host;
import com.mcremix.ores.Mineral;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;

/**
 * The crystal pockets (0.170.0), one for each mineral a player has little use for (Taran, 2026-12-31: "Are you able to
 * make the useless ores like a treasure hunt? Maybe give them things that indicate their presence and finding them should
 * feel like a satisfying discovery"). Each is after a real one, and grows its crystals in the hollow such crystals grow in.
 * They stand in the order of the notes their showpieces ring, the heaviest mineral the lowest ({@link ShowpieceBlock}).
 */
public enum PocketKind implements StringRepresentable {
	/** Native bismuth in feathers of metal, as at Schneeberg in Saxony, in an upright pipe with ledges. */
	NATIVE_BISMUTH(Mineral.NATIVE_BISMUTH, Host.VEIN_QUARTZ, Form.PIPE, "rock_crystal", 0.2f, "bismuth_ochre", 0xF2DFD8),
	/**
	 * Calaverite, gold's telluride, on purple fluorite in tuff, as in the Cresson Vug, the room Cripple Creek's miners broke
	 * into in 1914: a tall chamber, wider at its foot.
	 */
	CALAVERITE(Mineral.CALAVERITE, Host.TUFF, Form.CHAMBER, "calaverite", 0, "mustard_gold", 0xFFE9A0),
	/** Wolframite's black blades among points of quartz in a flat vein, as at Panasqueira in Portugal. */
	WOLFRAMITE(Mineral.WOLFRAMITE, Host.VEIN_QUARTZ, Form.LOW, "rock_crystal", 0.35f, "tungstic_ochre", 0xE8E4EC),
	/** Arsenopyrite's silver-white wedges in a tall cleft, as at Freiberg in Saxony; nothing much grows over it. */
	ARSENOPYRITE(Mineral.ARSENOPYRITE, Host.VEIN_QUARTZ, Form.CLEFT, "rock_crystal", 0.25f, "scorodite", 0xF6F4E8),
	/** Molybdenite's leaves among quartz in a pipe, as at Kingsgate in New South Wales. */
	MOLYBDENITE(Mineral.MOLYBDENITE, Host.VEIN_QUARTZ, Form.PIPE, "rock_crystal", 0.35f, "molybdic_ochre", 0xDDE4F4),
	/** Stibnite's swords, as at Ichinokawa in Japan, in a tall cleft. */
	STIBNITE(Mineral.STIBNITE, Host.VEIN_QUARTZ, Form.CLEFT, "rock_crystal", 0.15f, "antimony_ochre", 0xD6E2F6),
	/** Barite in roses the red of the sandstone they grew in, as round Noble in Oklahoma, in a low room. */
	BARITE(Mineral.BARITE, Host.RED_SANDSTONE, Form.LOW, "barite", 0, null, 0xFBE6CC),
	/** Celestine's pale blue blades all over a low hollow in limestone, as in Crystal Cave in Ohio. */
	CELESTINE(Mineral.CELESTINE, Host.LIMESTONE, Form.LOW, "celestine", 0, null, 0xCFE6FA);

	/** The shape of a pocket's hollow ({@link Hollow}). */
	public enum Form {
		/** A tall narrow crack, longer than it is high. */
		CLEFT,
		/** A tall room, widest near its foot and drawn in at its top. */
		CHAMBER,
		/** A wide low room with an uneven floor and roof. */
		LOW,
		/** An upright pipe that winds as it rises, ledges round it. */
		PIPE
	}

	@SuppressWarnings("deprecation")
	public static final EnumCodec<PocketKind> CODEC = StringRepresentable.fromEnum(PocketKind::values);

	/** The steps of a major scale, in semitones: the note each kind's showpiece rings, by its place in the list. */
	private static final int[] SCALE = { 0, 2, 4, 5, 7, 9, 11, 12 };

	public final Mineral mineral;
	/** The rock its thread and its walls are of. */
	public final Host rock;
	public final Form form;
	/** What grows between its crystals, by its cluster's name without the ending, and how much of the pocket's is that. */
	public final String company;
	public final float companyShare;
	/** What its ore rusts to in the open, or null where it does not. */
	@Nullable
	public final String ochre;
	/** The colour its crystals glint in. */
	public final int glint;

	PocketKind(Mineral mineral, Host rock, Form form, String company, float companyShare, @Nullable String ochre, int glint) {
		this.mineral = mineral;
		this.rock = rock;
		this.form = form;
		this.company = company;
		this.companyShare = companyShare;
		this.ochre = ochre;
		this.glint = glint;
	}

	/** The mineral's name, which its items, blocks, structure and advancement are named after. */
	public String id() {
		return mineral.id;
	}

	/** How many semitones over the lowest showpiece's note this one's is. */
	public int note() {
		return SCALE[ordinal()];
	}

	/** The structure that lays its pockets. */
	public ResourceLocation structure() {
		return McRemix.asResource(id() + "_pocket");
	}

	@Override
	public String getSerializedName() {
		return id();
	}
}
