package dev.coreclient.feature;

import dev.coreclient.CoreClient;
import dev.coreclient.ui.Theme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.AttackIndicator;

/** Custom crosshairs: Cross, Dot, Circle and Plus + dot, in white or your accent, with a dark outline. */
public final class Crosshair {
	private Crosshair() {}

	public static final String[] STYLES = {"Vanilla", "Cross", "Dot", "Circle", "Plus + dot"};
	public static final String[] COLOR_NAMES = {"White", "Accent", "Red", "Green", "Cyan", "Yellow", "Pink"};
	private static final int[] COLORS = {0xFFFFFFFF, 0, 0xFFFF4D4D, 0xFF5BD47A, 0xFF4DE1FF, 0xFFFFE14D, 0xFFFF7AD9};

	public static int color() {
		int i = Math.floorMod(CoreClient.CONFIG.crosshairColor, COLORS.length);
		return i == 1 ? Theme.accent() : COLORS[i];
	}

	/** Draw ours. Returns false to let vanilla draw its own. */
	public static boolean draw(DrawContext ctx) {
		var cfg = CoreClient.CONFIG;
		if (!cfg.crosshairOn) return false;
		int style = Math.max(1, Math.min(4, cfg.crosshairStyle));
		MinecraftClient c = MinecraftClient.getInstance();
		if (c.player == null || !c.options.getPerspective().isFirstPerson()) return true;

		int cx = ctx.getScaledWindowWidth() / 2, cy = ctx.getScaledWindowHeight() / 2;
		int col = color();
		int out = cfg.crosshairOutline ? 0xA0000000 : 0;
		int len = Math.max(1, cfg.crosshairSize), gap = Math.max(0, cfg.crosshairGap);
		switch (style) {
			case 1 -> cross(ctx, cx, cy, col, out, gap, len);
			case 2 -> box(ctx, cx - 1, cy - 1, 2, 2, col, out);
			case 3 -> circle(ctx, cx, cy, col, out, len);
			case 4 -> {
				cross(ctx, cx, cy, col, out, gap + 1, len);
				box(ctx, cx - 1, cy - 1, 2, 2, col, out);
			}
			default -> { }
		}

		// keep the attack cooldown (1.9+ PvP) under the crosshair
		if (c.options.getAttackIndicator().getValue() == AttackIndicator.CROSSHAIR) {
			float p = c.player.getAttackCooldownProgress(0f);
			if (p < 1f) {
				int w = 16, x = cx - w / 2, y = cy + 8;
				if (out != 0) ctx.fill(x - 1, y - 1, x + w + 1, y + 3, out);
				ctx.fill(x, y, x + Math.round(w * p), y + 2, col);
			}
		}
		return true;
	}

	private static void box(DrawContext ctx, int x, int y, int w, int h, int col, int out) {
		if (out != 0) ctx.fill(x - 1, y - 1, x + w + 1, y + h + 1, out);
		ctx.fill(x, y, x + w, y + h, col);
	}

	private static void cross(DrawContext ctx, int cx, int cy, int col, int out, int gap, int len) {
		box(ctx, cx - gap - len, cy, len, 1, col, out);
		box(ctx, cx + gap + 1, cy, len, 1, col, out);
		box(ctx, cx, cy - gap - len, 1, len, col, out);
		box(ctx, cx, cy + gap + 1, 1, len, col, out);
	}

	private static void circle(DrawContext ctx, int cx, int cy, int col, int out, int r) {
		int n = Math.max(12, r * 7);
		for (int pass = out != 0 ? 0 : 1; pass < 2; pass++) {
			for (int i = 0; i < n; i++) {
				double a = i * Math.PI * 2 / n;
				int x = cx + (int) Math.round(Math.cos(a) * r), y = cy + (int) Math.round(Math.sin(a) * r);
				if (pass == 0) ctx.fill(x - 1, y - 1, x + 2, y + 2, out);
				else ctx.fill(x, y, x + 1, y + 1, col);
			}
		}
	}
}
