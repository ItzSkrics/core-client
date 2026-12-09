package dev.coreclient.ui;

import net.minecraft.client.gui.DrawContext;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * A flat, minimal button drawn by Core screens. Clicks are handled by {@link UiScreen},
 * which keeps the widget independent of vanilla's input API.
 */
public class UiButton {
	public int x, y, w, h;
	private final Supplier<String> label;
	private final Runnable action;
	private BooleanSupplier toggleState;
	private boolean primary;
	private float hover;
	private float knob = -1;

	/** Set by the screen each frame for enter animations. */
	public float alpha = 1f;
	public float slideY = 0f;

	public UiButton(int x, int y, int w, int h, Supplier<String> label, Runnable action) {
		this.x = x; this.y = y; this.w = w; this.h = h;
		this.label = label;
		this.action = action;
	}

	public static UiButton of(int x, int y, int w, int h, String label, Runnable action) {
		return new UiButton(x, y, w, h, () -> label, action);
	}

	public UiButton toggle(BooleanSupplier state) {
		this.toggleState = state;
		return this;
	}

	public UiButton primary() {
		this.primary = true;
		return this;
	}

	public boolean isOver(double mx, double my) {
		return alpha > 0.6f && mx >= x && my >= y && mx < x + w && my < y + h;
	}

	public void click() {
		action.run();
	}

	public void render(DrawContext ctx, int mx, int my, float dt) {
		if (alpha <= 0.01f) return;
		hover = Ui.approach(hover, isOver(mx, my) ? 1f : 0f, 16f, dt);
		int accent = Theme.accent();
		int bx = x, by = Math.round(y + slideY);

		if (toggleState != null) {
			// settings row: no box until hovered, label left, switch right
			Ui.round(ctx, bx, by, w, h, Theme.fade(0x14FFFFFF, hover * alpha));
			Ui.text(ctx, label.get(), bx + 7, by + (h - 8) / 2, Theme.fade(Theme.mix(0xFFC9D0DC, Theme.TEXT, hover), alpha));
			boolean on = toggleState.getAsBoolean();
			knob = knob < 0 ? (on ? 1f : 0f) : Ui.approach(knob, on ? 1f : 0f, 18f, dt);
			int pw = 20, ph = 10, px = bx + w - pw - 6, py = by + (h - ph) / 2;
			Ui.round(ctx, px, py, pw, ph, Theme.fade(Theme.mix(0xFF2A303C, accent, knob), alpha));
			int kx = Math.round(px + 1 + (pw - 10) * knob);
			Ui.round(ctx, kx, py + 1, 8, ph - 2, Theme.fade(Theme.mix(0xFF8A93A6, 0xFF0B0D12, knob), alpha));
			return;
		}

		String text = label.get();
		int ty = by + (h - 8) / 2;
		if (primary) {
			Ui.round(ctx, bx, by, w, h, Theme.fade(Theme.mix(accent, 0xFFFFFFFF, hover * 0.25f), alpha));
			ctx.drawText(Ui.font(), text, bx + (w - Ui.width(text)) / 2, ty, Theme.fade(0xFF0B0D12, alpha), false);
		} else {
			Ui.round(ctx, bx, by, w, h, Theme.fade(Theme.mix(0x12FFFFFF, 0x24FFFFFF, hover), alpha));
			Ui.centered(ctx, text, bx + w / 2, ty, Theme.fade(Theme.mix(0xFFC9D0DC, 0xFFFFFFFF, hover), alpha));
		}
	}
}
