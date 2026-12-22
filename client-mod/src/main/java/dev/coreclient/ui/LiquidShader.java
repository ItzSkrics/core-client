package dev.coreclient.ui;

import com.mojang.blaze3d.pipeline.CompiledRenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

/**
 * The liquid metal background as a real GPU shader (assets/core-client/shaders/core/liquid.fsh),
 * computed for every pixel of the screen. It's drawn as one full-screen quad with a custom GUI
 * pipeline; the shader's inputs (time, theme colour, mouse, window shape) ride in a 4x1 texture.
 */
public final class LiquidShader {
	private LiquidShader() {}

	private static final Identifier PARAMS = Identifier.of("core-client", "liquid/params");

	public static final RenderPipeline PIPELINE = RenderPipeline.builder(RenderPipelines.POSITION_TEX_COLOR_SNIPPET)
			.withLocation(Identifier.of("core-client", "pipeline/liquid"))
			.withFragmentShader(Identifier.of("core-client", "core/liquid"))
			.build();

	private static NativeImageBackedTexture params;
	private static Boolean usable;
	private static float mx = 0.5f, my = 0.5f;
	private static long lastNs;
	private static final long START = System.nanoTime();

	/** Compiles the shader once; false if the GPU or a resource pack can't run it. */
	private static boolean usable() {
		if (usable == null) {
			try {
				CompiledRenderPipeline c = RenderSystem.getDevice().precompilePipeline(PIPELINE);
				usable = c != null && c.isValid();
				if (!usable) System.err.println("[Core Client] Liquid metal shader didn't compile; using the simple version");
			} catch (Throwable t) {
				usable = false;
				System.err.println("[Core Client] Liquid metal shader unavailable: " + t);
			}
		}
		return usable;
	}

	/** Draws the background. Returns false if the shader can't be used (the caller falls back). */
	public static boolean draw(DrawContext ctx, int w, int h, int mouseX, int mouseY, float brightness) {
		if (!usable()) return false;
		try {
			if (params == null) {
				params = new NativeImageBackedTexture(() -> "core-client liquid params", new NativeImage(4, 1, false));
				MinecraftClient.getInstance().getTextureManager().registerTexture(PARAMS, params);
			}
			long now = System.nanoTime();
			float dt = lastNs == 0 ? 0f : Math.min(0.1f, (now - lastNs) / 1e9f);
			lastNs = now;
			// the ripple follows the cursor smoothly
			float k = 1f - (float) Math.exp(-dt * 6f);
			mx += (mouseX / (float) Math.max(1, w) - mx) * k;
			my += (mouseY / (float) Math.max(1, h) - my) * k;

			double t = ((now - START) / 1e9) % 4096.0;
			int tv = (int) Math.round(t / 4096.0 * 16777215.0);
			int acc = Theme.accent();
			int b = Math.round(Math.max(0f, Math.min(1f, brightness)) * 255f);
			int mxv = Math.round(Math.max(0f, Math.min(1f, mx)) * 65535f), myv = Math.round(Math.max(0f, Math.min(1f, my)) * 65535f);
			int asp = Math.min(65535, Math.round(w / (float) Math.max(1, h) * 1000f));
			NativeImage img = params.getImage();
			img.setColorArgb(0, 0, argb(255, (tv >> 16) & 255, (tv >> 8) & 255, tv & 255));
			img.setColorArgb(1, 0, argb(b, (acc >> 16) & 255, (acc >> 8) & 255, acc & 255));
			img.setColorArgb(2, 0, argb(myv & 255, (mxv >> 8) & 255, mxv & 255, (myv >> 8) & 255));
			img.setColorArgb(3, 0, argb(255, (asp >> 8) & 255, asp & 255, 0));
			params.upload();
			// the 4x1 texture stretched over the screen: texCoord runs 0..1 across it
			ctx.drawTexture(PIPELINE, PARAMS, 0, 0, 0f, 0f, w, h, 4, 1, 4, 1);
			return true;
		} catch (Throwable t) {
			usable = false;
			System.err.println("[Core Client] Liquid metal shader turned off: " + t);
			return false;
		}
	}

	private static int argb(int a, int r, int g, int b) {
		return (a << 24) | (r << 16) | (g << 8) | b;
	}
}
