package dev.coreclient.hud;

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
			cached = v == null ? "-" : v;
		}
		int pad = HudStyle.pad();
		w = pad * 2 + HudStyle.line(ctx, label, cached, 0, 0, false);
		h = HudStyle.lineHeight();
		HudStyle.panel(ctx, x, y, w, h);
		HudStyle.line(ctx, label, cached, x + pad, y + (h - 8) / 2, true);
	}
}
