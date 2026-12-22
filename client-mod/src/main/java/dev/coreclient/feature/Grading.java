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
 * In-game colour grading with plain sliders (brightness, contrast, saturation...). One post-processing
 * shader (assets/core-client/shaders/post/grade.fsh) runs on the world before the HUD is drawn. Its
 * settings live in a tiny 5x1 texture that we rewrite whenever a slider moves, so changes are instant.
 * With every slider at 0 the shader is switched off completely.
 */
public final class Grading {
	private Grading() {}

	public static final Identifier EFFECT = Identifier.of("core-client", "grade");
	private static final Identifier PARAMS = Identifier.of("core-client", "textures/effect/grade_params.png");

	private static NativeImageBackedTexture texture;
	private static boolean dirty = true;
	private static boolean failed;
	private static int attempts;

	public static void markDirty() {
		dirty = true;
	}

	public static void reset() {
		CoreConfig c = CoreClient.CONFIG;
		c.colBrightness = c.colContrast = c.colSaturation = c.colVibrance = 0f;
		c.colTemperature = c.colTint = c.colSharpness = c.colVignette = 0f;
		c.save();
		markDirty();
	}

	/** True when at least one slider is away from 0. */
	public static boolean changed() {
		CoreConfig c = CoreClient.CONFIG;
		return c.colBrightness != 0f || c.colContrast != 0f || c.colSaturation != 0f || c.colVibrance != 0f
				|| c.colTemperature != 0f || c.colTint != 0f || c.colSharpness != 0f || c.colVignette != 0f;
	}

	/** Every tick: keep the shader on (or off) and push slider changes to the GPU. */
	public static void tick(MinecraftClient client) {
		if (failed || client.world == null) return;
		GameRenderer gr = client.gameRenderer;
		boolean on = CoreClient.CONFIG.grading && changed();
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

	/** Map v from lo..hi to a byte. */
	private static int b(float v, float lo, float hi) {
		float t = (v - lo) / (hi - lo);
		return Math.round(Math.max(0f, Math.min(1f, t)) * 255f);
	}

	private static int argb(int r, int g, int b, int a) {
		return (a << 24) | (r << 16) | (g << 8) | b;
	}

	private static void upload() {
		CoreConfig c = CoreClient.CONFIG;
		NativeImage img = texture.getImage();
		if (img == null) return;
		// shader ranges: exposure -1..1 stops, contrast 0.5..1.5, saturation 0..2, vibrance -1..1
		img.setColorArgb(0, 0, argb(b(c.colBrightness, -1f, 1f), b(1f + c.colContrast * 0.5f, 0.5f, 1.5f),
				b(1f + c.colSaturation, 0f, 2f), b(c.colVibrance, -1f, 1f)));
		img.setColorArgb(1, 0, argb(b(c.colTemperature, -1f, 1f), b(c.colTint, -1f, 1f), b(c.colVignette, 0f, 1f), b(c.colSharpness, 0f, 1f)));
		img.setColorArgb(2, 0, argb(128, 128, 128, 0));   // no split toning, no fade
		img.setColorArgb(3, 0, argb(128, 128, 128, 255)); // neutral highlights, full strength
		img.setColorArgb(4, 0, argb(0, 0, 0, 255));       // no grain
		texture.upload();
		dirty = false;
	}
}
