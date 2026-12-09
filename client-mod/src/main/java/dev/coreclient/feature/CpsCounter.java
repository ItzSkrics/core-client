package dev.coreclient.feature;

import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;

/** Counts left/right clicks per second by sampling the mouse every frame while in-game. */
public final class CpsCounter {
	private CpsCounter() {}

	private static final ArrayDeque<Long> LEFT = new ArrayDeque<>();
	private static final ArrayDeque<Long> RIGHT = new ArrayDeque<>();
	private static boolean leftDown, rightDown;

	public static void sample(MinecraftClient client) {
		long now = System.currentTimeMillis();
		if (client.currentScreen == null && client.player != null) {
			long h = client.getWindow().getHandle();
			boolean l = GLFW.glfwGetMouseButton(h, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
			boolean r = GLFW.glfwGetMouseButton(h, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
			if (l && !leftDown) LEFT.addLast(now);
			if (r && !rightDown) RIGHT.addLast(now);
			leftDown = l;
			rightDown = r;
		} else {
			leftDown = rightDown = false;
		}
		while (!LEFT.isEmpty() && now - LEFT.peekFirst() > 1000) LEFT.pollFirst();
		while (!RIGHT.isEmpty() && now - RIGHT.peekFirst() > 1000) RIGHT.pollFirst();
	}

	public static int left() { return LEFT.size(); }
	public static int right() { return RIGHT.size(); }
}
