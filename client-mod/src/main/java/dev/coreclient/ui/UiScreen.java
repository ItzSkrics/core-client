package dev.coreclient.ui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * Base for all Core screens. Buttons are drawn and clicked here by polling the mouse,
 * so nothing depends on vanilla widget or input method signatures.
 */
public abstract class UiScreen extends Screen {
	protected final Screen parent;
	protected final List<UiButton> buttons = new ArrayList<>();
	protected boolean leftWasDown = true;
	protected boolean rightWasDown = true;
	private long lastFrame = System.nanoTime();
	protected float time; // seconds since opened

	protected UiScreen(String title, Screen parent) {
		super(Text.literal(title));
		this.parent = parent;
	}

	@Override
	protected void init() {
		buttons.clear();
		long h = this.client.getWindow().getHandle();
		leftWasDown = GLFW.glfwGetMouseButton(h, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
		rightWasDown = GLFW.glfwGetMouseButton(h, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
		build();
	}

	/** Add buttons here. Called on open and on every resize. */
	protected abstract void build();

	protected UiButton add(UiButton b) {
		buttons.add(b);
		return b;
	}

	protected float frameDelta() {
		long now = System.nanoTime();
		float dt = Math.min(0.1f, (now - lastFrame) / 1_000_000_000f);
		lastFrame = now;
		time += dt;
		return dt;
	}

	@Override
	public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
		if (this.client != null && this.client.world != null) {
			ctx.fill(0, 0, this.width, this.height, 0xB0080A0F);
		} else if (dev.coreclient.CoreClient.CONFIG.menuStyle == 0
				&& LiquidShader.draw(ctx, this.width, this.height, mouseX, mouseY, 1f)) {
			ctx.fill(0, 0, this.width, this.height, 0x90080A0F); // keep panels readable on top of the metal
		} else {
			ctx.fillGradient(0, 0, this.width, this.height, Theme.BG_TOP, Theme.BG_BOTTOM);
		}
	}

	@Override
	public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
		super.render(ctx, mouseX, mouseY, delta);
		float dt = frameDelta();
		animate(time);
		drawContent(ctx, mouseX, mouseY, dt);
		for (UiButton b : buttons) b.render(ctx, mouseX, mouseY, dt);

		long h = this.client.getWindow().getHandle();
		boolean left = GLFW.glfwGetMouseButton(h, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
		boolean right = GLFW.glfwGetMouseButton(h, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
		boolean leftPressed = left && !leftWasDown;
		boolean rightPressed = right && !rightWasDown;
		leftWasDown = left;
		rightWasDown = right;

		onMouse(mouseX, mouseY, left, leftPressed, rightPressed);
		if (leftPressed && this.client.currentScreen == this) {
			for (UiButton b : new ArrayList<>(buttons)) {
				if (b.isOver(mouseX, mouseY)) {
					if (b.overSettings(mouseX, mouseY)) b.openSettings();
					else b.click();
					break;
				}
			}
		}
	}

	/** Opacity of the whole screen during its quick open fade. */
	protected float openProgress() {
		return Anim.cubicOut(time / 0.22f);
	}

	/** Set button alpha/slide for enter animations. Default: quick fade up. */
	protected void animate(float t) {
		float p = openProgress();
		for (UiButton b : buttons) {
			b.alpha = p;
			b.slideY = (1f - p) * 6f;
		}
	}

	/** Draw everything except buttons. */
	protected void drawContent(DrawContext ctx, int mouseX, int mouseY, float dt) {}

	/** Extra mouse handling (dragging etc.). */
	protected void onMouse(int mouseX, int mouseY, boolean leftDown, boolean leftPressed, boolean rightPressed) {}

	@Override
	public void close() {
		this.client.setScreen(parent);
	}
}
