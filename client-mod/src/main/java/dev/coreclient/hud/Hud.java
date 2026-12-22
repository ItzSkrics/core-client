package dev.coreclient.hud;

import dev.coreclient.feature.Combat;
import dev.coreclient.feature.CpsCounter;
import net.minecraft.item.Items;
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
			new TextModule("fps", "FPS", "FPS", 0.008f, 0.015f, c -> String.valueOf(c.getCurrentFps())),
			new TextModule("cps", "CPS", "CPS", 0.008f, 0.074f,
					c -> CpsCounter.left() + " | " + CpsCounter.right()),
			new TextModule("ping", "Ping", "PING", 0.008f, 0.133f, Hud::ping,
					c -> c.getNetworkHandler() != null && c.getCurrentServerEntry() != null),
			new TextModule("coords", "Coordinates", "XYZ", 0.008f, 0.192f, c -> c.player == null ? "0 64 0"
					: c.player.getBlockX() + " " + c.player.getBlockY() + " " + c.player.getBlockZ()),
			new TextModule("direction", "Direction", "DIR", 0.008f, 0.251f, c -> c.player == null ? "North"
					: capitalize(c.player.getHorizontalFacing().name())),
			new KeystrokesModule(),
			new ArmorModule(),
			new TextModule("server", "Server", "IP", 0.80f, 0.012f,
					c -> c.getCurrentServerEntry() == null ? "singleplayer" : c.getCurrentServerEntry().address,
					c -> c.getCurrentServerEntry() != null),
			new TextModule("clock", "Clock", "", 0.92f, 0.065f, c -> LocalTime.now().format(CLOCK)),
			new TextModule("sprint", "Sprint status", "", 0.40f, 0.94f, c -> "Sprinting (Toggled)",
					c -> Features.isSprintToggleActive()),
			new TextModule("reach", "Reach", "REACH", 0.008f, 0.31f, c -> Combat.reachText()),
			new TextModule("combo", "Combo", "COMBO", 0.008f, 0.369f, c -> String.valueOf(Combat.combo())),
			new TextModule("speed", "Speed", "BPS", 0.008f, 0.428f, c -> String.format("%.1f", Features.speed())),
			new TextModule("totems", "Totems", "TOTEMS", 0.008f, 0.487f, Hud::totemText,
					c -> totems(c) > 0),
			new TextModule("memory", "Memory", "MEM", 0.80f, 0.118f, Hud::memory),
			new TextModule("biome", "Biome", "", 0.008f, 0.546f, Hud::biome),
			new TextModule("day", "Day counter", "DAY", 0.008f, 0.605f,
					c -> c.world == null ? "1" : String.valueOf(c.world.getTimeOfDay() / 24000L + 1)),
			new EffectsModule(),
			new TargetModule()
	);

	private static int totems(MinecraftClient c) {
		if (c.player == null) return 0;
		var inv = c.player.getInventory();
		int n = 0;
		for (int i = 0; i < inv.size(); i++) {
			var st = inv.getStack(i);
			if (st.isOf(Items.TOTEM_OF_UNDYING)) n += st.getCount();
		}
		return n;
	}

	private static String totemText(MinecraftClient c) {
		return String.valueOf(totems(c));
	}

	private static String memory(MinecraftClient c) {
		Runtime r = Runtime.getRuntime();
		long used = (r.totalMemory() - r.freeMemory()) >> 20, max = r.maxMemory() >> 20;
		return (used * 100 / Math.max(1, max)) + "%  " + used + "/" + max + " MB";
	}

	private static String biome(MinecraftClient c) {
		if (c.world == null || c.player == null) return "Plains";
		return c.world.getBiome(c.player.getBlockPos()).getKey()
				.map(k -> words(k.getValue().getPath())).orElse("?");
	}

	private static String words(String id) {
		StringBuilder b = new StringBuilder();
		for (String w : id.split("_")) {
			if (w.isEmpty()) continue;
			if (b.length() > 0) b.append(' ');
			b.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
		}
		return b.toString();
	}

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
			// scale each element around its own top-left corner; bounds are kept scaled for the editor
			float sc = Math.max(0.5f, Math.min(2f, dev.coreclient.CoreClient.CONFIG.hudScale));
			int ox = m.x, oy = m.y;
			ctx.getMatrices().pushMatrix();
			ctx.getMatrices().translate(ox, oy);
			ctx.getMatrices().scale(sc, sc);
			ctx.getMatrices().translate(-ox, -oy);
			m.render(ctx, client, dt, editor);
			ctx.getMatrices().popMatrix();
			m.w = Math.round(m.w * sc);
			m.h = Math.round(m.h * sc);
			if (editor && !m.enabled()) {
				ctx.fill(m.x, m.y, m.x + m.w, m.y + m.h, 0xB0080A0F);
			}
		}
	}

	private static String ping(MinecraftClient c) {
		if (c.getNetworkHandler() == null || c.player == null) return "0";
		PlayerListEntry e = c.getNetworkHandler().getPlayerListEntry(c.player.getUuid());
		return String.valueOf(e == null ? 0 : e.getLatency());
	}

	private static String capitalize(String s) {
		return s.isEmpty() ? s : s.charAt(0) + s.substring(1).toLowerCase();
	}
}
