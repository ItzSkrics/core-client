package dev.coreclient.feature;

import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

/**
 * Core's keybinds. They're normal Minecraft keybinds (they show up under "Core Client" in
 * Options > Controls too), and can be changed from the Core menu.
 */
public final class Keys {
	private Keys() {}

	private static final KeyBinding.Category CATEGORY = KeyBinding.Category.create(Identifier.of("core-client", "main"));

	public static KeyBinding MENU, ZOOM, FREELOOK, EMOTES, FULLBRIGHT, HUD_EDITOR;

	public static void init() {
		MENU = reg("menu", GLFW.GLFW_KEY_RIGHT_SHIFT);
		ZOOM = reg("zoom", GLFW.GLFW_KEY_C);
		FREELOOK = reg("freelook", GLFW.GLFW_KEY_LEFT_ALT);
		EMOTES = reg("emotes", GLFW.GLFW_KEY_B);
		FULLBRIGHT = reg("fullbright", GLFW.GLFW_KEY_UNKNOWN);
		HUD_EDITOR = reg("hud_editor", GLFW.GLFW_KEY_UNKNOWN);
	}

	private static KeyBinding reg(String id, int code) {
		return KeyBindingHelper.registerKeyBinding(new KeyBinding("key.core-client." + id, code, CATEGORY));
	}

	/** Whether the key is held right now. Polled directly, so it also works while a Core screen is open. */
	public static boolean isDown(KeyBinding k) {
		if (k == null) return false;
		InputUtil.Key key = KeyBindingHelper.getBoundKeyOf(k);
		int code = key.getCode();
		if (code < 0 || key.equals(InputUtil.UNKNOWN_KEY)) return false;
		long h = MinecraftClient.getInstance().getWindow().getHandle();
		if (key.getCategory() == InputUtil.Type.MOUSE) return GLFW.glfwGetMouseButton(h, code) == GLFW.GLFW_PRESS;
		if (key.getCategory() == InputUtil.Type.KEYSYM) return GLFW.glfwGetKey(h, code) == GLFW.GLFW_PRESS;
		return false;
	}

	public static String name(KeyBinding k) {
		return k.isUnbound() ? "None" : k.getBoundKeyLocalizedText().getString();
	}

	/** Rebind and save to options.txt, the same way the vanilla Controls screen does. */
	public static void set(KeyBinding k, InputUtil.Key key) {
		MinecraftClient c = MinecraftClient.getInstance();
		k.setBoundKey(key);
		KeyBinding.updateKeysByCode();
		c.options.write();
	}
}
