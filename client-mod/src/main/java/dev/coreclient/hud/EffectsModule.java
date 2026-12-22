package dev.coreclient.hud;

import dev.coreclient.ui.Theme;
import dev.coreclient.ui.Ui;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.entity.effect.StatusEffectInstance;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Active potion effects with icon, level and time left. Ones about to run out blink. */
public class EffectsModule extends HudModule {
	public EffectsModule() {
		super("effects", "Effects", 0.82f, 0.30f);
	}

	private static final String[] ROMAN = {"", " II", " III", " IV", " V", " VI", " VII", " VIII", " IX", " X"};

	@Override
	public boolean visible(MinecraftClient client, boolean editor) {
		return editor || (client.player != null && !client.player.getStatusEffects().isEmpty());
	}

	@Override
	public void render(DrawContext ctx, MinecraftClient client, float dt, boolean editor) {
		List<String[]> rows = new ArrayList<>();
		List<StatusEffectInstance> list = new ArrayList<>();
		if (client.player != null) {
			list.addAll(client.player.getStatusEffects());
			list.sort(Comparator.comparingInt(StatusEffectInstance::getDuration).reversed());
		}
		for (StatusEffectInstance e : list) {
			int amp = e.getAmplifier();
			String name = e.getEffectType().value().getName().getString() + (amp > 0 && amp < ROMAN.length ? ROMAN[amp] : amp > 0 ? " " + (amp + 1) : "");
			rows.add(new String[]{name, e.isInfinite() ? "\u221E" : time(e.getDuration())});
		}
		if (rows.isEmpty() && editor) {
			rows.add(new String[]{"Speed II", "1:30"});
			rows.add(new String[]{"Strength", "0:45"});
		}
		int pad = 5, rowH = 13, icon = rows.size() == list.size() ? 11 : 0;
		int wMax = 0;
		for (String[] r : rows) wMax = Math.max(wMax, Ui.width(r[0]) + 8 + Ui.width(r[1]));
		w = pad * 2 + icon + wMax;
		h = pad + rows.size() * rowH + 1;
		Ui.round(ctx, x, y, w, h, Theme.hudBg());
		long ms = System.currentTimeMillis();
		for (int i = 0; i < rows.size(); i++) {
			int ry = y + pad - 1 + i * rowH;
			if (icon > 0) {
				StatusEffectInstance e = list.get(i);
				ctx.drawGuiTexture(RenderPipelines.GUI_TEXTURED, InGameHud.getEffectTexture(e.getEffectType()), x + pad, ry, 9, 9);
			}
			boolean ending = i < list.size() && !list.get(i).isInfinite() && list.get(i).getDuration() < 200;
			int timeCol = ending && (ms / 400) % 2 == 0 ? 0xFFFF6B6B : Theme.TEXT_DIM;
			Ui.text(ctx, rows.get(i)[0], x + pad + icon, ry + 1, Theme.TEXT);
			String tm = rows.get(i)[1];
			Ui.text(ctx, tm, x + w - pad - Ui.width(tm), ry + 1, timeCol);
		}
	}

	private static String time(int ticks) {
		int s = ticks / 20;
		return s >= 3600 ? (s / 3600) + "h" : (s / 60) + ":" + String.format("%02d", s % 60);
	}
}
