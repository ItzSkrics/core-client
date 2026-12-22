package dev.coreclient.screen;

import dev.coreclient.emote.Emote;
import dev.coreclient.emote.Emotes;
import dev.coreclient.ui.Anim;
import dev.coreclient.ui.Theme;
import dev.coreclient.ui.Ui;
import dev.coreclient.ui.UiScreen;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

/**
 * Radial emote wheel. Hold B, point at an emote, let go to play it. Letting go in the
 * middle cancels (or stops the emote you're doing). Clicking a slice works too.
 */
public class EmoteWheelScreen extends UiScreen {
	private static final Identifier SEGMENT = Identifier.of("core-client", "textures/gui/wheel_segment.png");
	private static final Identifier CENTER = Identifier.of("core-client", "textures/gui/wheel_center.png");
	private static final Identifier ICONS = Identifier.of("core-client", "textures/gui/emote_icons.png");

	private static final int SLOTS = 8;
	private static final float R = 88f;          // outer radius (GUI px)
	private static final float R_IN = R * 0.39f; // inner radius of the ring
	private static final float ICON = 26f;

	private final float[] hover = new float[SLOTS];
	private int selected = -1;
	private boolean centerHover;

	public EmoteWheelScreen() {
		super("Emotes", null);
	}

	@Override
	protected void build() {}

	@Override
	public boolean shouldPause() {
		return false;
	}

	@Override
	public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
		float p = openProgress();
		ctx.fill(0, 0, this.width, this.height, Theme.fade(0x8C05070B, p));
	}

	private int slotAt(double mx, double my) {
		double dx = mx - this.width / 2.0, dy = my - this.height / 2.0;
		if (dx * dx + dy * dy < (R_IN * 0.75) * (R_IN * 0.75)) return -1;
		double deg = Math.toDegrees(Math.atan2(dy, dx)) + 90 + 22.5; // 0 = straight up
		deg = ((deg % 360) + 360) % 360;
		return (int) (deg / 45.0) % SLOTS;
	}

	@Override
	protected void drawContent(DrawContext ctx, int mouseX, int mouseY, float dt) {
		float open = openProgress();
		float scale = 0.86f + 0.14f * Anim.backOut(Math.min(1f, time / 0.22f));
		float cx = this.width / 2f, cy = this.height / 2f;
		int accent = Theme.accent();

		selected = slotAt(mouseX, mouseY);
		centerHover = selected < 0;

		ctx.getMatrices().pushMatrix();
		ctx.getMatrices().translate(cx, cy);
		ctx.getMatrices().scale(scale, scale);

		for (int i = 0; i < SLOTS; i++) {
			hover[i] = Ui.approach(hover[i], i == selected ? 1f : 0f, 18f, dt);
			float h = hover[i];
			// each slice fades in a touch after the previous one
			float a = open * Anim.cubicOut(Anim.seg(time, i * 0.018f, 0.18f));
			if (a <= 0.01f) continue;
			double ang = Math.toRadians(i * 45.0);
			float push = 5f * h; // hovered slice slides outward

			ctx.getMatrices().pushMatrix();
			ctx.getMatrices().rotate((float) ang);
			ctx.getMatrices().translate(0f, -push);
			ctx.getMatrices().scale(R * 2f / 256f, R * 2f / 256f);
			ctx.getMatrices().translate(-128f, -128f);
			int color = Theme.mix(0xE0121620, Theme.withAlpha(accent, 0xF0), h);
			ctx.drawTexture(RenderPipelines.GUI_TEXTURED, SEGMENT, 0, 0, 0, 0, 256, 256, 256, 256, Theme.fade(color, a));
			ctx.getMatrices().popMatrix();

			// icon in the middle of the slice
			float mid = (R + R_IN) / 2f + push;
			float ix = (float) Math.sin(ang) * mid, iy = (float) -Math.cos(ang) * mid;
			float is = ICON * (1f + 0.12f * h);
			ctx.getMatrices().pushMatrix();
			ctx.getMatrices().translate(ix - is / 2f, iy - is / 2f);
			ctx.getMatrices().scale(is / 64f, is / 64f);
			int iconColor = Theme.mix(0xFFD5DBE5, 0xFF0B0D12, h);
			ctx.drawTexture(RenderPipelines.GUI_TEXTURED, ICONS, 0, 0, i * 64, 0, 64, 64, SLOTS * 64, 64, Theme.fade(iconColor, a));
			ctx.getMatrices().popMatrix();
		}

		// centre disc with the selected emote's name
		float cr = R_IN - 5f;
		ctx.getMatrices().pushMatrix();
		ctx.getMatrices().translate(-cr, -cr);
		ctx.getMatrices().scale(cr * 2f / 128f, cr * 2f / 128f);
		ctx.drawTexture(RenderPipelines.GUI_TEXTURED, CENTER, 0, 0, 0, 0, 128, 128, 128, 128, Theme.fade(0xF00B0D12, open));
		ctx.getMatrices().popMatrix();
		ctx.getMatrices().popMatrix();

		String title, hint;
		if (selected >= 0 && selected < Emote.ALL.size()) {
			Emote e = Emote.ALL.get(selected);
			title = e.title;
			hint = e.loop ? "loops" : "release";
		} else if (Emotes.isPlayingLocal()) {
			title = "Stop";
			hint = "release";
		} else {
			title = "Emotes";
			hint = "point + release";
		}
		Ui.centered(ctx, title, (int) cx, (int) cy - 7, Theme.fade(selected >= 0 ? accent : Theme.TEXT, open));
		Ui.scaled(ctx, hint, (int) (cx - Ui.width(hint) * 0.35f), (int) cy + 5, 0.7f, Theme.fade(0xFF6B7385, open), false);
	}

	@Override
	protected void onMouse(int mouseX, int mouseY, boolean leftDown, boolean leftPressed, boolean rightPressed) {
		long h = this.client.getWindow().getHandle();
		boolean keyHeld = GLFW.glfwGetKey(h, GLFW.GLFW_KEY_B) == GLFW.GLFW_PRESS;
		if (rightPressed) { close(); return; }
		if (leftPressed || (!keyHeld && time > 0.05f)) choose();
	}

	private void choose() {
		if (selected >= 0 && selected < Emote.ALL.size()) {
			Emote e = Emote.ALL.get(selected);
			close();
			Emotes.play(e);
		} else {
			if (Emotes.isPlayingLocal()) Emotes.stopLocal();
			close();
		}
	}
}
