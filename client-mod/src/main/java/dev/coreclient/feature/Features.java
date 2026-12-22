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

	private static boolean menuKeyWasDown;
	private static boolean sprintForced;

	/** The time you locked, or -1 when the server's time is used. */
	public static long lockedTime() {
		var c = CoreClient.CONFIG;
		return c.timeLockOn ? Math.floorMod(c.timeOfDay, 24000) : -1;
	}

	/** Minecraft time (0 = 6:00) as a clock, e.g. 6000 -> 12:00. */
	public static String clock(int ticks) {
		int minutes = (int) ((Math.floorMod(ticks, 24000) / 1000.0 + 6) * 60) % (24 * 60);
		return String.format("%02d:%02d", minutes / 60, minutes % 60);
	}

	private static boolean fullbrightKeyWas, editorKeyWas;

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
		boolean menuDown = Keys.isDown(Keys.MENU);
		if (inGame && menuDown && !menuKeyWasDown) {
			client.setScreen(new ClientSettingsScreen(null));
		}
		menuKeyWasDown = menuDown;

		// Zoom
		Zoom.tick(client, inGame);

		// Fullbright and HUD editor keys (unbound unless you set them)
		boolean fbDown = inGame && Keys.isDown(Keys.FULLBRIGHT);
		if (fbDown && !fullbrightKeyWas) {
			cfg.fullbright = !cfg.fullbright;
			cfg.save();
			if (client.player != null) {
				client.player.sendMessage(net.minecraft.text.Text.literal("Fullbright " + (cfg.fullbright ? "on" : "off")), true);
			}
		}
		fullbrightKeyWas = fbDown;
		boolean edDown = inGame && Keys.isDown(Keys.HUD_EDITOR);
		if (edDown && !editorKeyWas) client.setScreen(new dev.coreclient.screen.HudEditorScreen(null));
		editorKeyWas = edDown;

		// Freelook
		Freelook.tick(client, cfg.freelook && Keys.isDown(Keys.FREELOOK));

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

	/** Kept for older callers; zoom no longer changes your FOV setting, so there's nothing to undo. */
	public static void stopZoom(MinecraftClient client) {
	}
}
