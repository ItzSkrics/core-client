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
	/** Card style: a second, dimmer line under the title (Lunar-style mod cards). */
	private String desc;
	/** Card style without a switch: shows this value on the right (e.g. "Cyan"). */
	private Supplier<String> value;
	/** Sidebar tab style: highlighted while this returns true. */
	private BooleanSupplier navActive;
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

	private boolean metal;

	/** Liquid-metal look for the main menu: chrome bar (primary) or dark glass with a chrome edge. */
	public UiButton metal() {
		this.metal = true;
		return this;
	}

	private Runnable settings;
	private float settingsHover;

	/** Adds a "..." button on a mod card that opens its settings. */
	public UiButton settings(Runnable open) {
		this.settings = open;
		return this;
	}

	public boolean hasSettings() {
		return settings != null;
	}

	public void openSettings() {
		if (settings != null) settings.run();
	}

	/** The "..." area: left of the switch on a mod card. */
	public boolean overSettings(double mx, double my) {
		if (settings == null || desc == null) return false;
		int right = x + w - (toggleState != null ? 36 : 8);
		return mx >= right - 18 && mx < right && my >= y && my < y + h;
	}

	public UiButton toggle(BooleanSupplier state) {
		this.toggleState = state;
		return this;
	}

	public UiButton card(String description) {
		this.desc = description;
		return this;
	}

	public UiButton value(Supplier<String> v) {
		this.value = v;
		return this;
	}

	public UiButton nav(BooleanSupplier active) {
		this.navActive = active;
		return this;
	}

	public UiButton primary() {
		this.primary = true;
		return this;
	}

	public boolean isToggle() {
		return toggleState != null;
	}

	public boolean isToggleOn() {
		return toggleState != null && toggleState.getAsBoolean();
	}

	public boolean isOver(double mx, double my) {
		return alpha > 0.6f && mx >= x && my >= y && mx < x + w && my < y + h;
	}

	private long pressNs;
	private Runnable pending;
	private long pendingNs;

	public void click() {
		pressNs = System.nanoTime();
		if (metal) {
			// liquid drop sound, and wait a beat so you see the press before the screen changes
			var client = net.minecraft.client.MinecraftClient.getInstance();
			float pitch = 1.15f + (float) Math.random() * 0.3f;
			client.getSoundManager().play(net.minecraft.client.sound.PositionedSoundInstance.ui(
					net.minecraft.sound.SoundEvents.BLOCK_POINTED_DRIPSTONE_DRIP_WATER, pitch, 1.0f));
			pending = action;
			pendingNs = pressNs + 110_000_000L;
		} else {
			action.run();
		}
	}

	/** Press animation: squash in fast, then spring back with a little wobble. */
	private float pressScale(float k) {
		if (k < 0.08f) return 1f - 0.045f * (k / 0.08f);
		float u = k - 0.08f;
		return 1f - 0.045f * (float) (Math.exp(-u * 14.0) * Math.cos(u * 26.0));
	}

	public void render(DrawContext ctx, int mx, int my, float dt) {
		long now = System.nanoTime();
		if (pending != null && now >= pendingNs) {
			Runnable r = pending;
			pending = null;
			r.run();
		}
		float k = pressNs == 0 ? 9f : (now - pressNs) / 1e9f;
		if (k > 0.6f || alpha <= 0.01f) {
			renderButton(ctx, mx, my, dt);
			return;
		}
		float sc = pressScale(k);
		float cx = x + w / 2f, cy = y + slideY + h / 2f;
		ctx.getMatrices().pushMatrix();
		ctx.getMatrices().translate(cx, cy);
		ctx.getMatrices().scale(sc, sc);
		ctx.getMatrices().translate(-cx, -cy);
		renderButton(ctx, mx, my, dt);
		// a bright flash that drains away like liquid running off the surface
		float flash = (float) Math.exp(-k * 8.0) * alpha;
		if (flash > 0.02f) {
			int by = Math.round(y + slideY);
			int drained = Math.round(h * Math.min(1f, k / 0.35f)); // the flash slides down as it fades
			int col = metal ? 0xFFFFFF : Theme.accent();
			Ui.round(ctx, x, by + drained, w, h - drained, Theme.withAlpha(col & 0xFFFFFF, Math.round(90 * flash)));
		}
		ctx.getMatrices().popMatrix();
	}

	private void renderButton(DrawContext ctx, int mx, int my, float dt) {
		if (alpha <= 0.01f) return;
		hover = Ui.approach(hover, isOver(mx, my) ? 1f : 0f, 16f, dt);
		int accent = Theme.accent();
		int bx = x, by = Math.round(y + slideY);

		if (navActive != null) {
			boolean on = navActive.getAsBoolean();
			Ui.round(ctx, bx, by, w, h, Theme.fade(on ? 0x1AFFFFFF : Theme.withAlpha(0xFFFFFF, Math.round(14 * hover)), alpha));
			if (on) Ui.round(ctx, bx, by + 4, 2, h - 8, Theme.fade(accent, alpha));
			Ui.text(ctx, label.get(), bx + 10, by + (h - 8) / 2,
					Theme.fade(on ? Theme.TEXT : Theme.mix(0xFF8A93A6, 0xFFC9D0DC, hover), alpha));
			return;
		}

		if (desc != null) {
			// mod card: title + description, switch (or value) on the right
			boolean on = toggleState != null && toggleState.getAsBoolean();
			Ui.round(ctx, bx, by, w, h, Theme.fade(Theme.mix(0x12FFFFFF, 0x20FFFFFF, hover), alpha));
			if (on) Ui.round(ctx, bx, by + 6, 2, h - 12, Theme.fade(accent, alpha));
			Ui.text(ctx, label.get(), bx + 9, by + 7, Theme.fade(Theme.TEXT, alpha));
			Ui.scaled(ctx, desc, bx + 9, by + 19, 0.75f, Theme.fade(0xFF6B7385, alpha), false);
			if (settings != null) {
				// "..." button that opens this mod's settings
				settingsHover = Ui.approach(settingsHover, overSettings(mx, my) ? 1f : 0f, 18f, dt);
				int right = bx + w - (toggleState != null ? 36 : 8);
				int sx = right - 18, sy = by + (h - 14) / 2;
				Ui.round(ctx, sx, sy, 16, 14, Theme.fade(Theme.withAlpha(0xFFFFFF, Math.round(10 + 26 * settingsHover)), alpha));
				int dc = Theme.fade(Theme.mix(0xFF8A93A6, Theme.TEXT, settingsHover), alpha);
				for (int i = 0; i < 3; i++) ctx.fill(sx + 4 + i * 3, sy + 6, sx + 6 + i * 3, sy + 8, dc);
			}
			if (toggleState != null) {
				knob = knob < 0 ? (on ? 1f : 0f) : Ui.approach(knob, on ? 1f : 0f, 18f, dt);
				int pw = 20, ph = 10, px = bx + w - pw - 8, py = by + (h - ph) / 2;
				Ui.round(ctx, px, py, pw, ph, Theme.fade(Theme.mix(0xFF2A303C, accent, knob), alpha));
				int kx = Math.round(px + 1 + (pw - 10) * knob);
				Ui.round(ctx, kx, py + 1, 8, ph - 2, Theme.fade(Theme.mix(0xFF8A93A6, 0xFF0B0D12, knob), alpha));
			} else if (value != null) {
				String v = value.get();
				Ui.text(ctx, v, bx + w - 8 - Ui.width(v), by + (h - 8) / 2, Theme.fade(accent, alpha));
			}
			return;
		}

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
		if (metal) {
			renderMetal(ctx, bx, by, text, ty);
			return;
		}
		if (primary) {
			Ui.round(ctx, bx, by, w, h, Theme.fade(Theme.mix(accent, 0xFFFFFFFF, hover * 0.25f), alpha));
			ctx.drawText(Ui.font(), text, bx + (w - Ui.width(text)) / 2, ty, Theme.fade(0xFF0B0D12, alpha), false);
		} else {
			Ui.round(ctx, bx, by, w, h, Theme.fade(Theme.mix(0x12FFFFFF, 0x24FFFFFF, hover), alpha));
			Ui.centered(ctx, text, bx + w / 2, ty, Theme.fade(Theme.mix(0xFFC9D0DC, 0xFFFFFFFF, hover), alpha));
		}
	}

	private static int lerpRgb(int a, int b, float t) {
		return Theme.mix(a, b, Math.max(0f, Math.min(1f, t)));
	}

	private void renderMetal(DrawContext ctx, int bx, int by, String text, int ty) {
		int accent = Theme.accent() | 0xFF000000;
		int white = 0xFFFFFFFF, black = 0xFF000000;
		if (primary) {
			// chrome bar: light at the top, the accent in the middle, darker at the bottom
			int top = lerpRgb(accent, white, 0.55f + 0.2f * hover);
			int bottom = lerpRgb(accent, black, 0.25f - 0.1f * hover);
			ctx.fillGradient(bx + 1, by, bx + w - 1, by + h, Theme.fade(top, alpha), Theme.fade(bottom, alpha));
			ctx.fillGradient(bx, by + 1, bx + 1, by + h - 1, Theme.fade(top, alpha), Theme.fade(bottom, alpha));
			ctx.fillGradient(bx + w - 1, by + 1, bx + w, by + h - 1, Theme.fade(top, alpha), Theme.fade(bottom, alpha));
			ctx.fill(bx + 1, by + 1, bx + w - 1, by + 2, Theme.fade(0x70FFFFFF, alpha));          // top highlight
			ctx.fill(bx + 1, by + h - 1, bx + w - 1, by + h, Theme.fade(0x40000000, alpha));      // bottom edge
		} else {
			// dark glass with a chrome edge that brightens on hover
			ctx.fill(bx + 1, by + 1, bx + w - 1, by + h - 1, Theme.fade(Theme.mix(0xC80E1016, 0xD8181C26, hover), alpha));
			int edgeTop = lerpRgb(lerpRgb(accent, white, 0.35f), white, hover * 0.5f);
			int edgeBottom = lerpRgb(accent, black, 0.75f - 0.25f * hover);
			ctx.fill(bx + 1, by, bx + w - 1, by + 1, Theme.fade(Theme.withAlpha(edgeTop, 170 + Math.round(85 * hover)), alpha));
			ctx.fill(bx + 1, by + h - 1, bx + w - 1, by + h, Theme.fade(Theme.withAlpha(edgeBottom, 200), alpha));
			ctx.fillGradient(bx, by + 1, bx + 1, by + h - 1, Theme.fade(Theme.withAlpha(edgeTop, 150 + Math.round(80 * hover)), alpha),
					Theme.fade(Theme.withAlpha(edgeBottom, 200), alpha));
			ctx.fillGradient(bx + w - 1, by + 1, bx + w, by + h - 1, Theme.fade(Theme.withAlpha(edgeTop, 150 + Math.round(80 * hover)), alpha),
					Theme.fade(Theme.withAlpha(edgeBottom, 200), alpha));
		}
		// a sheen sweeps across while hovered
		if (hover > 0.02f) {
			float t = (System.nanoTime() / 1e9f * 0.8f) % 1.6f - 0.3f;
			int cx = bx + Math.round(t * w);
			ctx.enableScissor(bx + 1, by + 1, bx + w - 1, by + h - 1);
			for (int i = -8; i <= 8; i++) {
				int a = Math.round((primary ? 90 : 55) * hover * alpha * (1f - Math.abs(i) / 9f));
				if (a <= 0) continue;
				// slanted: each column is shifted with height via two short pieces
				int x = cx + i;
				ctx.fill(x, by + 1, x + 1, by + h / 2, (a << 24) | 0xFFFFFF);
				ctx.fill(x - 2, by + h / 2, x - 1, by + h - 1, (a << 24) | 0xFFFFFF);
			}
			ctx.disableScissor();
		}
		int fg = primary ? 0xFF0B0D12 : Theme.mix(0xFFD5DBE5, 0xFFFFFFFF, hover);
		ctx.drawText(Ui.font(), text, bx + (w - Ui.width(text)) / 2, ty, Theme.fade(fg, alpha), !primary);
	}
}
