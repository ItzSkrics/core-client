package dev.coreclient.feature;

import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

/**
 * Counts left/right clicks per second by sampling the mouse every frame while in-game.
 * Uses fixed ring buffers of timestamps, so nothing is allocated while you click.
 */
public final class CpsCounter {
	private CpsCounter() {}

	private static final int CAP = 64; // more than anyone can click in a second
	private static final long[] LEFT = new long[CAP], RIGHT = new long[CAP];
	private static int leftHead, leftSize, rightHead, rightSize;
	private static boolean leftDown, rightDown;

	public static void sample(MinecraftClient client) {
		long now = System.currentTimeMillis();
		if (client.currentScreen == null && client.player != null) {
			long h = client.getWindow().getHandle();
			boolean l = GLFW.glfwGetMouseButton(h, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
			boolean r = GLFW.glfwGetMouseButton(h, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
			if (l && !leftDown) { LEFT[(leftHead + leftSize) % CAP] = now; if (leftSize < CAP) leftSize++; else leftHead = (leftHead + 1) % CAP; }
			if (r && !rightDown) { RIGHT[(rightHead + rightSize) % CAP] = now; if (rightSize < CAP) rightSize++; else rightHead = (rightHead + 1) % CAP; }
			leftDown = l;
			rightDown = r;
		} else {
			leftDown = rightDown = false;
		}
		while (leftSize > 0 && now - LEFT[leftHead] > 1000) { leftHead = (leftHead + 1) % CAP; leftSize--; }
		while (rightSize > 0 && now - RIGHT[rightHead] > 1000) { rightHead = (rightHead + 1) % CAP; rightSize--; }
	}

	public static int left() { return leftSize; }
	public static int right() { return rightSize; }
}
