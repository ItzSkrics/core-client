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

	// Text is rebuilt at most 10 times a second instead of every frame
	private static final long REFRESH_NS = 100_000_000L;
	private long nextRefresh;
	private String cached = "-";
	private int cachedW;
	private int labelWidth() {
		return label.isEmpty() ? 0 : Ui.width(label) + 4;
	}

	@Override
	public void render(DrawContext ctx, MinecraftClient client, float dt, boolean editor) {
		long now = System.nanoTime();
		if (now >= nextRefresh) {
			nextRefresh = now + REFRESH_NS;
			String v;
			try {
				v = value.apply(client);
			} catch (Exception e) {
				v = "-";
			}
			if (v == null) v = "-";
			if (!v.equals(cached)) {
				cached = v;
				cachedW = Ui.width(v);
			}
			if (cachedW == 0) cachedW = Ui.width(cached);
		}
		int pad = 5;
		int lw = labelWidth();
		w = pad * 2 + lw + cachedW;
		h = 14;
		Ui.round(ctx, x, y, w, h, Theme.hudBg());
		if (lw > 0) Ui.text(ctx, label, x + pad, y + 3, Theme.TEXT_DIM);
		Ui.text(ctx, cached, x + pad + lw, y + 3, Theme.TEXT);
	}
}
