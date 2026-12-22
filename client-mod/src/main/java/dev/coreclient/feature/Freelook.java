package dev.coreclient.feature;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;

/** Hold Left Alt to look around your player without turning (camera only). */
public final class Freelook {
	private Freelook() {}

	public static boolean active;
	public static float yaw, pitch;
	private static Perspective saved;

	private static boolean keyWas, toggled;

	static void tick(MinecraftClient c, boolean keyHeld) {
		boolean can = c.player != null && c.currentScreen == null;
		boolean keyDown = keyHeld;
		if (dev.coreclient.CoreClient.CONFIG.freelookToggle) {
			if (keyHeld && !keyWas && can) toggled = !toggled;
			if (c.player == null) toggled = false;
			keyDown = toggled;
		} else {
			toggled = false;
		}
		keyWas = keyHeld;
		if (keyDown && can && !active) {
			active = true;
			saved = c.options.getPerspective();
			yaw = c.player.getYaw();
			pitch = c.player.getPitch();
			if (saved.isFirstPerson()) {
				c.options.setPerspective(Perspective.THIRD_PERSON_BACK);
			} else if (saved.isFrontView()) {
				yaw += 180f;
				pitch = -pitch;
			}
		} else if (active && (!keyDown || c.player == null)) {
			active = false;
			if (saved != null) c.options.setPerspective(saved);
		}
	}

	/** Mouse movement while active: turn the camera instead of the player. */
	public static void turn(double dx, double dy) {
		yaw += (float) dx * 0.15f;
		pitch = Math.max(-90f, Math.min(90f, pitch + (float) dy * 0.15f));
	}
}
