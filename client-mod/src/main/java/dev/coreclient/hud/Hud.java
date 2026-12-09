package dev.coreclient.hud;

import dev.coreclient.feature.CpsCounter;
import dev.coreclient.feature.Features;
import dev.coreclient.screen.HudEditorScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** Holds all HUD modules and draws them. */
public final class Hud {
	private Hud() {}

	private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");
	private static long lastFrame = System.nanoTime();

	public static final List<HudModule> MODULES = List.of(
			new TextModule("fps", "FPS", "FPS", 0.006f, 0.012f, c -> String.valueOf(c.getCurrentFps())),
			new TextModule("cps", "CPS", "CPS", 0.006f, 0.065f,
					c -> CpsCounter.left() + " | " + CpsCounter.right()),
			new TextModule("ping", "Ping", "PING", 0.006f, 0.118f, Hud::ping,
					c -> c.getNetworkHandler() != null && c.getCurrentServerEntry() != null),
			new TextModule("coords", "Coordinates", "XYZ", 0.006f, 0.171f, c -> c.player == null ? "0 64 0"
					: c.player.getBlockX() + " " + c.player.getBlockY() + " " + c.player.getBlockZ()),
			new TextModule("direction", "Direction", "DIR", 0.006f, 0.224f, c -> c.player == null ? "North"
					: capitalize(c.player.getHorizontalFacing().name())),
			new KeystrokesModule(),
			new ArmorModule(),
			new TextModule("server", "Server", "IP", 0.80f, 0.012f,
					c -> c.getCurrentServerEntry() == null ? "singleplayer" : c.getCurrentServerEntry().address,
					c -> c.getCurrentServerEntry() != null),
			new TextModule("clock", "Clock", "", 0.92f, 0.065f, c -> LocalTime.now().format(CLOCK)),
			new TextModule("sprint", "Sprint status", "", 0.40f, 0.94f, c -> "Sprinting (Toggled)",
					c -> Features.isSprintToggleActive())
	);

	public static void render(DrawContext ctx, boolean editor) {
		MinecraftClient client = MinecraftClient.getInstance();
		long now = System.nanoTime();
		float dt = Math.min(0.1f, (now - lastFrame) / 1_000_000_000f);
		lastFrame = now;

		if (!editor) {
			CpsCounter.sample(client);
			if (client.options.hudHidden || client.currentScreen instanceof HudEditorScreen) return;
		}
		int sw = ctx.getScaledWindowWidth();
		int sh = ctx.getScaledWindowHeight();
		for (HudModule m : MODULES) {
			if (!editor && !m.enabled()) continue;
			if (!m.visible(client, editor)) continue;
			m.layout(sw, sh);
			m.render(ctx, client, dt, editor);
			if (editor && !m.enabled()) {
				ctx.fill(m.x, m.y, m.x + m.w, m.y + m.h, 0xB0080A0F);
			}
		}
	}

	private static String ping(MinecraftClient c) {
		if (c.getNetworkHandler() == null || c.player == null) return "0 ms";
		PlayerListEntry e = c.getNetworkHandler().getPlayerListEntry(c.player.getUuid());
		return (e == null ? 0 : e.getLatency()) + " ms";
	}

	private static String capitalize(String s) {
		return s.isEmpty() ? s : s.charAt(0) + s.substring(1).toLowerCase();
	}
}
