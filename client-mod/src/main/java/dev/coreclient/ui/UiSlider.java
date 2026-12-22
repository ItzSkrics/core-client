package dev.coreclient.ui;

import net.minecraft.client.gui.DrawContext;

import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/** A mod-card style slider: title and value on top, a draggable bar underneath. */
public class UiSlider extends UiButton {
	private final String title;
	private final float min, max, step;
	private final Supplier<Float> get;
	private final Consumer<Float> set;
	private final Function<Float, String> format;
	private float hoverAnim, shown = Float.NaN;
	private boolean dragging;

	public UiSlider(int w, int h, String title, float min, float max, float step,
					Supplier<Float> get, Consumer<Float> set, Function<Float, String> format) {
		super(0, 0, w, h, () -> title, () -> {});
		this.title = title;
		this.min = min;
		this.max = max;
		this.step = step;
		this.get = get;
		this.set = set;
		this.format = format;
	}

	private int barX() { return x + 9; }
	private int barW() { return w - 18; }

	/** Call every frame with the mouse state; returns true while this slider is being dragged. */
	public boolean drag(int mx, int my, boolean leftDown, boolean leftPressed) {
		if (leftPressed && alpha > 0.5f && isOver(mx, my)) dragging = true;
		if (!leftDown) dragging = false;
		if (dragging) {
			float t = (mx - barX()) / (float) barW();
			float v = min + Math.max(0f, Math.min(1f, t)) * (max - min);
			v = Math.round(v / step) * step;
			if (Math.abs(v - get.get()) > step * 0.01f) set.accept(v);
		}
		return dragging;
	}

	/** Right-click: back to 0 (or the nearest end if 0 isn't in range). */
	public void resetIfOver(int mx, int my) {
		if (alpha > 0.5f && isOver(mx, my)) set.accept(Math.max(min, Math.min(max, 0f)));
	}

	public boolean isDragging() {
		return dragging;
	}

	@Override
	public boolean isToggle() {
		return false;
	}

	@Override
	public void render(DrawContext ctx, int mx, int my, float dt) {
		if (alpha <= 0.01f) return;
		hoverAnim = Ui.approach(hoverAnim, (isOver(mx, my) || dragging) ? 1f : 0f, 16f, dt);
		int accent = Theme.accent();
		int bx = x, by = Math.round(y + slideY);
		Ui.round(ctx, bx, by, w, h, Theme.fade(Theme.mix(0x12FFFFFF, 0x20FFFFFF, hoverAnim), alpha));
		Ui.text(ctx, title, bx + 9, by + 7, Theme.fade(Theme.TEXT, alpha));
		float v = get.get();
		String val = format.apply(v);
		Ui.text(ctx, val, bx + w - 9 - Ui.width(val), by + 7, Theme.fade(accent, alpha));

		// bar: track, fill, knob (the fill glides to the value)
		float t = (v - min) / (max - min);
		shown = Float.isNaN(shown) ? t : Ui.approach(shown, t, 22f, dt);
		int tx = barX(), tw = barW(), ty = by + h - 9;
		Ui.round(ctx, tx, ty, tw, 3, Theme.fade(0xFF2A303C, alpha));
		int fw = Math.round(tw * shown);
		if (min < 0f && max > 0f) {
			// centred slider: fill from 0 out to the value, with a mark at 0
			int zx = Math.round(tw * (-min / (max - min)));
			Ui.round(ctx, tx + zx, ty - 2, 1, 7, Theme.fade(0xFF5C6475, alpha));
			int a = Math.min(zx, fw), b = Math.max(zx, fw);
			if (b > a) Ui.round(ctx, tx + a, ty, b - a, 3, Theme.fade(accent, alpha));
		} else if (fw > 0) {
			Ui.round(ctx, tx, ty, fw, 3, Theme.fade(accent, alpha));
		}
		int kx = tx + fw - 3;
		int ks = dragging ? 7 : Math.round(5 + 2 * hoverAnim);
		Ui.round(ctx, kx + (7 - ks) / 2, ty + 1 - ks / 2, ks, ks, Theme.fade(0xFFE8EEF7, alpha));
	}
}
