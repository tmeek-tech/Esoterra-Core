package com.mcremix.element;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Where everything in an element's Bohr model goes (Taran, 0.118.0), in GUI pixels from the top left of its tooltip
 * component: the nucleus tinted in the element's colour with its symbol on it, each shell a ring a pixel wide, and its
 * electrons as small dots going round, the inner shells faster, the outer shell's brighter than the rest. Hydrogen,
 * nitrogen, oxygen and the halogens are drawn as the pairs they go about in: two atoms whose outer shells overlap, the
 * electrons they share between them (a pair for each bond) and the rest of their outer electrons in pairs on the far
 * sides. The element's name and atomic number go under it. Everything sits on whole GUI pixels, so it stays crisp at
 * every GUI scale and the electrons step round a pixel at a time.
 * <p>
 * Laid out here, from the widths the font gives the symbol and the caption, so the GameTests can check it on a server;
 * the client's BohrTooltipRenderer only draws it.
 */
public final class BohrModel {
	/** Whether the electrons go round, and whether the outer shell's are brighter (the cards' picks). */
	public static final boolean ORBIT = true, BRIGHT_VALENCE = true;
	/** Whether a diatomic element is drawn as its two atoms sharing electrons, or as one atom like the rest. */
	public static final boolean PAIRS = true;
	/** GUI pixels between shells, and from the nucleus' rim to the first. */
	public static final int STEP = 4;
	/**
	 * In a pair, how far the outer shell sits beyond the inner ones (further than STEP, to leave the shared electrons
	 * room clear of them), and how far the two outer shells overlap.
	 */
	public static final int BOND_STEP = 9, OVERLAP = 8;
	/** Seconds the innermost shell takes to go round once; the nth shell takes n times as long. */
	public static final double TURN = 3;
	/** Every shell's turn comes round whole in this many milliseconds (3 s times 1 to 7, times 60). */
	public static final long CYCLE = 1_260_000;
	/** The tooltip's own dark ground, which the nucleus is tinted over. */
	public static final int GROUND = 0x100010;
	public static final int RING = 0xFF4A4060, INNER = 0xFF96AACD, OUTER = 0xFFEBFAFF, GREY = 0xFFA8A8A8;
	/** An electron is a dot three pixels across: its middle and arms solid, its corners this faint. */
	public static final int CORNER = 0x59;
	/** How the nucleus is tinted: its inside dim, so the symbol reads on it, its rim nearly the element's colour. */
	public static final double FILL = 0.28, RIM = 0.85;
	/** The caption's height, a line of the font. */
	public static final int LINE = 8;

	public final Element element;
	/** What stands still, as rows of pixels of one colour: x, y, width, colour. */
	public final List<int[]> spans = new ArrayList<>();
	/** Each shell whose electrons go round. */
	public final List<Orbit> orbits = new ArrayList<>();
	/** Electrons that stay put, a pair's outer ones: x, y, colour. */
	public final List<int[]> electrons = new ArrayList<>();
	/** Where each nucleus' symbol is written, its top left; one for an atom, two for a pair. */
	public final List<int[]> symbols = new ArrayList<>();
	/** The rings, each as its centre and radius: x, y, r. */
	public final List<int[]> rings = new ArrayList<>();
	/** Each nucleus, its centre and radius: x, y, r. */
	public final List<int[]> nuclei = new ArrayList<>();
	/** The whole drawing's size, the caption's included, and the model's own above it. */
	public final int width, height, modelWidth, modelHeight, captionX, captionY;
	/** The widths it was laid out for. */
	public final int symbolWidth, captionWidth;
	/** Pixels painted so far, by row and then column, before they become spans. */
	private final Map<Integer, TreeMap<Integer, Integer>> canvas = new HashMap<>();

	/**
	 * Laid out by the widths the font gives the symbol and the caption, each without the pixel of space the font leaves
	 * after its last letter.
	 */
	public BohrModel(Element element, int symbolWidth, int captionWidth) {
		this.element = element;
		this.symbolWidth = symbolWidth;
		this.captionWidth = captionWidth;
		int rn = nucleusRadius(symbolWidth);
		int n = element.shells().size();
		if (PAIRS && element.diatomic()) {
			int outer = rn + STEP * (n - 1) + BOND_STEP, half = outer - OVERLAP / 2;
			modelWidth = 2 * (half + outer) + 3;
			modelHeight = 2 * outer + 3;
			width = Math.max(modelWidth, captionWidth);
			int cx = width / 2, cy = outer + 1;
			for (int side : new int[] { -1, 1 }) {
				int ax = cx + side * half;
				atom(symbolWidth, rn, ax, cy, n - 1);
				paintRing(ax, cy, outer, RING);
				// the outer electrons not shared, in pairs round the far side
				int pairs = (element.valence() - element.bondOrder()) / 2;
				double away = side < 0 ? Math.PI : 0, apart = 3.0 / outer;
				double[] spread = switch (pairs) {
					case 0 -> new double[0];
					case 1 -> new double[] { 0 };
					case 2 -> new double[] { -0.75, 0.75 };
					default -> new double[] { -1.15, 0, 1.15 };
				};
				for (double s : spread)
					for (double d : new double[] { -apart, apart })
						electrons.add(new int[] { ax + (int) Math.round(outer * Math.cos(away + s + d)),
							cy + (int) Math.round(outer * Math.sin(away + s + d)), OUTER });
			}
			// the shared electrons between them, a pair side by side for each bond, one from each atom
			int bonds = element.bondOrder();
			for (int j = 0; j < bonds; j++) {
				int y = cy + (int) Math.round((j - (bonds - 1) / 2.0) * 4);
				electrons.add(new int[] { cx - 2, y, OUTER });
				electrons.add(new int[] { cx + 2, y, OUTER });
			}
		} else {
			int outer = rn + STEP * n;
			modelWidth = modelHeight = 2 * outer + 3;
			width = Math.max(modelWidth, captionWidth);
			atom(symbolWidth, rn, width / 2, outer + 1, n);
		}
		captionX = (width - captionWidth) / 2;
		captionY = modelHeight + 2;
		height = captionY + LINE;
		toSpans();
	}

	/** Room for the symbol inside the rim, and never smaller than hydrogen's. */
	public static int nucleusRadius(int symbolWidth) {
		return Math.max(6, (int) Math.ceil(Math.hypot(symbolWidth / 2.0, 3.5)) + 1);
	}

	/** How far round the electrons have gone at this time, in seconds of a cycle every shell comes round whole in. */
	public static double seconds(long millis) {
		return ORBIT ? Math.floorMod(millis, CYCLE) / 1000.0 : 0;
	}

	/** Every electron at this time, the ones going round and the ones that stay put: x, y, colour. */
	public List<int[]> electronsAt(double seconds) {
		List<int[]> all = new ArrayList<>();
		for (Orbit orbit : orbits)
			for (int[] at : orbit.electrons(seconds))
				all.add(new int[] { at[0], at[1], orbit.colour() });
		all.addAll(electrons);
		return all;
	}

	/** An atom's nucleus and the first shells of it, round cx, cy, their electrons going round. */
	private void atom(int symbolWidth, int rn, int cx, int cy, int shellsDrawn) {
		List<Integer> shells = element.shells();
		for (int k = 0; k < shellsDrawn; k++) {
			int radius = rn + STEP * (k + 1);
			paintRing(cx, cy, radius, RING);
			boolean outermost = k == shells.size() - 1;
			orbits.add(new Orbit(cx, cy, radius, shells.get(k), k * 0.37 - Math.PI / 2, TURN * (k + 1),
				outermost || !BRIGHT_VALENCE ? OUTER : INNER));
		}
		// the nucleus: filled inside its rim, row by row, so nothing shows between them
		Map<Integer, int[]> rows = new TreeMap<>();
		for (int[] p : ring(rn))
			rows.merge(p[1], new int[] { p[0], p[0] }, (a, b) -> new int[] { Math.min(a[0], b[0]), Math.max(a[1], b[1]) });
		int fill = tint(element.colour(), FILL), rim = tint(element.colour(), RIM);
		rows.forEach((dy, span) -> {
			for (int dx = span[0] + 1; dx < span[1]; dx++)
				paint(cx + dx, cy + dy, fill);
		});
		paintRing(cx, cy, rn, rim);
		nuclei.add(new int[] { cx, cy, rn });
		symbols.add(new int[] { cx - symbolWidth / 2, cy - 3 });
	}

	private void paintRing(int cx, int cy, int r, int colour) {
		if (colour == RING)
			rings.add(new int[] { cx, cy, r });
		for (int[] p : ring(r))
			paint(cx + p[0], cy + p[1], colour);
	}

	private void paint(int x, int y, int colour) {
		canvas.computeIfAbsent(y, row -> new TreeMap<>()).put(x, colour);
	}

	/** Runs of pixels of one colour along each row, drawn as one rectangle each. */
	private void toSpans() {
		canvas.forEach((y, row) -> {
			int[] span = null;
			for (Map.Entry<Integer, Integer> pixel : row.entrySet()) {
				if (span != null && span[0] + span[2] == pixel.getKey() && span[3] == pixel.getValue())
					span[2]++;
				else
					spans.add(span = new int[] { pixel.getKey(), y, 1, pixel.getValue() });
			}
		});
		canvas.clear();
	}

	/** The colour a share of the way from the tooltip's ground to the element's own. */
	public static int tint(int colour, double share) {
		int out = 0xFF000000;
		for (int shift = 0; shift <= 16; shift += 8) {
			int ground = GROUND >> shift & 0xFF, own = colour >> shift & 0xFF;
			out |= (int) Math.round(ground + (own - ground) * share) << shift;
		}
		return out;
	}

	/**
	 * The pixels of a ring of radius r round a pixel, by the midpoint circle: one pixel wide, eight-fold symmetric, an
	 * odd number of pixels across. Where the octants meet a pixel comes twice.
	 */
	public static List<int[]> ring(int r) {
		List<int[]> pixels = new ArrayList<>();
		int x = r, y = 0, d = 1 - r;
		while (y <= x) {
			for (int[] p : new int[][] { { x, y }, { y, x }, { -x, y }, { -y, x }, { x, -y }, { y, -x }, { -x, -y },
				{ -y, -x } })
				pixels.add(p);
			y++;
			if (d < 0)
				d += 2 * y + 1;
			else {
				x--;
				d += 2 * (y - x) + 1;
			}
		}
		return pixels;
	}

	/** The pixels of an electron's dot round x, y, with their alpha: its middle and arms solid, its corners faint. */
	public static int[][] dot(int x, int y) {
		return new int[][] { { x, y, 0xFF }, { x - 1, y, 0xFF }, { x + 1, y, 0xFF }, { x, y - 1, 0xFF },
			{ x, y + 1, 0xFF }, { x - 1, y - 1, CORNER }, { x + 1, y - 1, CORNER }, { x - 1, y + 1, CORNER },
			{ x + 1, y + 1, CORNER } };
	}

	/** A shell's electrons, evenly spaced, going round together. */
	public record Orbit(int cx, int cy, int radius, int count, double offset, double period, int colour) {
		public List<int[]> electrons(double seconds) {
			List<int[]> at = new ArrayList<>(count);
			double turn = offset + seconds / period * 2 * Math.PI;
			for (int i = 0; i < count; i++) {
				double a = turn + 2 * Math.PI * i / count;
				at.add(new int[] { cx + (int) Math.round(radius * Math.cos(a)), cy + (int) Math.round(radius * Math.sin(a)) });
			}
			return at;
		}
	}
}
