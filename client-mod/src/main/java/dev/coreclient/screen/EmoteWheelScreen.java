package dev.coreclient.screen;

import dev.coreclient.emote.Emote;
import dev.coreclient.emote.Emotes;
import dev.coreclient.emote.Favorites;
import dev.coreclient.ui.Anim;
import dev.coreclient.ui.Theme;
import dev.coreclient.ui.Ui;
import dev.coreclient.ui.UiScreen;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/**
 * Radial emote wheel. Hold B, point at an emote, let go to play it. Letting go in the
 * middle cancels (or stops the emote you're doing). Clicking a slice works too.
 *
 * Page 1 is your favourites; the other pages hold every emote, 8 at a time.
 * Q / E, the arrow keys, 1-8 or the side arrows flip pages; F stars the hovered emote.
 */
public class EmoteWheelScreen extends UiScreen {
	private static final Identifier SEGMENT = Identifier.of("core-client", "textures/gui/wheel_segment.png");
	private static final Identifier CENTER = Identifier.of("core-client", "textures/gui/wheel_center.png");
	private static final Identifier ICONS = Identifier.of("core-client", "textures/gui/emote_icons.png");

	private static final int SLOTS = 8;
	private static final float R = 88f;          // outer radius (GUI px)
	private static final float R_IN = R * 0.39f; // inner radius of the ring
	private static final float ICON = 26f;
	private static final int ALL_PAGES = (Emote.ALL.size() + SLOTS - 1) / SLOTS;
	private static final int PAGES = 1 + ALL_PAGES;

	/** Remembered between openings, so the wheel opens where you left it. */
	private static int page;

	private final float[] hover = new float[SLOTS];
	private int selected = -1;
	private float pageTime = -1f;
	private int pageDir = 1;
	private float arrowHoverL, arrowHoverR;
	private String toast;
	private float toastTime = -10f;

	private final boolean[] keyWas = new boolean[GLFW.GLFW_KEY_LAST + 1];

	public EmoteWheelScreen() {
		super("Emotes", null);
		if (page >= PAGES) page = 0;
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

	private static List<Emote> items(int page) {
		if (page == 0) return Favorites.get();
		int from = (page - 1) * SLOTS;
		return Emote.ALL.subList(from, Math.min(Emote.ALL.size(), from + SLOTS));
	}

	private static String pageName(int page) {
		return page == 0 ? "\u2605 Favourites" : "All emotes  " + page + "/" + ALL_PAGES;
	}

	private int slotAt(double mx, double my) {
		double dx = mx - this.width / 2.0, dy = my - this.height / 2.0;
		double d2 = dx * dx + dy * dy;
		if (d2 < (R_IN * 0.75) * (R_IN * 0.75) || d2 > (R + 26) * (R + 26)) return -1;
		double deg = Math.toDegrees(Math.atan2(dy, dx)) + 90 + 22.5; // 0 = straight up
		deg = ((deg % 360) + 360) % 360;
		return (int) (deg / 45.0) % SLOTS;
	}

	private void setPage(int p) {
		p = ((p % PAGES) + PAGES) % PAGES;
		if (p == page) return;
		pageDir = (p > page) ? 1 : -1;
		if (page == PAGES - 1 && p == 0) pageDir = 1;
		if (page == 0 && p == PAGES - 1) pageDir = -1;
		page = p;
		pageTime = time;
	}

	private float arrowX(boolean right) {
		return this.width / 2f + (right ? 1 : -1) * (R + 30f);
	}

	@Override
	protected void drawContent(DrawContext ctx, int mouseX, int mouseY, float dt) {
		float open = openProgress();
		float scale = 0.86f + 0.14f * Anim.backOut(Math.min(1f, time / 0.22f));
		float cx = this.width / 2f, cy = this.height / 2f;
		int accent = Theme.accent();
		List<Emote> list = items(page);

		// page flip: slices swing in from the direction you went
		float flip = pageTime < 0 ? 1f : Anim.cubicOut(Math.min(1f, (time - pageTime) / 0.24f));
		float swing = (1f - flip) * 24f * pageDir;

		selected = slotAt(mouseX, mouseY);
		if (selected >= list.size()) selected = -1;

		ctx.getMatrices().pushMatrix();
		ctx.getMatrices().translate(cx, cy);
		ctx.getMatrices().scale(scale, scale);

		for (int i = 0; i < SLOTS; i++) {
			boolean filled = i < list.size();
			hover[i] = Ui.approach(hover[i], i == selected ? 1f : 0f, 18f, dt);
			float h = hover[i];
			// each slice fades in a touch after the previous one
			float a = open * Anim.cubicOut(Anim.seg(time, i * 0.018f, 0.18f));
			if (pageTime >= 0) a *= Anim.cubicOut(Anim.seg(time - pageTime, i * 0.012f, 0.16f));
			if (a <= 0.01f) continue;
			double ang = Math.toRadians(i * 45.0 + swing);
			float push = 5f * h; // hovered slice slides outward

			ctx.getMatrices().pushMatrix();
			ctx.getMatrices().rotate((float) ang);
			ctx.getMatrices().translate(0f, -push);
			ctx.getMatrices().scale(R * 2f / 256f, R * 2f / 256f);
			ctx.getMatrices().translate(-128f, -128f);
			int base = filled ? 0xE0121620 : 0x70121620;
			int color = Theme.mix(base, Theme.withAlpha(accent, 0xF0), h);
			ctx.drawTexture(RenderPipelines.GUI_TEXTURED, SEGMENT, 0, 0, 0, 0, 256, 256, 256, 256, Theme.fade(color, a));
			ctx.getMatrices().popMatrix();
			if (!filled) continue;

			// icon in the middle of the slice
			Emote e = list.get(i);
			float mid = (R + R_IN) / 2f + push;
			float ix = (float) Math.sin(ang) * mid, iy = (float) -Math.cos(ang) * mid;
			float is = ICON * (1f + 0.12f * h);
			ctx.getMatrices().pushMatrix();
			ctx.getMatrices().translate(ix - is / 2f, iy - is / 2f);
			ctx.getMatrices().scale(is / 64f, is / 64f);
			int iconColor = Theme.mix(0xFFD5DBE5, 0xFF0B0D12, h);
			ctx.drawTexture(RenderPipelines.GUI_TEXTURED, ICONS, 0, 0, e.ordinal() * 64, 0, 64, 64, Emote.ALL.size() * 64, 64, Theme.fade(iconColor, a));
			ctx.getMatrices().popMatrix();

			// little star on favourites when browsing the full list
			if (page > 0 && Favorites.has(e)) {
				float sr = R - 11f + push;
				int sx = Math.round((float) Math.sin(ang) * sr), sy = Math.round((float) -Math.cos(ang) * sr);
				Ui.scaled(ctx, "\u2605", sx - 3, sy - 4, 0.75f, Theme.fade(h > 0.5f ? 0xFF0B0D12 : accent, a), false);
			}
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
		if (selected >= 0) {
			Emote e = list.get(selected);
			title = e.title;
			hint = e.loop ? "loops" : "release";
		} else if (Emotes.isPlayingLocal()) {
			title = "Stop";
			hint = "release";
		} else if (page == 0 && list.isEmpty()) {
			title = "No favourites";
			hint = "E: all emotes";
		} else {
			title = "Emotes";
			hint = "point + release";
		}
		if (Ui.width(title) > cr * 2f - 6f) {
			Ui.scaled(ctx, title, (int) (cx - Ui.width(title) * 0.4f), (int) cy - 6, 0.8f, Theme.fade(selected >= 0 ? accent : Theme.TEXT, open), false);
		} else {
			Ui.centered(ctx, title, (int) cx, (int) cy - 7, Theme.fade(selected >= 0 ? accent : Theme.TEXT, open));
		}
		Ui.scaled(ctx, hint, (int) (cx - Ui.width(hint) * 0.35f), (int) cy + 5, 0.7f, Theme.fade(0xFF6B7385, open), false);

		// page name above, dots below
		String name = pageName(page);
		int topY = (int) (cy - R * scale - 22);
		Ui.centered(ctx, name, (int) cx, topY, Theme.fade(page == 0 ? accent : Theme.TEXT, open));
		int dotsY = (int) (cy + R * scale + 14);
		int dw = 5, gap = 4, total = PAGES * dw + (PAGES - 1) * gap;
		for (int i = 0; i < PAGES; i++) {
			int x = (int) cx - total / 2 + i * (dw + gap);
			boolean on = i == page;
			Ui.round(ctx, x, dotsY, dw, dw, Theme.fade(on ? accent : 0x40FFFFFF, open));
		}
		String keys = "Q / E  pages     F  favourite     right-click  close";
		Ui.scaled(ctx, keys, (int) (cx - Ui.width(keys) * 0.35f), dotsY + 12, 0.7f, Theme.fade(0xFF5C6475, open), false);

		// side arrows
		arrowHoverL = Ui.approach(arrowHoverL, overArrow(mouseX, mouseY, false) ? 1f : 0f, 18f, dt);
		arrowHoverR = Ui.approach(arrowHoverR, overArrow(mouseX, mouseY, true) ? 1f : 0f, 18f, dt);
		drawArrow(ctx, false, arrowHoverL, open, accent);
		drawArrow(ctx, true, arrowHoverR, open, accent);

		// toast (favourites full / added)
		float tt = time - toastTime;
		if (toast != null && tt < 1.6f) {
			float ta = Math.min(1f, tt / 0.12f) * Math.min(1f, (1.6f - tt) / 0.3f) * open;
			int tw = Ui.width(toast) + 16;
			int ty = topY - 20;
			Ui.round(ctx, (int) cx - tw / 2, ty, tw, 15, Theme.fade(0xF0121620, ta));
			Ui.centered(ctx, toast, (int) cx, ty + 4, Theme.fade(Theme.TEXT, ta));
		}
	}

	private boolean overArrow(int mx, int my, boolean right) {
		float ax = arrowX(right), ay = this.height / 2f;
		return Math.abs(mx - ax) < 12 && Math.abs(my - ay) < 16;
	}

	private void drawArrow(DrawContext ctx, boolean right, float h, float open, int accent) {
		int ax = Math.round(arrowX(right)), ay = this.height / 2;
		Ui.round(ctx, ax - 10, ay - 12, 20, 24, Theme.fade(Theme.mix(0x80121620, Theme.withAlpha(accent, 0xE0), h), open));
		String s = right ? "\u203A" : "\u2039";
		Ui.centered(ctx, s, ax + (right ? 1 : 0), ay - 4, Theme.fade(Theme.mix(0xFFD5DBE5, 0xFF0B0D12, h), open));
	}

	private boolean pressed(long win, int key) {
		boolean down = GLFW.glfwGetKey(win, key) == GLFW.GLFW_PRESS;
		boolean was = keyWas[key];
		keyWas[key] = down;
		return down && !was;
	}

	@Override
	protected void onMouse(int mouseX, int mouseY, boolean leftDown, boolean leftPressed, boolean rightPressed) {
		long h = this.client.getWindow().getHandle();

		if (pressed(h, GLFW.GLFW_KEY_E) | pressed(h, GLFW.GLFW_KEY_RIGHT)) setPage(page + 1);
		if (pressed(h, GLFW.GLFW_KEY_Q) | pressed(h, GLFW.GLFW_KEY_LEFT)) setPage(page - 1);
		for (int i = 0; i < Math.min(PAGES, 9); i++) {
			if (pressed(h, GLFW.GLFW_KEY_1 + i)) setPage(i);
		}
		if (pressed(h, GLFW.GLFW_KEY_F) && selected >= 0) {
			Emote e = items(page).get(selected);
			boolean had = Favorites.has(e);
			if (Favorites.toggle(e)) showToast(had ? "Removed from favourites" : "Added to favourites");
			else showToast("Favourites are full (" + Favorites.MAX + ")");
		}

		boolean keyHeld = dev.coreclient.feature.Keys.isDown(dev.coreclient.feature.Keys.EMOTES);
		if (rightPressed) { close(); return; }
		if (leftPressed) {
			if (overArrow(mouseX, mouseY, false)) { setPage(page - 1); return; }
			if (overArrow(mouseX, mouseY, true)) { setPage(page + 1); return; }
			choose();
			return;
		}
		if (!keyHeld && time > 0.05f && !openedWithClick) choose();
	}

	/** Once you've clicked an arrow or flipped a page with B released, the wheel stays open until you pick. */
	private boolean openedWithClick;

	private void showToast(String s) {
		toast = s;
		toastTime = time;
	}

	@Override
	protected void init() {
		super.init();
		// if B isn't held when we open (opened from somewhere else), wait for a click instead of a release
		long h = this.client.getWindow().getHandle();
		openedWithClick = !dev.coreclient.feature.Keys.isDown(dev.coreclient.feature.Keys.EMOTES);
		// keys already held when the wheel opens don't count as presses
		int[] watch = {GLFW.GLFW_KEY_E, GLFW.GLFW_KEY_Q, GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_F};
		for (int k : watch) keyWas[k] = GLFW.glfwGetKey(h, k) == GLFW.GLFW_PRESS;
		for (int i = 0; i < 9; i++) keyWas[GLFW.GLFW_KEY_1 + i] = GLFW.glfwGetKey(h, GLFW.GLFW_KEY_1 + i) == GLFW.GLFW_PRESS;
	}

	private void choose() {
		List<Emote> list = items(page);
		if (selected >= 0 && selected < list.size()) {
			Emote e = list.get(selected);
			close();
			Emotes.play(e);
		} else {
			if (Emotes.isPlayingLocal()) Emotes.stopLocal();
			close();
		}
	}
}
