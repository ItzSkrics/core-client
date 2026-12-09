package dev.coreclient.hud;

import dev.coreclient.ui.Theme;
import dev.coreclient.ui.Ui;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.util.function.Function;

/** A "LABEL value" pill, e.g. FPS 240. */
public class TextModule extends HudModule {
	private final String label;
	private final Function<MinecraftClient, String> value;
	private final Function<MinecraftClient, Boolean> shown;

	public TextModule(String id, String name, String label, float defX, float defY,
					  Function<MinecraftClient, String> value) {
		this(id, name, label, defX, defY, value, c -> true);
	}

	public TextModule(String id, String name, String label, float defX, float defY,
					  Function<MinecraftClient, String> value, Function<MinecraftClient, Boolean> shown) {
		super(id, name, defX, defY);
		this.label = label;
		this.value = value;
		this.shown = shown;
	}

	@Override
	public boolean visible(MinecraftClient client, boolean editor) {
		return editor || shown.apply(client);
	}

	@Override
	public void render(DrawContext ctx, MinecraftClient client, float dt, boolean editor) {
		String v;
		try {
			v = value.apply(client);
		} catch (Exception e) {
			v = "-";
		}
		if (v == null) v = "-";
		int pad = 5;
		int lw = label.isEmpty() ? 0 : Ui.width(label) + 4;
		w = pad * 2 + lw + Ui.width(v);
		h = 15;
		Ui.round(ctx, x, y, w, h, Theme.hudBg());
		ctx.fill(x, y + 3, x + 1, y + h - 3, Theme.accent());
		if (!label.isEmpty()) Ui.text(ctx, label, x + pad, y + 4, Theme.accent());
		Ui.text(ctx, v, x + pad + lw, y + 4, Theme.TEXT);
	}
}
