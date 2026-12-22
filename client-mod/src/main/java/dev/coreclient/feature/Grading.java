package dev.coreclient.feature;

import dev.coreclient.CoreClient;
import dev.coreclient.config.CoreConfig;
import dev.coreclient.mixin.GameRendererInvoker;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

/**
 * In-game colour grading. One post-processing shader (assets/core-client/shaders/post/grade.fsh)
 * runs on the world after it's drawn, before the HUD. Its settings live in a tiny 5x1 texture that
 * we rewrite whenever a slider moves, so changes show instantly.
 */
public final class Grading {
	private Grading() {}

	public static final Identifier EFFECT = Identifier.of("core-client", "grade");
	private static final Identifier PARAMS = Identifier.of("core-client", "textures/effect/grade_params.png");

	/** Ready-made looks. The sliders start from these; the split toning, fade and grain come from the look. */
	public enum Look {
		//          exposure contrast saturation vibrance temp  tint  vignette sharpen  shadows rgb            fade  highlights rgb      grain
		NATURAL("Natural", 0f, 1.04f, 1.05f, 0.15f, 0f, 0f, 0.10f, 0.15f, 0f, 0f, 0f, 0f, 1f, 1f, 1f, 0f),
		VIVID("Vivid", 0.05f, 1.12f, 1.25f, 0.35f, 0.05f, 0f, 0.15f, 0.25f, 0f, 0f, 0f, 0f, 1f, 1f, 1f, 0f),
		PVP("PvP clarity", 0.08f, 1.10f, 1.15f, 0.30f, 0f, 0f, 0f, 0.45f, 0f, 0f, 0f, 0f, 1f, 1f, 1f, 0f),
		CINEMATIC("Cinematic", 0f, 1.15f, 1.05f, 0.1f, 0.05f, 0f, 0.30f, 0.15f, -0.03f, 0.01f, 0.04f, 0f, 1.07f, 1.0f, 0.92f, 0.15f),
		WARM("Golden hour", 0.04f, 1.07f, 1.15f, 0.2f, 0.78f, 0.06f, 0.18f, 0.1f, 0.02f, 0.005f, -0.02f, 0f, 1.05f, 1.01f, 0.95f, 0f),
		COOL("Frost", 0f, 1.08f, 1.0f, 0.1f, -0.6f, 0f, 0.15f, 0.2f, -0.01f, 0f, 0.03f, 0f, 0.97f, 1.0f, 1.05f, 0f),
		SUNSET("Sunset", 0.02f, 1.08f, 1.2f, 0.25f, 0.8f, 0.18f, 0.22f, 0.1f, 0.03f, -0.01f, 0.02f, 0f, 1.08f, 0.98f, 0.95f, 0f),
		NEON("Neon", 0.02f, 1.18f, 1.4f, 0.4f, -0.35f, 0.5f, 0.28f, 0.2f, 0.04f, -0.03f, 0.09f, 0f, 1.04f, 0.97f, 1.06f, 0f),
		VINTAGE("Vintage", 0f, 0.88f, 0.8f, 0f, 0.35f, 0.05f, 0.25f, 0f, 0.02f, 0.01f, -0.01f, 0.06f, 1.03f, 1.0f, 0.94f, 0.35f),
		NOIR("Noir", 0f, 1.3f, 0f, 0f, 0f, 0f, 0.35f, 0.2f, 0f, 0f, 0f, 0f, 1f, 1f, 1f, 0.25f);

		public final String title;
		final float exposure, contrast, saturation, vibrance, temperature, tint, vignette, sharpen;
		final float sr, sg, sb, fade, hr, hg, hb, grain;

		Look(String title, float exposure, float contrast, float saturation, float vibrance, float temperature, float tint,
			 float vignette, float sharpen, float sr, float sg, float sb, float fade, float hr, float hg, float hb, float grain) {
			this.title = title;
			this.exposure = exposure; this.contrast = contrast; this.saturation = saturation; this.vibrance = vibrance;
			this.temperature = temperature; this.tint = tint; this.vignette = vignette; this.sharpen = sharpen;
			this.sr = sr; this.sg = sg; this.sb = sb; this.fade = fade; this.hr = hr; this.hg = hg; this.hb = hb; this.grain = grain;
		}

		public static Look of(String name) {
			for (Look l : values()) if (l.name().equals(name)) return l;
			return VIVID;
		}
	}

	private static NativeImageBackedTexture texture;
	private static boolean dirty = true;
	private static boolean failed;
	private static int attempts;

	/** Load a look's values into the sliders. */
	public static void applyLook(Look l) {
		CoreConfig c = CoreClient.CONFIG;
		c.gradeLook = l.name();
		c.gradeExposure = l.exposure;
		c.gradeContrast = l.contrast;
		c.gradeSaturation = l.saturation;
		c.gradeTemperature = l.temperature;
		c.gradeTint = l.tint;
		c.gradeVignette = l.vignette;
		c.gradeSharpen = l.sharpen;
		c.gradeEdited = false;
		c.save();
		markDirty();
	}

	public static void cycleLook(int dir) {
		Look[] all = Look.values();
		Look cur = Look.of(CoreClient.CONFIG.gradeLook);
		applyLook(all[Math.floorMod(cur.ordinal() + dir, all.length)]);
	}

	public static String lookTitle() {
		CoreConfig c = CoreClient.CONFIG;
		return Look.of(c.gradeLook).title + (c.gradeEdited ? "*" : "");
	}

	public static void markDirty() {
		dirty = true;
	}

	/** Every tick: keep the shader on (or off) and push slider changes to the GPU. */
	public static void tick(MinecraftClient client) {
		if (failed || client.world == null) return;
		GameRenderer gr = client.gameRenderer;
		boolean on = CoreClient.CONFIG.grading;
		Identifier current = gr.getPostProcessorId();
		try {
			if (on) {
				ensureTexture(client);
				if (dirty) upload();
				// spectating a mob (creeper / spider view) keeps vanilla's effect
				if (current == null) {
					((GameRendererInvoker) gr).core$setPostProcessor(EFFECT);
					// a shader that won't load would otherwise be retried every tick
					if (gr.getPostProcessorId() == null && ++attempts >= 3) {
						failed = true;
						System.err.println("[Core Client] Colour grading shader didn't load; turning it off for this session");
					}
				} else if (EFFECT.equals(current)) {
					attempts = 0;
				}
			} else if (EFFECT.equals(current)) {
				gr.clearPostProcessor();
			}
		} catch (Throwable t) {
			failed = true; // never let grading take the game down
			System.err.println("[Core Client] Colour grading disabled: " + t);
		}
	}

	private static void ensureTexture(MinecraftClient client) {
		if (texture != null) return;
		NativeImage img = new NativeImage(5, 1, false);
		texture = new NativeImageBackedTexture(() -> "core-client grading", img);
		// registered before the effect loads, so the shader samples this texture and not the file
		client.getTextureManager().registerTexture(PARAMS, texture);
		dirty = true;
	}

	private static int b(float v, float lo, float hi) {
		float t = (v - lo) / (hi - lo);
		return Math.round(Math.max(0f, Math.min(1f, t)) * 255f);
	}

	private static int argb(int r, int g, int b, int a) {
		return (a << 24) | (r << 16) | (g << 8) | b;
	}

	private static void upload() {
		CoreConfig c = CoreClient.CONFIG;
		Look l = Look.of(c.gradeLook);
		NativeImage img = texture.getImage();
		if (img == null) return;
		img.setColorArgb(0, 0, argb(b(c.gradeExposure, -1f, 1f), b(c.gradeContrast, 0.5f, 1.5f), b(c.gradeSaturation, 0f, 2f), b(l.vibrance, -1f, 1f)));
		img.setColorArgb(1, 0, argb(b(c.gradeTemperature, -1f, 1f), b(c.gradeTint, -1f, 1f), b(c.gradeVignette, 0f, 1f), b(c.gradeSharpen, 0f, 1f)));
		img.setColorArgb(2, 0, argb(b(l.sr, -0.1f, 0.1f), b(l.sg, -0.1f, 0.1f), b(l.sb, -0.1f, 0.1f), b(l.fade, 0f, 0.2f)));
		img.setColorArgb(3, 0, argb(b(l.hr, 0.8f, 1.2f), b(l.hg, 0.8f, 1.2f), b(l.hb, 0.8f, 1.2f), b(c.gradeStrength, 0f, 1f)));
		img.setColorArgb(4, 0, argb(b(l.grain, 0f, 1f), 0, 0, 255));
		texture.upload();
		dirty = false;
	}
}
