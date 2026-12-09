package dev.coreclient.hud;

import dev.coreclient.feature.CpsCounter;
import dev.coreclient.ui.Theme;
import dev.coreclient.ui.Ui;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.KeyBinding;

/** WASD, mouse buttons with CPS, and space bar, with smooth press fades. */
public class KeystrokesModule extends HudModule {
	private static final int K = 20, GAP = 2;
	private final float[] fade = new float[7];

	public KeystrokesModule() {
		super("keystrokes", "Keystrokes", 0.006f, 0.30f);
	}

	@Override
	public void render(DrawContext ctx, MinecraftClient client, float dt, boolean editor) {
		GameOptions o = client.options;
		w = K * 3 + GAP * 2;
		h = K * 2 + GAP + (K + GAP) + 12 + GAP;

		key(ctx, 0, o.forwardKey, x + K + GAP, y, K, K, dt, null);
		key(ctx, 1, o.leftKey, x, y + K + GAP, K, K, dt, null);
		key(ctx, 2, o.backKey, x + K + GAP, y + K + GAP, K, K, dt, null);
		key(ctx, 3, o.rightKey, x + (K + GAP) * 2, y + K + GAP, K, K, dt, null);

		int row3 = y + (K + GAP) * 2;
		int half = (w - GAP) / 2;
		key(ctx, 4, o.attackKey, x, row3, half, K, dt, CpsCounter.left() + " CPS");
		key(ctx, 5, o.useKey, x + half + GAP, row3, w - half - GAP, K, dt, CpsCounter.right() + " CPS");

		int row4 = row3 + K + GAP;
		boolean jump = o.jumpKey.isPressed();
		fade[6] = Ui.approach(fade[6], jump ? 1f : 0f, 18f, dt);
		Ui.round(ctx, x, row4, w, 12, Theme.mix(Theme.hudBg(), Theme.withAlpha(Theme.accent(), 210), fade[6]));
		int bar = Theme.mix(Theme.TEXT_DIM, 0xFF0B0D12, fade[6]);
		ctx.fill(x + w / 2 - 12, row4 + 5, x + w / 2 + 12, row4 + 7, bar);
	}

	private void key(DrawContext ctx, int i, KeyBinding kb, int kx, int ky, int kw, int kh, float dt, String sub) {
		boolean down = kb.isPressed();
		fade[i] = Ui.approach(fade[i], down ? 1f : 0f, 18f, dt);
		int bg = Theme.mix(Theme.hudBg(), Theme.withAlpha(Theme.accent(), 210), fade[i]);
		int fg = Theme.mix(Theme.TEXT, 0xFF0B0D12, fade[i]);
		Ui.round(ctx, kx, ky, kw, kh, bg);

		String name;
		if (sub != null) {
			name = i == 4 ? "LMB" : "RMB";
		} else {
			name = kb.getBoundKeyLocalizedText().getString().toUpperCase();
			if (name.length() > 3) name = name.substring(0, 3);
		}
		if (sub == null) {
			ctx.drawText(Ui.font(), name, kx + (kw - Ui.width(name)) / 2, ky + (kh - 8) / 2, fg, false);
		} else {
			ctx.drawText(Ui.font(), name, kx + (kw - Ui.width(name)) / 2, ky + 2, fg, false);
			float s = 0.6f;
			int sw = Math.round(Ui.width(sub) * s);
			Ui.scaled(ctx, sub, kx + (kw - sw) / 2, ky + 12, s, Theme.mix(Theme.TEXT_DIM, 0xFF0B0D12, fade[i]), false);
		}
	}
}
