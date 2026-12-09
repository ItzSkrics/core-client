package dev.coreclient.ui;

import dev.coreclient.CoreClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

/** Small drawing helpers for the flat, rounded look. */
public final class Ui {
	private Ui() {}

	public static TextRenderer font() {
		return MinecraftClient.getInstance().textRenderer;
	}

	/** Filled rectangle with 1px rounded corners. */
	public static void round(DrawContext ctx, int x, int y, int w, int h, int color) {
		if (w <= 2 || h <= 2) {
			ctx.fill(x, y, x + w, y + h, color);
			return;
		}
		ctx.fill(x + 1, y, x + w - 1, y + h, color);
		ctx.fill(x, y + 1, x + 1, y + h - 1, color);
		ctx.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
	}

	/** 1px outline with rounded corners. */
	public static void outline(DrawContext ctx, int x, int y, int w, int h, int color) {
		ctx.fill(x + 1, y, x + w - 1, y + 1, color);
		ctx.fill(x + 1, y + h - 1, x + w - 1, y + h, color);
		ctx.fill(x, y + 1, x + 1, y + h - 1, color);
		ctx.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
	}

	public static void text(DrawContext ctx, String s, int x, int y, int color) {
		ctx.drawText(font(), s, x, y, color, CoreClient.CONFIG.textShadow);
	}

	public static void centered(DrawContext ctx, String s, int cx, int y, int color) {
		text(ctx, s, cx - font().getWidth(s) / 2, y, color);
	}

	/** Text drawn at a scale, top-left at (x, y) in unscaled coords. */
	public static void scaled(DrawContext ctx, String s, int x, int y, float scale, int color, boolean shadow) {
		ctx.getMatrices().pushMatrix();
		ctx.getMatrices().translate(x, y);
		ctx.getMatrices().scale(scale, scale);
		ctx.drawText(font(), s, 0, 0, color, shadow);
		ctx.getMatrices().popMatrix();
	}

	public static int width(String s) {
		return font().getWidth(s);
	}

	/** Frame-rate independent smoothing toward a target. */
	public static float approach(float current, float target, float speed, float dtSeconds) {
		float k = 1f - (float) Math.exp(-speed * dtSeconds);
		return current + (target - current) * k;
	}
}
