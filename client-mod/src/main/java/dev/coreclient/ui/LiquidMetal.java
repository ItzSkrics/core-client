package dev.coreclient.ui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.resource.Resource;
import net.minecraft.util.Identifier;

import java.io.InputStream;
import java.util.Optional;

/**
 * Liquid metal for the main menu, in the theme colour: mercury-like blobs that flow, merge and
 * split behind the menu, and a chrome logo and wordmark with reflections rolling across them.
 *
 * Everything is shaded on the CPU into small textures (30 times a second): each surface gets a
 * height, the height gives a normal, and the normal reflects a "liquid chrome" studio
 * (bright sky, wavy horizon, dark ground, one hot highlight), tinted with the accent.
 * The logo shapes come from signed-distance masks baked by brand/liquid_masks.py.
 */
public final class LiquidMetal {
	private LiquidMetal() {}

	private static final Identifier BG_ID = Identifier.of("core-client", "liquid/background");
	private static final Identifier MARK_ID = Identifier.of("core-client", "liquid/mark");
	private static final Identifier WORD_ID = Identifier.of("core-client", "liquid/word");
	private static final Identifier MARK_MASK = Identifier.of("core-client", "textures/gui/liquid_mark.png");
	private static final Identifier WORD_MASK = Identifier.of("core-client", "textures/gui/liquid_word.png");

	private static final int BW = 320;          // background width; height follows the window shape
	private static final int MARK = 256, WORD_W = 392, WORD_H = 96;
	private static final long FRAME_NS = 33_000_000L; // ~30 updates a second

	/** radius, x speed, y speed, x phase, y phase */
	private static final float[][] BLOBS = {
			{0.17f, 0.21f, 0.13f, 0.0f, 1.3f}, {0.13f, 0.17f, 0.27f, 2.1f, 0.4f}, {0.21f, 0.11f, 0.19f, 4.0f, 2.2f},
			{0.12f, 0.23f, 0.15f, 1.0f, 3.1f}, {0.16f, 0.14f, 0.23f, 5.2f, 0.9f}, {0.10f, 0.29f, 0.11f, 3.3f, 4.4f},
			{0.14f, 0.09f, 0.31f, 0.7f, 5.6f}};

	private static Tex bg, mark, word;
	private static int bh;
	private static float[] field, height;
	private static float[] shellSd, coreSd, wordSd, hShell, hCore, hWord;
	private static boolean failed;
	private static long lastBg, lastLogo;
	private static final long START = System.nanoTime();

	/** A dynamic texture that's smoothed when scaled up. */
	private static final class Tex extends NativeImageBackedTexture {
		Tex(String name, NativeImage img) {
			super(() -> name, img);
			this.sampler = RenderSystem.getSamplerCache().get(FilterMode.LINEAR);
		}
	}

	private static float time() {
		return (System.nanoTime() - START) / 1e9f;
	}

	// ------------------------------------------------------------------ shading

	private static float ss(float e0, float e1, float x) {
		float t = Math.max(0f, Math.min(1f, (x - e0) / (e1 - e0)));
		return t * t * (3f - 2f * t);
	}

	/** The liquid chrome studio, seen along reflection (rx, ry, rz). */
	private static float env(float rx, float ry, float rz, float t) {
		float hz = 0.08f + 0.10f * (float) Math.sin(rx * 2.6f + t * 0.45f) + 0.04f * (float) Math.sin(rx * 6.1f - t * 0.7f);
		float sky = 0.32f + 0.68f * (float) Math.exp(-Math.max(0f, hz - ry) * 2.4f);
		float ground = 0.03f + 0.20f * (float) Math.exp(-Math.max(0f, ry - hz) * 5.0f);
		float k = ss(-0.04f, 0.04f, ry - hz);
		float e = sky * (1f - k) + ground * k;
		float sx = rx - 0.35f - 0.2f * (float) Math.sin(t * 0.3f), sy = ry + 0.5f;
		e += 1.1f * (float) Math.exp(-(sx * sx + sy * sy) / 0.015f);
		return e + 0.12f * Math.max(0f, rz);
	}

	/** Chrome ramp: near-black, then the tint, then white highlights. Writes into out[0..2]. */
	private static void shade(float e, float tr, float tg, float tb, float[] out) {
		if (e < 0.55f) {
			float k = Math.max(0f, e / 0.55f);
			out[0] = tr * 0.08f + (tr * 0.85f - tr * 0.08f) * k;
			out[1] = tg * 0.08f + (tg * 0.85f - tg * 0.08f) * k;
			out[2] = tb * 0.08f + (tb * 0.85f - tb * 0.08f) * k;
		} else {
			float k = Math.min(1f, (e - 0.55f) / 0.45f);
			out[0] = tr * 0.85f + (1f - tr * 0.85f) * k;
			out[1] = tg * 0.85f + (1f - tg * 0.85f) * k;
			out[2] = tb * 0.85f + (1f - tb * 0.85f) * k;
		}
	}

	private static int pack(float r, float g, float b, float a) {
		int ri = Math.round(Math.max(0f, Math.min(1f, r)) * 255f);
		int gi = Math.round(Math.max(0f, Math.min(1f, g)) * 255f);
		int bi = Math.round(Math.max(0f, Math.min(1f, b)) * 255f);
		int ai = Math.round(Math.max(0f, Math.min(1f, a)) * 255f);
		return (ai << 24) | (ri << 16) | (gi << 8) | bi;
	}

	private static final float[] RGB = new float[3];

	// ------------------------------------------------------------------ background

	private static void updateBackground(int screenW, int screenH, float t) {
		int h = Math.max(90, Math.min(320, Math.round(BW * screenH / (float) Math.max(1, screenW))));
		if (bg == null || h != bh) {
			if (bg != null) bg.close();
			bh = h;
			bg = new Tex("core-client liquid background", new NativeImage(BW, bh, false));
			MinecraftClient.getInstance().getTextureManager().registerTexture(BG_ID, bg);
			field = new float[BW * bh];
			height = new float[BW * bh];
		}
		int W = BW, H = bh;
		float aspect = W / (float) H;
		int acc = Theme.accent();
		float ar = ((acc >> 16) & 255) / 255f, ag = ((acc >> 8) & 255) / 255f, ab = (acc & 255) / 255f;
		// a little silver mixed in keeps the highlights metallic
		float tr = ar * 0.75f + 0.80f * 0.25f, tg = ag * 0.75f + 0.83f * 0.25f, tb = ab * 0.75f + 0.88f * 0.25f;

		int n = BLOBS.length;
		float[] bx = new float[n], by = new float[n], br = new float[n];
		for (int i = 0; i < n; i++) {
			float[] b = BLOBS[i];
			bx[i] = 0.5f * aspect + 0.46f * aspect * (float) Math.sin(t * b[1] + b[3]);
			by[i] = 0.5f + 0.42f * (float) Math.sin(t * b[2] + b[4]);
			br[i] = b[0] * b[0];
		}
		// metaball field, and a droplet-shaped height on top of it
		for (int v = 0; v < H; v++) {
			float y = (v + 0.5f) / H;
			for (int u = 0; u < W; u++) {
				float x = (u + 0.5f) / H, f = 0f;
				for (int i = 0; i < n; i++) {
					float dx = x - bx[i], dy = y - by[i];
					f += br[i] / (dx * dx + dy * dy + 1e-4f);
				}
				field[v * W + u] = f;
				height[v * W + u] = (float) Math.sqrt(Math.max(0f, 1f - 1f / Math.max(f, 1e-3f)));
			}
		}
		NativeImage img = bg.getImage();
		float K = W * 0.06f;
		for (int v = 0; v < H; v++) {
			float y = (v + 0.5f) / H;
			for (int u = 0; u < W; u++) {
				int i = v * W + u;
				float f = field[i];
				float gx = (height[v * W + Math.min(W - 1, u + 1)] - height[v * W + Math.max(0, u - 1)]) * 0.5f;
				float gy = (height[Math.min(H - 1, v + 1) * W + u] - height[Math.max(0, v - 1) * W + u]) * 0.5f;
				float nx = -gx * K, ny = -gy * K, len = (float) Math.sqrt(nx * nx + ny * ny + 1f);
				nx /= len; ny /= len;
				float nz = 1f / len;
				float m = ss(0.97f, 1.2f, f);
				float r, g, b;
				float glow = 0.10f * ss(0.25f, 0.9f, f);
				float bgr = ar * 0.035f + 0.01f + ar * glow, bgg = ag * 0.035f + 0.01f + ag * glow, bgb = ab * 0.035f + 0.01f + ab * glow;
				if (m > 0f) {
					shade(env(2 * nz * nx, 2 * nz * ny, 2 * nz * nz - 1f, t), tr, tg, tb, RGB);
					float rim = 0.22f * (1f - nz) * (1f - nz);
					r = bgr + (RGB[0] + ar * rim - bgr) * m;
					g = bgg + (RGB[1] + ag * rim - bgg) * m;
					b = bgb + (RGB[2] + ab * rim - bgb) * m;
				} else {
					r = bgr; g = bgg; b = bgb;
				}
				// darker behind the logo and buttons so they stay readable, plus a vignette
				float x = (u + 0.5f) / H;
				float cx = (x - 0.5f * aspect) / 0.42f, cy = (y - 0.55f) / 0.48f;
				float dark = 1f - 0.62f * (float) Math.exp(-(cx * cx + cy * cy));
				float vx = (x - 0.5f * aspect) / aspect * 2f, vy = (y - 0.5f) * 2f;
				float vig = 1f - 0.35f * ss(0.5f, 1.2f, (float) Math.sqrt(vx * vx + vy * vy));
				float k = dark * vig;
				img.setColorArgb(u, v, pack(r * k, g * k, b * k, 1f));
			}
		}
		bg.upload();
	}

	/** Full-screen liquid metal. brightness 0..1 fades it up from black (for the intro). */
	public static boolean background(DrawContext ctx, int w, int h, float brightness) {
		if (failed) return false;
		try {
			long now = System.nanoTime();
			if (bg == null || now - lastBg > FRAME_NS) {
				lastBg = now;
				updateBackground(w, h, time() * 0.6f);
			}
			ctx.getMatrices().pushMatrix();
			ctx.getMatrices().scale(w / (float) BW, h / (float) bh);
			ctx.drawTexture(RenderPipelines.GUI_TEXTURED, BG_ID, 0, 0, 0, 0, BW, bh, BW, bh);
			ctx.getMatrices().popMatrix();
			if (brightness < 1f) ctx.fill(0, 0, w, h, Theme.withAlpha(0x000000, Math.round((1f - brightness) * 255)));
			return true;
		} catch (Throwable t) {
			failed = true;
			System.err.println("[Core Client] Liquid metal turned off: " + t);
			return false;
		}
	}

	// ------------------------------------------------------------------ logo and wordmark

	private static float[] loadSdf(Identifier id, int w, int h, int channel) throws Exception {
		Optional<Resource> res = MinecraftClient.getInstance().getResourceManager().getResource(id);
		if (res.isEmpty()) throw new IllegalStateException("missing " + id);
		float[] out = new float[w * h];
		try (InputStream in = res.get().getInputStream(); NativeImage img = NativeImage.read(in)) {
			for (int y = 0; y < h; y++) {
				for (int x = 0; x < w; x++) {
					int c = img.getColorArgb(x, y);
					int b = channel == 0 ? (c >> 16) & 255 : (c >> 8) & 255;
					out[y * w + x] = (b - 128) / 8f; // pixels from the edge, + inside
				}
			}
		}
		return out;
	}

	private static void ensureLogo() throws Exception {
		if (mark != null) return;
		shellSd = loadSdf(MARK_MASK, MARK, MARK, 0);
		coreSd = loadSdf(MARK_MASK, MARK, MARK, 1);
		wordSd = loadSdf(WORD_MASK, WORD_W, WORD_H, 0);
		hShell = new float[MARK * MARK];
		hCore = new float[MARK * MARK];
		hWord = new float[WORD_W * WORD_H];
		mark = new Tex("core-client liquid logo", new NativeImage(MARK, MARK, false));
		word = new Tex("core-client liquid wordmark", new NativeImage(WORD_W, WORD_H, false));
		var tm = MinecraftClient.getInstance().getTextureManager();
		tm.registerTexture(MARK_ID, mark);
		tm.registerTexture(WORD_ID, word);
	}

	/** Bevel plus a slow ripple, so reflections roll across the letters. */
	private static void heights(float[] sd, float[] out, int w, int h, float bevel, float ripple, float t) {
		for (int y = 0; y < h; y++) {
			for (int x = 0; x < w; x++) {
				int i = y * w + x;
				float s = sd[i];
				if (s < -1.5f) { out[i] = 0f; continue; }
				float q = 1f - Math.max(0f, Math.min(1f, s / bevel));
				float rp = 0.07f * (float) (Math.sin(x * 0.085f + t * 1.6f) * Math.sin(y * 0.07f - t * 1.2f))
						+ 0.05f * (float) Math.sin((x + y) * 0.045f + t * 2.0f);
				out[i] = (1f - q * q) + rp * ripple * Math.max(0f, Math.min(1f, s / 4f));
			}
		}
	}

	/** Shade pixel i of a chrome layer into RGB; returns its coverage. */
	private static float chromePixel(float[] sd, float[] hh, int w, int h, int x, int y, float K, float t,
									 float tr, float tg, float tb, float lift) {
		int i = y * w + x;
		float cov = Math.max(0f, Math.min(1f, sd[i] + 0.5f));
		if (cov <= 0f) return 0f;
		float gx = (hh[y * w + Math.min(w - 1, x + 1)] - hh[y * w + Math.max(0, x - 1)]) * 0.5f;
		float gy = (hh[Math.min(h - 1, y + 1) * w + x] - hh[Math.max(0, y - 1) * w + x]) * 0.5f;
		float nx = -gx * K, ny = -gy * K, len = (float) Math.sqrt(nx * nx + ny * ny + 1f);
		nx /= len; ny /= len;
		float nz = 1f / len;
		shade(env(2 * nz * nx, 2 * nz * ny, 2 * nz * nz - 1f, t) + lift, tr, tg, tb, RGB);
		return cov;
	}

	private static void updateLogo(float t) {
		int acc = Theme.accent();
		float ar = ((acc >> 16) & 255) / 255f, ag = ((acc >> 8) & 255) / 255f, ab = (acc & 255) / 255f;
		// shell: mostly silver with a hint of the theme; core: the theme colour as liquid metal
		float sr = ar * 0.2f + 0.80f * 0.8f, sg = ag * 0.2f + 0.83f * 0.8f, sb = ab * 0.2f + 0.88f * 0.8f;
		heights(shellSd, hShell, MARK, MARK, 8f, 1f, t);
		heights(coreSd, hCore, MARK, MARK, 12f, 1f, t);
		NativeImage img = mark.getImage();
		for (int y = 0; y < MARK; y++) {
			for (int x = 0; x < MARK; x++) {
				float a2 = chromePixel(coreSd, hCore, MARK, MARK, x, y, 10f, t, ar, ag, ab, 0.15f);
				float c2r = RGB[0], c2g = RGB[1], c2b = RGB[2];
				float a1 = chromePixel(shellSd, hShell, MARK, MARK, x, y, 14f, t, sr, sg, sb, 0.15f);
				float a = Math.max(a1, a2);
				if (a <= 0f) { img.setColorArgb(x, y, 0); continue; }
				float w1 = a1 * (1f - a2);
				float r = (RGB[0] * w1 + c2r * a2) / a, g = (RGB[1] * w1 + c2g * a2) / a, b = (RGB[2] * w1 + c2b * a2) / a;
				img.setColorArgb(x, y, pack(r, g, b, a));
			}
		}
		mark.upload();

		float wr = ar * 0.15f + 0.80f * 0.85f, wg = ag * 0.15f + 0.83f * 0.85f, wb = ab * 0.15f + 0.88f * 0.85f;
		heights(wordSd, hWord, WORD_W, WORD_H, 5f, 0.6f, t);
		NativeImage wi = word.getImage();
		for (int y = 0; y < WORD_H; y++) {
			for (int x = 0; x < WORD_W; x++) {
				float a = chromePixel(wordSd, hWord, WORD_W, WORD_H, x, y, 12f, t, wr, wg, wb, 0.4f);
				wi.setColorArgb(x, y, a <= 0f ? 0 : pack(RGB[0], RGB[1], RGB[2], a));
			}
		}
		word.upload();
	}

	private static boolean refreshLogo() {
		if (failed) return false;
		try {
			ensureLogo();
			long now = System.nanoTime();
			if (now - lastLogo > FRAME_NS) {
				lastLogo = now;
				updateLogo(time() + 3f);
			}
			return true;
		} catch (Throwable t) {
			failed = true;
			System.err.println("[Core Client] Liquid metal turned off: " + t);
			return false;
		}
	}

	/** Chrome logo in the same spot and size Logo.mark() uses. Returns false if it couldn't draw. */
	public static boolean mark(DrawContext ctx, float cx, float cy, float size, float alpha) {
		if (alpha <= 0.01f) return true;
		if (!refreshLogo()) return false;
		cy += size * 0.115f; // same optical centring as Logo
		float s = size / MARK;
		ctx.getMatrices().pushMatrix();
		ctx.getMatrices().translate(cx, cy);
		ctx.getMatrices().scale(s, s);
		ctx.getMatrices().translate(-MARK / 2f, -MARK / 2f);
		ctx.drawTexture(RenderPipelines.GUI_TEXTURED, MARK_ID, 0, 0, 0, 0, MARK, MARK, MARK, MARK, Theme.fade(0xFFFFFFFF, alpha));
		ctx.getMatrices().popMatrix();
		return true;
	}

	/** Chrome CORE wordmark, same placement as Logo.wordmark(). */
	public static boolean wordmark(DrawContext ctx, float x, float y, float height, float alpha) {
		if (alpha <= 0.01f) return true;
		if (!refreshLogo()) return false;
		float s = height / WORD_H;
		ctx.getMatrices().pushMatrix();
		ctx.getMatrices().translate(x, y);
		ctx.getMatrices().scale(s, s);
		ctx.drawTexture(RenderPipelines.GUI_TEXTURED, WORD_ID, 0, 0, 0, 0, WORD_W, WORD_H, WORD_W, WORD_H, Theme.fade(0xFFFFFFFF, alpha));
		ctx.getMatrices().popMatrix();
		return true;
	}
}
