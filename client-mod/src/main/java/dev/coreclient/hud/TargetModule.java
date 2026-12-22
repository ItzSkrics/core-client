package dev.coreclient.hud;

import dev.coreclient.feature.Combat;
import dev.coreclient.ui.Theme;
import dev.coreclient.ui.Ui;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.LivingEntity;

/** Who you last hit: name, health bar and hearts, for a few seconds after each hit. */
public class TargetModule extends HudModule {
	private float shownHealth = -1f;

	public TargetModule() {
		super("target", "Target HUD", 0.44f, 0.58f);
	}

	@Override
	public boolean visible(MinecraftClient client, boolean editor) {
		return editor || Combat.target() != null;
	}

	@Override
	public void render(DrawContext ctx, MinecraftClient client, float dt, boolean editor) {
		LivingEntity t = Combat.target();
		String name = t != null ? t.getName().getString() : "Steve";
		float hp = t != null ? t.getHealth() + t.getAbsorptionAmount() : 14f;
		float max = t != null ? t.getMaxHealth() : 20f;
		float frac = Math.max(0f, Math.min(1f, hp / Math.max(1f, max)));
		shownHealth = shownHealth < 0 ? frac : Ui.approach(shownHealth, frac, 8f, dt);

		String hearts = String.format("%.1f \u2764", hp / 2f);
		int pad = 5, barW = 86;
		w = pad * 2 + Math.max(barW, Ui.width(name) + 8 + Ui.width(hearts));
		h = 27;
		Ui.round(ctx, x, y, w, h, Theme.hudBg());
		Ui.text(ctx, name, x + pad, y + 4, Theme.TEXT);
		int hc = frac > 0.5f ? 0xFF5BD47A : frac > 0.25f ? 0xFFF2C14E : 0xFFFF6B6B;
		Ui.text(ctx, hearts, x + w - pad - Ui.width(hearts), y + 4, hc);
		int bw = w - pad * 2, by = y + 17;
		Ui.round(ctx, x + pad, by, bw, 5, 0xFF2A303C);
		// the bar slides down after a hit so you can see the damage you did
		Ui.round(ctx, x + pad, by, Math.round(bw * shownHealth), 5, Theme.withAlpha(hc, 0x70));
		Ui.round(ctx, x + pad, by, Math.round(bw * frac), 5, hc);
	}
}
