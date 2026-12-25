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
	/**
	 * Feathered wing, built in 3D so it reads from every angle (above, behind, the side):
	 * a bent bone (shoulder, elbow, tip) rising above the head, eleven solid flight feathers
	 * that fan out and grow towards the tip, each fading into the accent, and a row of short
	 * covert feathers layered on top. x grows outwards (side = -1 left, 1 right), y down, -z away from the body.
	 */
	static void wing(int side) {
		int top = Palette.primary(), bottom = Palette.secondary(), edge = Palette.accent();
		float s = side;
		float[][] pts = {{0f, 0f, 0f}, {s * 5.5f, -3.4f, -0.6f}, {s * 10.5f, -9.0f, -1.8f}};
		for (int i = 0; i < 2; i++) {
			float[] a = pts[i], b = pts[i + 1];
			obox(a[0], a[1] - 0.7f, a[2] + 0.55f, b[0] - a[0], b[1] - a[1], b[2] - a[2], 0f, 1.4f, 0f, 0f, 0f, -1.1f, Palette.shade(top, 0.85f));
		}
		float[] lens = {8.0f, 8.6f, 9.4f, 10.4f, 11.6f, 12.8f, 13.8f, 14.4f, 14.2f, 13.2f, 11.4f};
		int n = lens.length;
		for (int i = 0; i < n; i++) {
			float u = i / (float) (n - 1);
			int seg = u < 0.48f ? 0 : 1;
			float k = seg == 0 ? u / 0.48f : (u - 0.48f) / 0.52f;
			float[] a = pts[seg], b = pts[seg + 1];
			float px = a[0] + (b[0] - a[0]) * k, py = a[1] + (b[1] - a[1]) * k + 0.5f, pz = a[2] + (b[2] - a[2]) * k;
			// hang straight down near the body, fan outwards towards the tip
			float phi = 0.04f + 0.5f * (float) Math.pow(u, 1.4);
			float[] d = norm(s * (float) Math.sin(phi), (float) Math.cos(phi), -(0.22f + 0.18f * u));
			float[] e = norm(b[0] - a[0], b[1] - a[1], b[2] - a[2]);
			int col = Palette.mix(top, bottom, 0.25f + 0.6f * u);
			int tip = Palette.mix(col, edge, 0.6f);
			feather(px, py, pz - i * 0.06f, d, e, lens[i], 2.35f, 0.55f, col, tip);
			if (i < n - 1) {
				int cc = Palette.shade(top, 1.12f);
				feather(px, py - 0.3f, pz - 0.62f - i * 0.06f, d, e, lens[i] * 0.4f, 2.6f, 0.5f, cc, Palette.mix(cc, col, 0.5f));
			}
		}
	}

	/** One two-tone feather hanging from (x, y, z) along d, as wide as w along e, t thick. */
	private static void feather(float x, float y, float z, float[] d, float[] e, float len, float w, float t, int col, int tip) {
		float[] n = norm(d[1] * e[2] - d[2] * e[1], d[2] * e[0] - d[0] * e[2], d[0] * e[1] - d[1] * e[0]);
		float ox = x - e[0] * w / 2f, oy = y - e[1] * w / 2f, oz = z - e[2] * w / 2f;
		float l1 = len * 0.68f, l2 = len - l1;
		obox(ox, oy, oz, d[0] * l1, d[1] * l1, d[2] * l1, e[0] * w, e[1] * w, e[2] * w, n[0] * t, n[1] * t, n[2] * t, col);
		// the tip narrows a little
		float w2 = w * 0.8f;
		float sx = ox + d[0] * l1 + e[0] * (w - w2) / 2f, sy = oy + d[1] * l1 + e[1] * (w - w2) / 2f, sz = oz + d[2] * l1 + e[2] * (w - w2) / 2f;
		obox(sx, sy, sz, d[0] * l2, d[1] * l2, d[2] * l2, e[0] * w2, e[1] * w2, e[2] * w2, n[0] * t, n[1] * t, n[2] * t, tip);
	}

	private static float[] norm(float x, float y, float z) {
		float l = (float) Math.sqrt(x * x + y * y + z * z);
		if (l < 1e-6f) l = 1f;
		return new float[]{x / l, y / l, z / l};
	}

	/** A box at any angle: corner o, edges a (length), b (width) and c (thickness). Two-sided faces. */
	private static void obox(float ox, float oy, float oz, float ax, float ay, float az, float bx, float by, float bz,
							 float cx, float cy, float cz, int col) {
		int side = Palette.shade(col, 0.82f), end = Palette.shade(col, 0.7f), back = Palette.shade(col, 1.08f);
		float[][] p = new float[8][];
		for (int i = 0; i < 2; i++) for (int j = 0; j < 2; j++) for (int k = 0; k < 2; k++) {
			p[i * 4 + j * 2 + k] = new float[]{ox + ax * i + bx * j + cx * k, oy + ay * i + by * j + cy * k, oz + az * i + bz * j + cz * k};
		}
		face(p[0], p[4], p[6], p[2], col);   // k = 0
		face(p[1], p[5], p[7], p[3], back);  // k = 1
		face(p[0], p[4], p[5], p[1], side);  // j = 0
		face(p[2], p[6], p[7], p[3], side);  // j = 1
		face(p[0], p[2], p[3], p[1], end);   // i = 0
		face(p[4], p[6], p[7], p[5], end);   // i = 1
	}

	private static void face(float[] a, float[] b, float[] c, float[] d, int col) {
		Geo.quad2(a[0], a[1], a[2], b[0], b[1], b[2], c[0], c[1], c[2], d[0], d[1], d[2], col);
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

	// ================================================================ batch 2: head

	static void topHat() {
		int hat = Palette.dark(), band = Palette.accent();
		Geo.box(-5.6f, -8.6f, -5.6f, 5.6f, -8.0f, 5.6f, hat);           // brim
		Geo.box(-3.7f, -15.2f, -3.7f, 3.7f, -8.6f, 3.7f, hat);          // crown
		Geo.box(-3.8f, -10.4f, -3.8f, 3.8f, -9.2f, 3.8f, band);         // band
		Geo.box(-3.75f, -15.3f, -3.75f, 3.75f, -15.0f, 3.75f, Palette.shade(hat, 1.25f));
	}

	static void wizardHat() {
		int hat = Palette.secondary(), star = Palette.accent();
		Geo.box(-6.2f, -8.7f, -6.2f, 6.2f, -8.1f, 6.2f, hat);           // wide brim
		float y = -8.7f, z = 0f;
		for (int i = 0; i < 7; i++) {                                   // cone that bends back
			float h = 4.4f - i * 0.6f;
			Geo.box(-h, y - 1.9f, z - h, h, y, z + h, Palette.mix(hat, Palette.shade(hat, 0.75f), i / 7f));
			y -= 1.9f;
			z += 0.35f + i * 0.12f;
		}
		Geo.box(-0.5f, -10.6f, -4.45f, 0.5f, -9.6f, -4.25f, star);      // little stars
		Geo.box(-2.3f, -13.4f, -3.4f, -1.5f, -12.6f, -3.2f, star);
		Geo.box(1.4f, -15.4f, -2.2f, 2.0f, -14.8f, -2.0f, star);
		Geo.box(-1.0f, -8.9f, -6.3f, 1.0f, -8.0f, -6.0f, star);
	}

	static void beanie() {
		int knit = Palette.accent(), cuff = Palette.shade(Palette.accent(), 0.75f), pom = Palette.primary();
		Geo.box(-4.45f, -8.9f, -4.45f, 4.45f, -5.9f, 4.45f, knit);
		for (int i = -3; i <= 3; i += 2) Geo.box(i - 0.25f, -8.95f, -4.5f, i + 0.25f, -6.0f, -4.4f, Palette.shade(knit, 0.85f)); // ribs
		Geo.box(-4.65f, -6.4f, -4.65f, 4.65f, -5.1f, 4.65f, cuff);
		Geo.box(-1.3f, -11.2f, -1.3f, 1.3f, -8.9f, 1.3f, pom);
	}

	static void antlers() {
		int bone = Palette.mix(Palette.secondary(), 0xFFE8DCC8, 0.6f);
		for (int side = -1; side <= 1; side += 2) {
			float x = side * 2.6f, y = -8f, z = 0.4f;
			for (int i = 0; i < 6; i++) {                               // main beam
				Geo.box(x - 0.5f, y - 1.6f, z - 0.5f, x + 0.5f, y, z + 0.5f, bone);
				x += side * 0.75f; y -= 1.5f; z += 0.25f;
				if (i == 2 || i == 4) {                                   // tines pointing forward/up
					float tx = x, ty = y, tz = z;
					for (int k = 0; k < 3; k++) {
						Geo.box(tx - 0.4f, ty - 1.1f, tz - 0.4f, tx + 0.4f, ty, tz + 0.4f, bone);
						ty -= 1f; tz -= 0.6f; tx -= side * 0.1f;
					}
				}
			}
		}
	}

	static void bunnyEars() {
		int fur = Palette.primary(), inner = Palette.mix(Palette.accent(), 0xFFFFFFFF, 0.35f);
		for (int side = -1; side <= 1; side += 2) {
			float x = side * 2.2f;
			for (int i = 0; i < 5; i++) {                               // ears lean out as they rise
				float y0 = -8f - i * 1.7f, xo = x + side * i * 0.35f;
				Geo.box(xo - 1.2f, y0 - 1.8f, -0.6f, xo + 1.2f, y0, 0.6f, fur);
				if (i < 4) Geo.box(xo - 0.6f, y0 - 1.7f, -0.75f, xo + 0.6f, y0 - 0.1f, -0.6f, inner);
			}
		}
	}

	static void headphones() {
		int band = Palette.dark(), cup = Palette.shade(Palette.dark(), 1.4f), ring = Palette.accent();
		int seg = 12;
		for (int i = 0; i < seg; i++) {                                 // arch over the head
			double a0 = Math.PI * i / seg, a1 = Math.PI * (i + 1) / seg;
			float x0 = (float) -Math.cos(a0) * 4.9f, y0 = -4.2f - (float) Math.sin(a0) * 5.0f;
			float x1 = (float) -Math.cos(a1) * 4.9f, y1 = -4.2f - (float) Math.sin(a1) * 5.0f;
			Geo.box(Math.min(x0, x1) - 0.35f, Math.min(y0, y1) - 0.35f, -0.9f, Math.max(x0, x1) + 0.35f, Math.max(y0, y1) + 0.35f, 0.9f, band);
		}
		for (int side = -1; side <= 1; side += 2) {
			float x = side * 4.9f;
			Geo.box(x - 0.9f, -6.0f, -2.0f, x + 0.9f, -1.8f, 2.0f, cup);
			Geo.box(x + side * 0.85f, -5.2f, -1.3f, x + side * 1.05f, -2.6f, 1.3f, ring);
		}
	}

	static void visorFrame() {
		int frame = Palette.dark();
		Geo.box(-4.6f, -5.7f, -4.7f, 4.6f, -5.3f, -4.0f, frame);
		Geo.box(-4.6f, -3.5f, -4.7f, 4.6f, -3.1f, -4.0f, frame);
		Geo.box(-4.7f, -5.7f, -4.7f, -4.3f, -3.1f, 1.0f, frame);
		Geo.box(4.3f, -5.7f, -4.7f, 4.7f, -3.1f, 1.0f, frame);
	}

	static void visorGlow(float t) {
		int glow = Palette.alpha(Palette.accent(), 0xD8);
		Geo.box(-4.4f, -5.3f, -4.6f, 4.4f, -3.5f, -4.15f, glow);
		float scan = ((t * 0.8f) % 1f) * 8.4f - 4.2f;                    // a bright line sweeping across
		Geo.box(scan - 0.35f, -5.3f, -4.7f, scan + 0.35f, -3.5f, -4.6f, Palette.alpha(0xFFFFFFFF, 0xC0));
	}

	static void propellerCap(float t) {
		int a = Palette.accent(), b = Palette.primary(), stem = Palette.dark();
		Geo.box(-4.35f, -9.0f, -4.35f, 0f, -8.0f, 0f, a);               // four-colour cap
		Geo.box(0f, -9.0f, 0f, 4.35f, -8.0f, 4.35f, a);
		Geo.box(0f, -9.0f, -4.35f, 4.35f, -8.0f, 0f, b);
		Geo.box(-4.35f, -9.0f, 0f, 0f, -8.0f, 4.35f, b);
		Geo.box(-3.6f, -8.5f, -7.2f, 3.6f, -8.1f, -4.3f, a);            // peak
		Geo.box(-0.35f, -10.8f, -0.35f, 0.35f, -9.0f, 0.35f, stem);
		float ang = t * 14f;
		for (int k = 0; k < 2; k++) {                                     // spinning blades
			double r = ang + k * Math.PI;
			float cx = (float) Math.cos(r), sz = (float) Math.sin(r);
			float px = -sz * 0.9f, pz = cx * 0.9f;                         // blade width direction
			Geo.quad2(px, -10.8f, pz, -px, -10.8f, -pz, cx * 5.2f - px, -11.0f, sz * 5.2f - pz, cx * 5.2f + px, -11.0f, sz * 5.2f + pz, k == 0 ? a : b);
		}
	}

	// ================================================================ batch 2: back

	/** Bat-style wing in its own space (spans along +x by side, hangs along +y). */
	static void dragonWing(int side) {
		int bone = Palette.dark(), skin = Palette.alpha(Palette.mix(Palette.secondary(), Palette.accent(), 0.35f), 0xE6);
		int edge = Palette.alpha(Palette.accent(), 0xF0);
		float sx = side;
		float[][] tips = {{16f, -4f}, {17f, 6f}, {12.5f, 13f}, {6f, 15f}};   // finger tips
		float hx = sx * 8f, hy = -5f;                                        // "hand" joint
		Geo.box(Math.min(0, hx), -5.6f, -0.45f, Math.max(0, hx), -4.4f, 0.45f, bone);   // arm
		float px = 0f, py = 2f;                                              // membrane starts at the back
		for (float[] tip : tips) {
			float tx = sx * tip[0], ty = tip[1];
			// finger bone
			Geo.quad2(hx, hy - 0.35f, 0.05f, hx, hy + 0.35f, 0.05f, tx, ty + 0.25f, 0.05f, tx, ty - 0.25f, 0.05f, bone);
			// membrane between previous edge and this finger
			Geo.quad2(hx, hy, 0f, px, py, 0f, (px + tx) * 0.5f, (py + ty) * 0.5f + 1.6f, 0f, tx, ty, 0f, skin);
			px = tx; py = ty;
		}
		Geo.quad2(hx, hy, 0f, px, py, 0f, sx * 1.5f, 11f, 0f, 0f, 3f, 0f, skin);
		Geo.box(hx - 0.7f, hy - 1.6f, -0.3f, hx + 0.7f, hy - 0.4f, 0.3f, edge);    // claw
	}

	/** Butterfly wing: a big upper lobe and a smaller lower one, made of triangle fans. */
	static void butterflyWing(int side) {
		int c1 = Palette.alpha(Palette.accent(), 0xE0), c2 = Palette.alpha(Palette.primary(), 0xE0), dot = Palette.alpha(0xFFFFFFFF, 0xE6);
		float sx = side;
		fan(sx, 0f, 0f, new float[][]{{0, -1}, {5, -8}, {11, -10}, {14, -6}, {12, 0}, {4, 1}}, c1, c2);
		fan(sx, 0f, 1f, new float[][]{{0, 1}, {4, 2}, {9, 5}, {8, 10}, {3, 9}, {0, 4}}, c2, c1);
		Geo.box(sx * 9f - 0.9f, -6.5f, 0.06f, sx * 9f + 0.9f, -4.7f, 0.12f, dot);
		Geo.box(sx * 5f - 0.6f, 5.2f, 0.06f, sx * 5f + 0.6f, 6.4f, 0.12f, dot);
	}

	private static void fan(float sx, float cx, float cy, float[][] pts, int inner, int outer) {
		for (int i = 0; i + 1 < pts.length; i++) {
			float ax = sx * pts[i][0], ay = cy + pts[i][1], bx = sx * pts[i + 1][0], by = cy + pts[i + 1][1];
			Geo.quad2(cx, cy, 0f, cx, cy, 0f, ax, ay, 0f, bx, by, 0f, Palette.mix(inner, outer, i / (float) pts.length));
		}
	}

	/** Sword in its own space: blade points up (-y), handle down. */
	static void sword() {
		int blade = Palette.mix(Palette.primary(), 0xFFE8EEF7, 0.65f), edge = Palette.accent(), grip = Palette.dark(), guard = Palette.secondary();
		Geo.box(-0.8f, -12f, -0.25f, 0.8f, 3f, 0.25f, blade);
		Geo.box(-0.25f, -12f, -0.32f, 0.25f, 3f, 0.32f, Palette.shade(blade, 0.8f));   // fuller
		Geo.spike(0f, -12f, 0f, 0.8f, 2.2f, 0f, 0f, blade, blade);                     // tip
		Geo.box(-0.95f, -12f, -0.3f, -0.8f, 3f, 0.3f, edge);
		Geo.box(0.8f, -12f, -0.3f, 0.95f, 3f, 0.3f, edge);
		Geo.box(-3.2f, 3f, -0.7f, 3.2f, 4.2f, 0.7f, guard);
		Geo.box(-0.55f, 4.2f, -0.55f, 0.55f, 8.6f, 0.55f, grip);
		Geo.box(-0.9f, 8.6f, -0.9f, 0.9f, 10.2f, 0.9f, edge);                         // pommel
	}

	static void jetpack() {
		int tank = Palette.secondary(), body = Palette.dark(), trim = Palette.accent();
		Geo.box(-2.0f, 1.0f, 2.0f, 2.0f, 9.0f, 4.2f, body);
		for (int side = -1; side <= 1; side += 2) {
			float x = side * 2.6f;
			Geo.box(x - 1.6f, 0.4f, 2.2f, x + 1.6f, 10.0f, 5.4f, tank);
			Geo.box(x - 1.7f, 0.0f, 2.1f, x + 1.7f, 1.0f, 5.5f, trim);
			Geo.box(x - 1.1f, 10.0f, 2.7f, x + 1.1f, 11.4f, 4.9f, Palette.shade(body, 1.3f));   // nozzle
		}
		Geo.box(-0.8f, 3.0f, 4.15f, 0.8f, 4.4f, 4.5f, trim);
	}

	static void jetFlames(float t) {
		for (int side = -1; side <= 1; side += 2) {
			float x = side * 2.6f;
			float len = 3.2f + 1.3f * (float) Math.sin(t * 31f + side) + 0.6f * (float) Math.sin(t * 53f);
			int outer = Palette.alpha(Palette.accent(), 0xB0), core = Palette.alpha(0xFFFFF2D0, 0xE6);
			Geo.spike(x, 11.4f, 3.8f, 1.0f, -len, 0f, 0f, outer, outer);
			Geo.spike(x, 11.4f, 3.8f, 0.5f, -len * 0.6f, 0f, 0f, core, core);
		}
	}

	/** Tail growing from the lower back, swaying. fluffy = fox, otherwise devil with a spade tip. */
	static void tail(float t, boolean fluffy) {
		int base = fluffy ? Palette.primary() : Palette.dark(), tip = fluffy ? 0xFFF4F1EA : Palette.accent();
		float x = 0f, y = 10.5f, z = 2.2f;
		int n = fluffy ? 7 : 9;
		for (int i = 0; i < n; i++) {
			float f = i / (float) (n - 1);
			float s = fluffy ? 1.1f + (float) Math.sin(f * Math.PI) * 1.4f : 0.6f - f * 0.25f;
			int col = fluffy && f > 0.75f ? tip : Palette.mix(base, fluffy ? base : tip, fluffy ? 0f : f * 0.5f);
			Geo.box(x - s, y - s, z - s, x + s, y + s, z + s, col);
			float sway = (float) Math.sin(t * 2.4f - f * 2.2f) * (0.25f + f * 0.9f);
			x += sway;
			y += fluffy ? 0.6f - f * 1.9f : 0.9f - f * 2.6f;
			z += fluffy ? 1.2f : 1.0f;
		}
		if (!fluffy) Geo.spike(x, y, z, 1.3f, -2.4f, 0f, 0.4f, tip, tip);  // spade pointing down
	}

	// ================================================================ batch 2: aura (pixels, centred on the item)

	static void crystal() {
		int c = Palette.alpha(Palette.mix(Palette.accent(), 0xFFFFFFFF, 0.15f), 0xDA), d = Palette.alpha(Palette.shade(Palette.accent(), 0.7f), 0xDA);
		float w = 1.1f, h = 2.6f;
		float[][] ring = {{w, 0}, {0, w}, {-w, 0}, {0, -w}};
		for (int i = 0; i < 4; i++) {
			float[] a = ring[i], b = ring[(i + 1) % 4];
			Geo.quad(0, -h, 0, 0, -h, 0, b[0], 0, b[1], a[0], 0, a[1], i % 2 == 0 ? c : d);
			Geo.quad(0, h, 0, 0, h, 0, a[0], 0, a[1], b[0], 0, b[1], i % 2 == 0 ? d : c);
		}
	}

	static void gyroRing() {
		int c = Palette.alpha(Palette.accent(), 0xD0);
		int seg = 36;
		float r = 13f, w = 0.45f;
		for (int i = 0; i < seg; i++) {
			double a0 = i * Math.PI * 2 / seg, a1 = (i + 1) * Math.PI * 2 / seg;
			float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0), c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
			Geo.quad2(c0 * r, -w, s0 * r, c1 * r, -w, s1 * r, c1 * r, w, s1 * r, c0 * r, w, s0 * r, c);
		}
	}

	static void orb() {
		int core = Palette.alpha(0xFFFFFFFF, 0xF0), glow = Palette.alpha(Palette.accent(), 0x70);
		Geo.box(-0.7f, -0.7f, -0.7f, 0.7f, 0.7f, 0.7f, core);
		Geo.box(-1.4f, -1.4f, -1.4f, 1.4f, 1.4f, 1.4f, glow);
	}

	/** A small floating cube buddy with eyes. */
	static void petCube(float t) {
		int body = Palette.accent(), eye = Palette.dark(), shine = Palette.alpha(0xFFFFFFFF, 0xB0);
		Geo.box(-2.6f, -2.6f, -2.6f, 2.6f, 2.6f, 2.6f, body);
		boolean blink = (t % 4f) < 0.12f;
		float eh = blink ? 0.2f : 1.2f;
		Geo.box(-1.6f, -0.9f - eh / 2, -2.75f, -0.6f, -0.9f + eh / 2, -2.6f, eye);
		Geo.box(0.6f, -0.9f - eh / 2, -2.75f, 1.6f, -0.9f + eh / 2, -2.6f, eye);
		Geo.box(-2.2f, -2.75f, -2.2f, -1.2f, -2.6f, -1.2f, shine);
	}
}
