package dev.coreclient.feature;

import dev.coreclient.CoreClient;
import dev.coreclient.screen.ClientSettingsScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.GameOptions;
import org.lwjgl.glfw.GLFW;

/** Per-tick features: toggle sprint, zoom (hold C) and the Right Shift menu key. */
public final class Features {
	private Features() {}

	private static boolean zooming;
	private static int savedFov;
	private static boolean savedSmooth;
	private static boolean menuKeyWasDown;
	private static boolean sprintForced;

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
