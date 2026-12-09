package dev.coreclient.ui;

import dev.coreclient.CoreClient;

/** Colors used across the client. All colors are ARGB. */
public final class Theme {
	private Theme() {}

	public static final String[] ACCENT_NAMES = {"Cyan", "Violet", "Rose", "Mint", "Amber", "Ice"};
	public static final int[] ACCENTS = {0xFF40E0FF, 0xFF9B7BFF, 0xFFFF5C8A, 0xFF4DFFB0, 0xFFFFB84D, 0xFFE8EEF7};

	public static final int TEXT = 0xFFF0F4FA;
	public static final int TEXT_DIM = 0xFF8A93A6;
	public static final int PANEL = 0xF0101319;
	public static final int PANEL_LIGHT = 0xFF1C212C;
	public static final int BG_TOP = 0xFF0B0D12;
	public static final int BG_BOTTOM = 0xFF151A24;

	public static int accent() {
		int i = CoreClient.CONFIG.accent;
		return ACCENTS[Math.floorMod(i, ACCENTS.length)];
	}

	public static String accentName() {
		return ACCENT_NAMES[Math.floorMod(CoreClient.CONFIG.accent, ACCENT_NAMES.length)];
	}

	public static int hudBg() {
		return CoreClient.CONFIG.hudOpacity << 24 | 0x0B0D12;
	}

	public static int withAlpha(int color, int alpha) {
		return (Math.max(0, Math.min(255, alpha)) << 24) | (color & 0xFFFFFF);
	}

	/** Multiply a color's alpha by {@code f} (0..1). */
	public static int fade(int color, float f) {
		int a = Math.round((color >>> 24) * Math.max(0f, Math.min(1f, f)));
		return a << 24 | (color & 0xFFFFFF);
	}

	public static int mix(int a, int b, float t) {
		t = Math.max(0f, Math.min(1f, t));
		int aa = a >>> 24, ar = a >> 16 & 255, ag = a >> 8 & 255, ab = a & 255;
		int ba = b >>> 24, br = b >> 16 & 255, bg = b >> 8 & 255, bb = b & 255;
		return (int) (aa + (ba - aa) * t) << 24 | (int) (ar + (br - ar) * t) << 16
				| (int) (ag + (bg - ag) * t) << 8 | (int) (ab + (bb - ab) * t);
	}
}
