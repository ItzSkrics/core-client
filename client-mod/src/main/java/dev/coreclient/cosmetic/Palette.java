package dev.coreclient.cosmetic;

import dev.coreclient.CoreClient;
import dev.coreclient.ui.Theme;

/**
 * Cosmetic colours. The launcher reads your skin and writes its main colours into the
 * config (primary, secondary, accent, dark); without that, they come from the theme accent.
 */
public final class Palette {
	private Palette() {}

	public static int primary() { return get(0, 0xFFE8EEF7); }
	public static int secondary() { return get(1, 0xFF8A93A6); }
	public static int accent() { return get(2, Theme.accent()); }
	public static int dark() { return get(3, 0xFF1A1F29); }

	private static int get(int i, int fallback) {
		int[] p = CoreClient.CONFIG.cosmeticPalette;
		return p != null && p.length > i ? (0xFF000000 | p[i]) : fallback;
	}

	public static int shade(int argb, float f) {
		int a = argb >>> 24;
		int r = Math.min(255, Math.round((argb >> 16 & 255) * f));
		int g = Math.min(255, Math.round((argb >> 8 & 255) * f));
		int b = Math.min(255, Math.round((argb & 255) * f));
		return a << 24 | r << 16 | g << 8 | b;
	}

	public static int alpha(int argb, int a) {
		return (a & 255) << 24 | (argb & 0xFFFFFF);
	}

	public static int mix(int a, int b, float t) {
		return Theme.mix(a, b, t);
	}
}
