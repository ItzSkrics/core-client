package dev.coreclient.hud;

import dev.coreclient.CoreClient;
import dev.coreclient.config.CoreConfig;
import dev.coreclient.ui.Theme;
import dev.coreclient.ui.Ui;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

/**
 * How the HUD looks: the box behind each element, key boxes for keystrokes, text colours and the
 * label format. "Vanilla" draws Minecraft's own hotbar slot (so texture packs restyle it too).
 */
public final class HudStyle {
	private HudStyle() {}

	public enum Style {
		CORE("Core"), VANILLA("Vanilla"), CLASSIC("Classic"), CLEAR("Text only");
		public final String title;
		Style(String t) { title = t; }
	}

	public static final String[] COLOR_NAMES = {"White", "Accent", "Gold", "Aqua", "Green", "Pink", "Grey"};
	private static final int[] COLORS = {0xFFFFFFFF, 0, 0xFFFFC94D, 0xFF55E6FF, 0xFF6BE38A, 0xFFFF8AD8, 0xFF9AA3B5};
	public static final String[] FORMATS = {"FPS 240", "240 FPS", "[FPS: 240]", "240"};

	private static final Identifier HOTBAR = Identifier.ofVanilla("hud/hotbar");

	public static Style style() {
		Style[] all = Style.values();
		return all[Math.floorMod(CoreClient.CONFIG.hudStyle, all.length)];
	}

	private static int color(int i) {
		i = Math.floorMod(i, COLORS.length);
		return i == 1 ? Theme.accent() : COLORS[i];
	}

	/** Colour for values (the numbers). */
	public static int text() {
		return color(CoreClient.CONFIG.hudTextColor);
	}

	/** Colour for labels (FPS, CPS...). */
	public static int label() {
		CoreConfig c = CoreClient.CONFIG;
		return c.hudLabelColor < 0 ? text() : color(c.hudLabelColor);
	}

	/** Inner padding and pill height for one line of text in this style. */
	public static int pad() {
		return switch (style()) { case CORE -> 5; case VANILLA -> 6; case CLASSIC -> 4; case CLEAR -> 1; };
	}

	public static int lineHeight() {
		return switch (style()) { case CORE -> 14; case VANILLA -> 16; case CLASSIC -> 13; case CLEAR -> 10; };
	}

	/** The box behind a HUD element. */
	public static void panel(DrawContext ctx, int x, int y, int w, int h) {
		switch (style()) {
			case CORE -> Ui.round(ctx, x, y, w, h, Theme.hudBg());
			case CLASSIC -> ctx.fill(x, y, x + w, y + h, Theme.withAlpha(0x000000, CoreClient.CONFIG.hudOpacity));
			case VANILLA -> hotbarSlot(ctx, x, y, w, h);
			case CLEAR -> { }
		}
	}

	/** A keystrokes key: background plus how "pressed" it is (0..1). Returns the text colour to use. */
	public static int key(DrawContext ctx, int x, int y, int w, int h, float pressed) {
		int accent = Theme.accent();
		switch (style()) {
			case CORE -> {
				Ui.round(ctx, x, y, w, h, Theme.mix(Theme.hudBg(), Theme.withAlpha(accent, 210), pressed));
				return Theme.mix(text(), 0xFF0B0D12, pressed);
			}
			case CLASSIC -> {
				// Lunar-style: dark box that turns white while held
				ctx.fill(x, y, x + w, y + h, Theme.mix(Theme.withAlpha(0x000000, CoreClient.CONFIG.hudOpacity), 0xE6FFFFFF, pressed));
				return Theme.mix(text(), 0xFF000000, pressed);
			}
			case VANILLA -> {
				hotbarSlot(ctx, x, y, w, h);
				if (pressed > 0.01f) ctx.fill(x + 3, y + 3, x + w - 3, y + h - 3, Theme.withAlpha(0xFFFFFF, Math.round(110 * pressed)));
				return text();
			}
			default -> {
				return Theme.mix(text(), accent, pressed);
			}
		}
	}

	/**
	 * Minecraft's hotbar slot, stretched to any size: corners and edges are cut from the real
	 * hotbar sprite so the 3px frame stays crisp, and the middle is stretched.
	 */
	public static void hotbarSlot(DrawContext ctx, int x, int y, int w, int h) {
		final int b = 3; // frame thickness in the sprite
		if (w < b * 2 + 1 || h < b * 2 + 1) return;
		int iw = w - b * 2, ih = h - b * 2;
		// corners: left side from the start of the hotbar, right side from its end (x 179..181)
		region(ctx, 0, 0, b, b, x, y, b, b);
		region(ctx, 179, 0, b, b, x + w - b, y, b, b);
		region(ctx, 0, 19, b, b, x, y + h - b, b, b);
		region(ctx, 179, 19, b, b, x + w - b, y + h - b, b, b);
		// edges, stretched along their length
		region(ctx, 3, 0, 16, b, x + b, y, iw, b);
		region(ctx, 3, 19, 16, b, x + b, y + h - b, iw, b);
		region(ctx, 0, 3, b, 16, x, y + b, b, ih);
		region(ctx, 179, 3, b, 16, x + w - b, y + b, b, ih);
		// the slot's inside
		region(ctx, 3, 3, 16, 16, x + b, y + b, iw, ih);
	}

	/** Draw sprite region (u, v, sw x sh) of the 182x22 hotbar sprite into (x, y, dw x dh). */
	private static void region(DrawContext ctx, int u, int v, int sw, int sh, int x, int y, int dw, int dh) {
		if (dw <= 0 || dh <= 0) return;
		ctx.getMatrices().pushMatrix();
		ctx.getMatrices().translate(x, y);
		ctx.getMatrices().scale(dw / (float) sw, dh / (float) sh);
		ctx.drawGuiTexture(RenderPipelines.GUI_TEXTURED, HOTBAR, 182, 22, u, v, 0, 0, sw, sh);
		ctx.getMatrices().popMatrix();
	}

	/**
	 * One "label value" line in the chosen format, drawn at (x, y). Returns its width.
	 * Pass draw = false to just measure.
	 */
	public static int line(DrawContext ctx, String label, String value, int x, int y, boolean draw) {
		int fmt = label.isEmpty() ? 3 : Math.floorMod(CoreClient.CONFIG.hudLabelFormat, FORMATS.length);
		int lc = label(), vc = text();
		String[] parts;
		int[] cols;
		switch (fmt) {
			case 0 -> { parts = new String[]{label + " ", value}; cols = new int[]{lc, vc}; }
			case 1 -> { parts = new String[]{value, " " + label}; cols = new int[]{vc, lc}; }
			case 2 -> { parts = new String[]{"[" + label + ": ", value, "]"}; cols = new int[]{lc, vc, lc}; }
			default -> { parts = new String[]{value}; cols = new int[]{vc}; }
		}
		int cx = x;
		for (int i = 0; i < parts.length; i++) {
			if (draw) Ui.text(ctx, parts[i], cx, y, cols[i]);
			cx += Ui.width(parts[i]);
		}
		return cx - x;
	}
}
