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
import org.lwjgl.glfw.GLFW;

/**
 * The liquid metal background as a real GPU shader (assets/core-client/shaders/core/liquid.fsh),
 * computed for every pixel of the screen. It's drawn as one full-screen quad with a custom GUI
 * pipeline; the shader's inputs (time, theme colour, mouse, window shape, last click) ride in a 6x1 texture.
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
	private static float clickX = 0.5f, clickY = 0.5f;
	private static long clickNs;
	private static boolean leftWas = true;
	/** How fast the metal flows (1 = the original speed). */
	private static final double SPEED = 0.5;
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

	/** Menu background choices, in the order the Look tab cycles through them. */
	public static final int[] STYLE_ORDER = {0, 3, 4, 5, 6, 7, 8, 1, 2};
	public static final String[] STYLE_NAMES = {"Liquid metal", "Panorama", "Plain", "Silk", "Aurora", "Gradient", "Contours", "Smoke", "Stars"};

	/** Shader mode for a menuStyle setting, or -1 for Panorama and Plain (no shader). */
	public static int shaderMode(int style) {
		return switch (style) {
			case 0 -> 0;
			case 3 -> 1;
			case 4 -> 2;
			case 5 -> 3;
			case 6 -> 4;
			case 7 -> 5;
			case 8 -> 6;
			default -> -1;
		};
	}

	public static String styleName(int style) {
		return style >= 0 && style < STYLE_NAMES.length ? STYLE_NAMES[style] : STYLE_NAMES[0];
	}

	/** The next background after this one (for the settings card). */
	public static int nextStyle(int style) {
		for (int i = 0; i < STYLE_ORDER.length; i++) {
			if (STYLE_ORDER[i] == style) return STYLE_ORDER[(i + 1) % STYLE_ORDER.length];
		}
		return 0;
	}

	/** Whether the current setting is drawn by this shader. */
	public static boolean active() {
		return shaderMode(dev.coreclient.CoreClient.CONFIG.menuStyle) >= 0;
	}

	/** Draws the background. Returns false if the shader can't be used (the caller falls back). */
	public static boolean draw(DrawContext ctx, int w, int h, int mouseX, int mouseY, float brightness) {
		int mode = shaderMode(dev.coreclient.CoreClient.CONFIG.menuStyle);
		if (mode < 0 || !usable()) return false;
		try {
			if (params == null) {
				params = new NativeImageBackedTexture(() -> "core-client liquid params", new NativeImage(6, 1, false));
				MinecraftClient.getInstance().getTextureManager().registerTexture(PARAMS, params);
			}
			long now = System.nanoTime();
			float dt = lastNs == 0 ? 0f : Math.min(0.1f, (now - lastNs) / 1e9f);
			lastNs = now;
			// the ripple follows the cursor smoothly
			float k = 1f - (float) Math.exp(-dt * 6f);
			mx += (mouseX / (float) Math.max(1, w) - mx) * k;
			my += (mouseY / (float) Math.max(1, h) - my) * k;

			// any click on a menu drops a splash where the mouse is
			long win = MinecraftClient.getInstance().getWindow().getHandle();
			boolean left = GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
			if (left && !leftWas) {
				clickX = mouseX / (float) Math.max(1, w);
				clickY = mouseY / (float) Math.max(1, h);
				clickNs = now;
			}
			leftWas = left;
			float age = clickNs == 0 ? 12f : Math.min(12f, (now - clickNs) / 1e9f);

			double t = ((now - START) / 1e9 * SPEED) % 4096.0;
			int tv = (int) Math.round(t / 4096.0 * 16777215.0);
			int acc = Theme.accent();
			int b = Math.round(Math.max(0f, Math.min(1f, brightness)) * 255f);
			int mxv = Math.round(Math.max(0f, Math.min(1f, mx)) * 65535f), myv = Math.round(Math.max(0f, Math.min(1f, my)) * 65535f);
			int asp = Math.min(65535, Math.round(w / (float) Math.max(1, h) * 1000f));
			NativeImage img = params.getImage();
			img.setColorArgb(0, 0, argb(255, (tv >> 16) & 255, (tv >> 8) & 255, tv & 255));
			img.setColorArgb(1, 0, argb(b, (acc >> 16) & 255, (acc >> 8) & 255, acc & 255));
			img.setColorArgb(2, 0, argb(myv & 255, (mxv >> 8) & 255, mxv & 255, (myv >> 8) & 255));
			img.setColorArgb(3, 0, argb(255, (asp >> 8) & 255, asp & 255, mode));
			int cx = Math.round(Math.max(0f, Math.min(1f, clickX)) * 65535f), cy = Math.round(Math.max(0f, Math.min(1f, clickY)) * 65535f);
			int ag = Math.min(65535, Math.round(age * 5000f));
			img.setColorArgb(4, 0, argb(cy & 255, (cx >> 8) & 255, cx & 255, (cy >> 8) & 255));
			img.setColorArgb(5, 0, argb(255, (ag >> 8) & 255, ag & 255, 0));
			params.upload();
			// the 6x1 texture stretched over the screen: texCoord runs 0..1 across it
			ctx.drawTexture(PIPELINE, PARAMS, 0, 0, 0f, 0f, w, h, 6, 1, 6, 1);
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
