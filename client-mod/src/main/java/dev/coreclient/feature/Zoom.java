package dev.coreclient.feature;

import dev.coreclient.CoreClient;
import dev.coreclient.config.CoreConfig;
import net.minecraft.client.MinecraftClient;

/**
 * Zoom: hold (or toggle) the zoom key. Scales the camera's field of view without touching your
 * FOV setting, glides in and out, and the mouse wheel changes how far you're zoomed.
 */
public final class Zoom {
	private Zoom() {}

	private static boolean active, keyWas, toggled, savedSmooth;
	private static float level;           // how many times closer, while zoomed
	private static float shown = 1f;      // current FOV multiplier (animated)
	private static long lastFrame;

	static void tick(MinecraftClient client, boolean inGame) {
		CoreConfig cfg = CoreClient.CONFIG;
		boolean down = cfg.zoom && inGame && Keys.isDown(Keys.ZOOM);
		if (cfg.zoomToggle) {
			if (down && !keyWas) toggled = !toggled;
			if (!cfg.zoom || client.player == null) toggled = false;
		}
		keyWas = down;
		boolean want = cfg.zoomToggle ? toggled && inGame : down;

		if (want && !active) {
			active = true;
			level = cfg.zoomLevel;
			savedSmooth = client.options.smoothCameraEnabled;
			if (cfg.zoomSmoothCamera) client.options.smoothCameraEnabled = true;
		} else if (!want && active) {
			active = false;
			client.options.smoothCameraEnabled = savedSmooth;
		}
	}

	/** Mouse wheel while zoomed: closer or further. Returns true to stop the hotbar scrolling. */
	public static boolean scroll(double amount) {
		if (!active || !CoreClient.CONFIG.zoomScroll || amount == 0) return false;
		level = Math.max(1.5f, Math.min(50f, level * (amount > 0 ? 1.25f : 0.8f)));
		return true;
	}

	/** FOV multiplier for this frame (1 = no zoom). */
	public static float factor() {
		float target = active ? 1f / level : 1f;
		long now = System.nanoTime();
		float dt = lastFrame == 0 ? 1f : Math.min(0.1f, (now - lastFrame) / 1e9f);
		lastFrame = now;
		if (!CoreClient.CONFIG.zoomAnimate) {
			shown = target;
		} else {
			// exponential glide: quick but smooth
			shown += (target - shown) * (1f - (float) Math.exp(-dt * 14f));
			if (Math.abs(shown - target) < 0.0005f) shown = target;
		}
		return shown;
	}

	public static boolean active() {
		return active;
	}
}
