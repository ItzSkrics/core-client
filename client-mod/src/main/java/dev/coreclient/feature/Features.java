package dev.coreclient.feature;

import dev.coreclient.CoreClient;
import dev.coreclient.screen.ClientSettingsScreen;
import net.minecraft.client.MinecraftClient;
import dev.coreclient.mixin.SimpleOptionAccessor;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.SimpleOption;
import net.minecraft.client.world.ClientWorld;
import org.lwjgl.glfw.GLFW;

/** Per-tick features: menu key, zoom, toggle sprint, freelook, fullbright, weather, time and grading. */
public final class Features {
	private Features() {}

	private static boolean zooming;
	private static int savedFov;
	private static boolean savedSmooth;
	private static boolean menuKeyWasDown;
	private static boolean sprintForced;

	/** Time of day for each Time changer setting (off, day, sunset, night, sunrise). */
	public static final String[] TIMES = {"Off", "Day", "Sunset", "Night", "Sunrise"};
	private static final long[] TIME_VALUES = {-1, 6000, 12500, 18000, 23200};

	/** The time you locked, or -1 when the server's time is used. */
	public static long lockedTime() {
		int i = CoreClient.CONFIG.timeLock;
		return i > 0 && i < TIME_VALUES.length ? TIME_VALUES[i] : -1;
	}

	private static double lastX, lastZ;
	private static float speed;

	/** Horizontal speed in blocks per second, smoothed. */
	public static float speed() {
		return speed;
	}

	public static boolean isSprintToggleActive() {
		return sprintForced;
	}

	public static void tick(MinecraftClient client) {
		var cfg = CoreClient.CONFIG;
		GameOptions o = client.options;
		long h = client.getWindow().getHandle();
		boolean inGame = client.player != null && client.currentScreen == null;

		// Right Shift opens Core settings
		boolean menuDown = GLFW.glfwGetKey(h, GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
		if (inGame && menuDown && !menuKeyWasDown) {
			client.setScreen(new ClientSettingsScreen(null));
		}
		menuKeyWasDown = menuDown;

		// Zoom: hold C
		boolean wantZoom = cfg.zoom && inGame && GLFW.glfwGetKey(h, GLFW.GLFW_KEY_C) == GLFW.GLFW_PRESS;
		if (wantZoom && !zooming) {
			savedFov = o.getFov().getValue();
			savedSmooth = o.smoothCameraEnabled;
			o.getFov().setValue(30);
			o.smoothCameraEnabled = true;
			zooming = true;
		} else if (!wantZoom && zooming) {
			stopZoom(client);
		}

		// Freelook: hold Left Alt
		Freelook.tick(client, cfg.freelook && GLFW.glfwGetKey(h, GLFW.GLFW_KEY_LEFT_ALT) == GLFW.GLFW_PRESS);

		// Fullbright: push brightness past the slider's max; put it back when turned off
		SimpleOption<Double> gamma = o.getGamma();
		SimpleOptionAccessor raw = (SimpleOptionAccessor) (Object) gamma;
		if (cfg.fullbright) {
			if (gamma.getValue() <= 1.0) {
				cfg.savedGamma = gamma.getValue();
				raw.core$setRaw(15.0);
			}
		} else if (gamma.getValue() > 1.0) {
			raw.core$setRaw(Math.max(0.0, Math.min(1.0, cfg.savedGamma)));
		}

		ClientWorld world = client.world;
		if (world != null) {
			// Clear weather (only for you)
			if (cfg.clearWeather) {
				world.setRainGradient(0f);
				world.setThunderGradient(0f);
			}
			// Time changer (only for you)
			long t = lockedTime();
			if (t >= 0 && world.getLevelProperties() instanceof ClientWorld.Properties props) {
				props.setTimeOfDay(t);
			}
		}

		// Speed (blocks per second, horizontal)
		if (client.player != null) {
			double dx = client.player.getX() - lastX, dz = client.player.getZ() - lastZ;
			lastX = client.player.getX();
			lastZ = client.player.getZ();
			float now = (float) Math.sqrt(dx * dx + dz * dz) * 20f;
			speed = now > 100f ? speed : speed + (now - speed) * 0.35f; // ignore teleports
		}

		Combat.tick(client);
		Grading.tick(client);

		// Toggle sprint: keep sprint held while walking forward
		boolean vanillaToggle = o.getSprintToggled().getValue();
		if (cfg.toggleSprint && !vanillaToggle && client.player != null) {
			boolean shouldSprint = o.forwardKey.isPressed() && !client.player.isSneaking() && !client.player.isUsingItem();
			if (shouldSprint) {
				o.sprintKey.setPressed(true);
				sprintForced = true;
			} else if (sprintForced) {
				o.sprintKey.setPressed(false);
				sprintForced = false;
			}
		} else if (sprintForced) {
			o.sprintKey.setPressed(false);
			sprintForced = false;
		}
	}

	public static void stopZoom(MinecraftClient client) {
		if (!zooming) return;
		client.options.getFov().setValue(savedFov);
		client.options.smoothCameraEnabled = savedSmooth;
		zooming = false;
	}
}
