package dev.coreclient.ui;

import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

/**
 * Draws the Core logo: four light shards around a star whose color is the current
 * theme accent. One shard texture is drawn four times, rotated 90 degrees each time,
 * so every piece can animate on its own. Textures are white and tinted at draw time.
 */
public final class Logo {
	private Logo() {}

	private static final Identifier SHARD = Identifier.of("core-client", "textures/gui/shard.png");
	private static final Identifier CORE = Identifier.of("core-client", "textures/gui/core.png");
	private static final Identifier GLOW = Identifier.of("core-client", "textures/gui/glow.png");
	private static final Identifier WORD = Identifier.of("core-client", "textures/gui/wordmark.png");

	private static final int TEX = 256;
	private static final int WORD_W = 392, WORD_H = 96;
	public static final float WORD_ASPECT = WORD_W / (float) WORD_H;

	private static final float[] ALL_DONE = {1f, 1f, 1f, 1f};

	/** Fully assembled logo, for headers and small places. */
	public static void mark(DrawContext ctx, float cx, float cy, float size, float alpha) {
		mark(ctx, cx, cy, size, ALL_DONE, 1f, 0.3f, alpha);
	}

	/**
	 * @param cx, cy  center of the logo
	 * @param size    logo width/height in GUI px
	 * @param shards  per-shard progress 0..1 (top-right, bottom-right, bottom-left, top-left)
	 * @param core    star progress 0..1 (pops in with a little overshoot)
	 * @param glow    0..1 strength of the accent glow behind the star
	 * @param alpha   overall opacity 0..1
	 */
	public static void mark(DrawContext ctx, float cx, float cy, float size, float[] shards, float core, float glow, float alpha) {
		if (alpha <= 0.01f) return;
		int accent = Theme.accent();
		float s = size / TEX;

		// accent glow behind everything
		if (glow > 0.01f) {
			float gs = size * 1.7f;
			ctx.getMatrices().pushMatrix();
			ctx.getMatrices().translate(cx - gs / 2f, cy - gs / 2f);
			ctx.getMatrices().scale(gs / 128f, gs / 128f);
			ctx.drawTexture(RenderPipelines.GUI_TEXTURED, GLOW, 0, 0, 0, 0, 128, 128, 128, 128,
					Theme.fade(accent, Math.min(1f, glow) * 0.45f * alpha));
			ctx.getMatrices().popMatrix();
		}

		// four shards fly in from outside, turning into place
		for (int i = 0; i < 4; i++) {
			float p = Anim.cubicOut(shards[i]);
			if (p <= 0.01f) continue;
			float out = (1f - p) * size * 0.28f;   // distance from final spot
			float spin = (1f - p) * -0.5f;         // radians
			ctx.getMatrices().pushMatrix();
			ctx.getMatrices().translate(cx, cy);
			ctx.getMatrices().rotate((float) (i * Math.PI / 2.0) + spin);
			ctx.getMatrices().translate(out * 0.7071f, -out * 0.7071f); // along the top-right diagonal
			ctx.getMatrices().scale(s, s);
			ctx.getMatrices().translate(-TEX / 2f, -TEX / 2f);
			ctx.drawTexture(RenderPipelines.GUI_TEXTURED, SHARD, 0, 0, 0, 0, TEX, TEX, TEX, TEX,
					Theme.fade(0xFFFFFFFF, p * alpha));
			ctx.getMatrices().popMatrix();
		}

		// the star in the middle, in the theme color
		if (core > 0.01f) {
			float pop = Anim.backOut(core);
			ctx.getMatrices().pushMatrix();
			ctx.getMatrices().translate(cx, cy);
			ctx.getMatrices().scale(s * pop, s * pop);
			ctx.getMatrices().translate(-TEX / 2f, -TEX / 2f);
			ctx.drawTexture(RenderPipelines.GUI_TEXTURED, CORE, 0, 0, 0, 0, TEX, TEX, TEX, TEX,
					Theme.fade(accent, Math.min(1f, core * 2f) * alpha));
			ctx.getMatrices().popMatrix();
		}
	}

	/** The CORE wordmark. Width = height * WORD_ASPECT. */
	public static void wordmark(DrawContext ctx, float x, float y, float height, float alpha) {
		if (alpha <= 0.01f) return;
		float s = height / WORD_H;
		ctx.getMatrices().pushMatrix();
		ctx.getMatrices().translate(x, y);
		ctx.getMatrices().scale(s, s);
		ctx.drawTexture(RenderPipelines.GUI_TEXTURED, WORD, 0, 0, 0, 0, WORD_W, WORD_H, WORD_W, WORD_H,
				Theme.fade(Theme.TEXT, alpha));
		ctx.getMatrices().popMatrix();
	}
}
