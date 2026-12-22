package dev.coreclient.cosmetic;

/**
 * Geometry for each cosmetic, in model pixels. Head pieces are drawn in head space
 * (head box: x -4..4, y -8..0, z -4..4), back pieces in body space (body box: x -4..4,
 * y 0..12, z -2..2, back face at z = 2). Colours come from the skin palette.
 */
final class Pieces {
	private Pieces() {}

	// ---------------- head ----------------

	static void halo() {
		int c = Palette.alpha(Palette.mix(Palette.accent(), 0xFFFFFFFF, 0.25f), 0xF0);
		int seg = 28;
		float rOut = 5.6f, rIn = 4.5f, h = 0.45f;
		for (int i = 0; i < seg; i++) {
			double a0 = i * Math.PI * 2 / seg, a1 = (i + 1) * Math.PI * 2 / seg;
			float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0), c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
			// top, bottom, outer and inner bands of the ring
			Geo.quad2(c0 * rIn, -h, s0 * rIn, c1 * rIn, -h, s1 * rIn, c1 * rOut, -h, s1 * rOut, c0 * rOut, -h, s0 * rOut, c);
			Geo.quad2(c0 * rOut, h, s0 * rOut, c1 * rOut, h, s1 * rOut, c1 * rIn, h, s1 * rIn, c0 * rIn, h, s0 * rIn, c);
			Geo.quad2(c0 * rOut, -h, s0 * rOut, c1 * rOut, -h, s1 * rOut, c1 * rOut, h, s1 * rOut, c0 * rOut, h, s0 * rOut, c);
			Geo.quad2(c0 * rIn, h, s0 * rIn, c1 * rIn, h, s1 * rIn, c1 * rIn, -h, s1 * rIn, c0 * rIn, -h, s0 * rIn, c);
		}
	}

	static void crown() {
		int gold = Palette.primary(), gem = Palette.accent(), band = Palette.shade(gold, 0.85f);
		float o = 4.55f, y0 = -8.05f, y1 = -10.0f, w = 0.5f;
		// four walls of the band
		Geo.box(-o, y1, -o, o, y0, -o + w, band);
		Geo.box(-o, y1, o - w, o, y0, o, band);
		Geo.box(-o, y1, -o + w, -o + w, y0, o - w, band);
		Geo.box(o - w, y1, -o + w, o, y0, o - w, band);
		// spikes along each side
		for (int i = -1; i <= 1; i++) {
			float p = i * 3f;
			float hgt = i == 0 ? 2.6f : 1.8f;
			Geo.spike(p, y1, -o + w / 2, 0.75f, hgt, 0, 0, gold, gold);
			Geo.spike(p, y1, o - w / 2, 0.75f, hgt, 0, 0, gold, gold);
			Geo.spike(-o + w / 2, y1, p, 0.75f, hgt, 0, 0, gold, gold);
			Geo.spike(o - w / 2, y1, p, 0.75f, hgt, 0, 0, gold, gold);
		}
		// gems on the front and sides
		Geo.box(-0.8f, -9.6f, -o - 0.35f, 0.8f, -8.4f, -o + 0.1f, gem);
		Geo.box(-o - 0.35f, -9.4f, -0.6f, -o + 0.1f, -8.6f, 0.6f, gem);
		Geo.box(o - 0.1f, -9.4f, -0.6f, o + 0.35f, -8.6f, 0.6f, gem);
	}

	static void horns() {
		int dark = Palette.dark(), tip = Palette.accent();
		for (int side = -1; side <= 1; side += 2) {
			float x = side * 2.8f, y = -7.6f, z = -0.8f;
			for (int i = 0; i < 7; i++) {
				float f = i / 6f;
				float s = 1.15f - f * 0.75f;
				int col = Palette.mix(dark, tip, f * f);
				Geo.box(x - s, y - s, z - s, x + s, y + s, z + s, col);
				// curve out, up, then back
				x += side * (0.55f - f * 0.15f);
				y -= 1.05f - f * 0.35f;
				z += 0.25f + f * 0.45f;
			}
		}
	}

	static void ears() {
		int outer = Palette.primary(), inner = Palette.accent();
		for (int side = -1; side <= 1; side += 2) {
			float x = side * 2.6f;
			Geo.spike(x, -7.9f, 0.2f, 1.45f, 3.4f, side * 0.35f, 0.1f, outer, outer);
			Geo.spike(x, -7.95f, -0.75f, 0.8f, 2.4f, side * 0.3f, 0.2f, inner, inner);
		}
	}

	static void headband(float t) {
		int band = Palette.accent(), knot = Palette.shade(band, 0.85f);
		float o = 4.3f, y0 = -4.6f, y1 = -6.1f, w = 0.35f;
		Geo.box(-o, y1, -o, o, y0, -o + w, band);
		Geo.box(-o, y1, o - w, o, y0, o, band);
		Geo.box(-o, y1, -o + w, -o + w, y0, o - w, band);
		Geo.box(o - w, y1, -o + w, o, y0, o - w, band);
		Geo.box(-0.9f, -6.3f, o - 0.1f, 0.9f, -4.4f, o + 0.8f, knot);
		// two ribbon tails that wave
		for (int k = -1; k <= 1; k += 2) {
			float wv = (float) Math.sin(t * 4f + k) * 0.8f;
			float x0 = k * 0.3f, x1 = k * 1.4f;
			Geo.quad2(x0, -5.6f, o + 0.8f, x0 + k * 0.9f, -5.6f, o + 0.8f, x1 + k * 0.6f, -2.0f, o + 2.2f + wv, x1, -2.0f, o + 2.2f + wv, knot);
		}
	}

	// ---------------- back ----------------

	/** One wing in its own space: spans outward along +x (mirrored by side), hangs along +y. */
	static void wing(int side) {
		int top = Palette.primary(), bottom = Palette.secondary(), edge = Palette.accent();
		float sx = side;
		// bone along the top edge
		Geo.box(Math.min(0, sx * 12.5f), -1.2f, -0.35f, Math.max(0, sx * 12.5f), 0.2f, 0.35f, Palette.shade(top, 0.9f));
		// feathers: longer towards the middle, layered
		float[] len = {7f, 9.5f, 11f, 10f, 8f};
		for (int j = 0; j < len.length; j++) {
			float x0 = sx * (j * 2.4f + 0.6f), x1 = sx * (j * 2.4f + 3.4f);
			float l = len[j];
			int col = Palette.mix(top, bottom, j / 4f);
			int tipCol = Palette.mix(col, edge, 0.55f);
			float z = 0.05f * j;
			Geo.quad2(x0, 0f, z, x1, 0f, z, x1 + sx * 0.6f, l * 0.75f, z, x0 + sx * 0.4f, l * 0.75f, z, col);
			Geo.quad2(x0 + sx * 0.4f, l * 0.75f, z, x1 + sx * 0.6f, l * 0.75f, z, x1 + sx * 0.2f, l, z, x0 + sx * 0.9f, l, z, tipCol);
		}
	}

	/** Cape hanging from the shoulders (z = 0 is its inner face, +z is the outside). */
	static void cape() {
		int top = Palette.primary(), bottom = Palette.secondary(), logo = Palette.accent(), inside = Palette.dark();
		int rows = 4;
		for (int r = 0; r < rows; r++) {
			float y0 = r * 4f, y1 = y0 + 4f;
			int c0 = Palette.mix(top, bottom, r / (float) rows), c1 = Palette.mix(top, bottom, (r + 1) / (float) rows);
			int c = Palette.mix(c0, c1, 0.5f);
			// outside face (+z), inside face (-z) in a darker colour
			Geo.quad(5f, y0, 0.6f, -5f, y0, 0.6f, -5f, y1, 0.6f, 5f, y1, 0.6f, c);
			Geo.quad(-5f, y0, 0f, 5f, y0, 0f, 5f, y1, 0f, -5f, y1, 0f, inside);
		}
		// edges so it has a little thickness
		Geo.box(-5.2f, 0f, 0f, -5f, 16f, 0.6f, Palette.shade(bottom, 0.8f));
		Geo.box(5f, 0f, 0f, 5.2f, 16f, 0.6f, Palette.shade(bottom, 0.8f));
		Geo.box(-5.2f, 15.8f, 0f, 5.2f, 16f, 0.6f, Palette.shade(bottom, 0.8f));
		// Core triangle emblem on the outside
		float cx = 0f, cy = 7.5f, s = 2.6f, z = 0.68f;
		Geo.quad(cx, cy - s, z, cx, cy - s, z, cx - s * 0.95f, cy + s * 0.6f, z, cx + s * 0.95f, cy + s * 0.6f, z, Palette.shade(top, 0.75f));
		float c2 = 1.05f;
		Geo.quad(cx, cy - c2 + 0.4f, z + 0.02f, cx, cy - c2 + 0.4f, z + 0.02f, cx - c2 * 0.95f, cy + c2 * 0.6f + 0.4f, z + 0.02f, cx + c2 * 0.95f, cy + c2 * 0.6f + 0.4f, z + 0.02f, logo);
	}

	static void backpack() {
		int bag = Palette.secondary(), flap = Palette.primary(), strap = Palette.dark(), buckle = Palette.accent();
		Geo.box(-3.6f, 1.0f, 2.0f, 3.6f, 10.5f, 5.4f, bag);
		Geo.box(-3.8f, 0.6f, 1.9f, 3.8f, 4.2f, 5.7f, flap);             // top flap
		Geo.box(-2.6f, 6.0f, 5.4f, 2.6f, 9.4f, 6.1f, Palette.shade(bag, 0.85f)); // front pocket
		Geo.box(-0.7f, 3.4f, 5.7f, 0.7f, 5.0f, 6.0f, buckle);            // buckle
		for (int side = -1; side <= 1; side += 2) {                      // shoulder straps
			float x = side * 2.4f;
			Geo.box(x - 0.6f, -0.2f, -2.25f, x + 0.6f, 7.5f, -2.0f, strap);
			Geo.box(x - 0.6f, -0.35f, -2.25f, x + 0.6f, 0.0f, 2.1f, strap);
		}
	}

	// ---------------- aura ----------------

	/** A little triangular prism, like a piece of the Core logo. */
	static void shard() {
		int c = Palette.alpha(Palette.accent(), 0xE6), side = Palette.alpha(Palette.shade(Palette.accent(), 0.8f), 0xE6);
		float s = 1.6f, d = 0.45f;
		float ax = 0, ay = -s, bx = -s * 0.87f, by = s * 0.5f, cx = s * 0.87f, cy = s * 0.5f;
		Geo.quad(ax, ay, -d, ax, ay, -d, cx, cy, -d, bx, by, -d, c);
		Geo.quad(ax, ay, d, ax, ay, d, bx, by, d, cx, cy, d, c);
		Geo.quad(ax, ay, -d, bx, by, -d, bx, by, d, ax, ay, d, side);
		Geo.quad(bx, by, -d, cx, cy, -d, cx, cy, d, bx, by, d, side);
		Geo.quad(cx, cy, -d, ax, ay, -d, ax, ay, d, cx, cy, d, side);
	}
}
