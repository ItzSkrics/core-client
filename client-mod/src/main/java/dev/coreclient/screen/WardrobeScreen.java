package dev.coreclient.screen;

import dev.coreclient.cosmetic.Cosmetic;
import dev.coreclient.cosmetic.Cosmetics;
import dev.coreclient.cosmetic.Palette;
import dev.coreclient.emote.Emote;
import dev.coreclient.emote.Emotes;
import dev.coreclient.emote.Favorites;
import dev.coreclient.ui.Anim;
import dev.coreclient.ui.Theme;
import dev.coreclient.ui.Ui;
import dev.coreclient.ui.UiButton;
import dev.coreclient.ui.UiScreen;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.util.Identifier;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Wardrobe, like Essential's: a big preview of you on the left that you can drag to spin,
 * tabs and cards on the right. Hovering a card shows it on the preview before you equip it;
 * clicking equips it (click again to take it off). The Emotes tab plays emotes on the preview.
 */
public class WardrobeScreen extends UiScreen {
	private static final Identifier ICONS = Identifier.of("core-client", "textures/gui/wardrobe_icons.png");
	private static final Identifier EMOTE_ICONS = Identifier.of("core-client", "textures/gui/emote_icons.png");

	private enum Tab { HEAD("Head"), BACK("Back"), AURA("Aura"), TRAIL("Trail"), EMOTES("Emotes");
		final String title; Tab(String t) { title = t; } }

	private static Tab tab = Tab.BACK;
	private static int page;
	private int pages = 1;
	private int[] pagerL, pagerR;
	private float yaw = 200f, yawVel, tabTime;
	private boolean dragging;
	private int dragLastX;
	private long lastInput = System.nanoTime();

	// layout
	private int px, py, pw, ph, stageW;
	private final List<int[]> tabRects = new ArrayList<>();
	private final List<int[]> cardRects = new ArrayList<>();
	private final List<Object> cardItems = new ArrayList<>(); // Cosmetic, Emote, or Slot (= "None")
	private final List<float[]> cardHover = new ArrayList<>();

	public WardrobeScreen(Screen parent) {
		super("Wardrobe", parent);
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	@Override
	protected void build() {
		pw = Math.min(470, this.width - 16);
		ph = Math.min(262, this.height - 12);
		px = (this.width - pw) / 2;
		py = (this.height - ph) / 2;
		stageW = Math.round(pw * 0.42f);
		add(UiButton.of(px + pw - 72, py + ph - 26, 62, 18, "Done", this::close).primary());
		add(UiButton.of(px + (stageW - 84) / 2, py + ph - 26, 84, 18, "Cape picture\u2026", dev.coreclient.cosmetic.ImageCape::pick));
		layoutCards();
	}

	private void layoutCards() {
		tabRects.clear();
		int tx = px + stageW + 12, ty = py + 12;
		for (Tab t : Tab.values()) {
			int w = Ui.width(t.title) + 16;
			tabRects.add(new int[]{tx, ty, w, 16});
			tx += w + 3;
		}
		cardRects.clear();
		cardItems.clear();
		cardHover.clear();
		if (tab == Tab.EMOTES) {
			cardItems.addAll(Emote.ALL);
		} else {
			Cosmetic.Slot slot = Cosmetic.Slot.valueOf(tab.name());
			cardItems.add(slot); // "None"
			cardItems.addAll(Cosmetic.inSlot(slot));
		}
		boolean small = tab == Tab.EMOTES;
		int gx = px + stageW + 12, gy = py + 38, cw = small ? 38 : 44, ch = small ? 46 : 52, gap = 4;
		int cols = Math.max(1, (pw - stageW - 22 + gap) / (cw + gap));
		int avail = ph - 38 - 30;
		int rows = Math.max(1, (avail + gap) / (ch + gap));
		int perPage = cols * rows;
		if (cardItems.size() > perPage) {             // leave room for the pager
			rows = Math.max(1, (avail - 16 + gap) / (ch + gap));
			perPage = cols * rows;
		}
		pages = Math.max(1, (cardItems.size() + perPage - 1) / perPage);
		if (page >= pages) page = pages - 1;
		List<Object> shown = new ArrayList<>(cardItems.subList(page * perPage, Math.min(cardItems.size(), (page + 1) * perPage)));
		cardItems.clear();
		cardItems.addAll(shown);
		for (int i = 0; i < cardItems.size(); i++) {
			cardRects.add(new int[]{gx + (i % cols) * (cw + gap), gy + (i / cols) * (ch + gap), cw, ch});
			cardHover.add(new float[1]);
		}
		int gridW = cols * (cw + gap) - gap;
		int pyPager = gy + rows * (ch + gap) + 1;
		pagerL = pages > 1 ? new int[]{gx + gridW / 2 - 34, pyPager, 14, 12} : null;
		pagerR = pages > 1 ? new int[]{gx + gridW / 2 + 20, pyPager, 14, 12} : null;
	}

	@Override
	public void close() {
		Cosmetics.clearPreview();
		super.close();
	}

	@Override
	public void removed() {
		Cosmetics.clearPreview();
		super.removed();
	}

	// ---------------------------------------------------------------- drawing

	@Override
	protected void drawContent(DrawContext ctx, int mouseX, int mouseY, float dt) {
		float a = openProgress();
		int y0 = Math.round(py + (1f - a) * 6f);
		int accent = Theme.accent();

		Ui.round(ctx, px, y0, pw, ph, Theme.fade(0xF20E1117, a));

		// stage: soft spotlight behind the player
		int sx = px + 4, sy = y0 + 4, sw = stageW - 8, sh = ph - 8;
		Ui.round(ctx, sx, sy, sw, sh, Theme.fade(0xFF0A0C11, a));
		ctx.fillGradient(sx + 1, sy + sh / 3, sx + sw - 1, sy + sh - 1, Theme.fade(0x000A0C11, a), Theme.fade(Theme.withAlpha(accent, 0x26), a));
		// floor ellipse
		int fx = sx + sw / 2, fy = sy + sh - 30;
		for (int i = 0; i < 6; i++) {
			int rw = 34 - i * 5, rh = 6 - i;
			ctx.fill(fx - rw, fy - rh / 2, fx + rw, fy + rh / 2, Theme.fade(Theme.withAlpha(accent, 10 + i * 6), a));
		}

		// spin: drag, with momentum; idles into a slow turn
		if (!dragging) {
			yaw += yawVel * dt * 60f;
			yawVel *= (float) Math.pow(0.9, dt * 60);
			if ((System.nanoTime() - lastInput) / 1e9 > 2.5) yaw += dt * 22f;
		}
		drawPlayer(ctx, sx, sy, sw, sh, a);

		Ui.text(ctx, "Wardrobe", sx + 8, sy + 8, Theme.fade(Theme.TEXT, a));
		Ui.scaled(ctx, "drag to spin", sx + 8, sy + 20, 0.7f, Theme.fade(0xFF5C6475, a), false);
		drawColours(ctx, sx + sw - 8, sy + 8, a);

		// tabs
		for (int i = 0; i < tabRects.size(); i++) {
			int[] r = tabRects.get(i);
			Tab t = Tab.values()[i];
			boolean on = t == tab;
			boolean over = inside(r, mouseX, mouseY);
			int ry = r[1] + (y0 - py);
			Ui.round(ctx, r[0], ry, r[2], r[3], Theme.fade(on ? Theme.withAlpha(accent, 0x30) : (over ? 0x1AFFFFFF : 0x0DFFFFFF), a));
			Ui.text(ctx, t.title, r[0] + 8, ry + 4, Theme.fade(on ? accent : (over ? 0xFFE8EEF7 : 0xFF8A93A6), a));
		}

		// cards
		Object hovered = null;
		for (int i = 0; i < cardRects.size(); i++) {
			int[] r = cardRects.get(i);
			Object item = cardItems.get(i);
			boolean over = inside(r, mouseX, mouseY);
			if (over) hovered = item;
			float[] hv = cardHover.get(i);
			hv[0] = Ui.approach(hv[0], over ? 1f : 0f, 16f, dt);
			float in = Anim.cubicOut(Anim.seg(time, Math.max(tabTime, 0.05f) + i * 0.025f, 0.25f)) * a;
			if (in <= 0.01f) continue;
			int ry = Math.round(r[1] + (y0 - py) + (1f - in) * 6f);
			boolean equipped = isEquipped(item);

			Ui.round(ctx, r[0], ry, r[2], r[3], Theme.fade(Theme.mix(0x12FFFFFF, 0x22FFFFFF, hv[0]), in));
			if (equipped) Ui.outline(ctx, r[0], ry, r[2], r[3], Theme.fade(accent, in));

			// icon, tinted with your skin colours (accent when equipped)
			int iconColor = equipped ? accent : Theme.mix(0xFFC9D0DC, 0xFFFFFFFF, hv[0]);
			float isz = 22f + 3f * hv[0];
			float ix = r[0] + (r[2] - isz) / 2f, iy = ry + 7 + (1f - hv[0]) * 1.5f;
			ctx.getMatrices().pushMatrix();
			ctx.getMatrices().translate(ix, iy);
			ctx.getMatrices().scale(isz / 64f, isz / 64f);
			if (item instanceof Emote e) {
				ctx.drawTexture(RenderPipelines.GUI_TEXTURED, EMOTE_ICONS, 0, 0, e.ordinal() * 64, 0, 64, 64, Emote.ALL.size() * 64, 64, Theme.fade(iconColor, in));
			} else {
				int idx = item instanceof Cosmetic c ? c.ordinal() + 1 : 0;
				ctx.drawTexture(RenderPipelines.GUI_TEXTURED, ICONS, 0, 0, idx * 64, 0, 64, 64, (Cosmetic.values().length + 1) * 64, 64, Theme.fade(iconColor, in));
			}
			ctx.getMatrices().popMatrix();

			String name = title(item);
			if (Ui.width(name) > r[2] - 6) name = name.substring(0, Math.max(1, name.length() - 3)) + ".";
			Ui.scaled(ctx, name, r[0] + Math.round((r[2] - Ui.width(name) * 0.75f) / 2f), ry + r[3] - 13, 0.75f,
					Theme.fade(equipped ? accent : 0xFFE8EEF7, in), false);
			if (item instanceof Emote e && Favorites.has(e)) {
				Ui.scaled(ctx, "\u2605", r[0] + r[2] - 9, ry + 3, 0.75f, Theme.fade(accent, in), false);
			}
		}

		// pager
		if (pagerL != null) {
			int dy = y0 - py;
			for (int[] r : new int[][]{pagerL, pagerR}) {
				boolean over = inside(r, mouseX, mouseY);
				Ui.round(ctx, r[0], r[1] + dy, r[2], r[3], Theme.fade(over ? Theme.withAlpha(accent, 0x50) : 0x14FFFFFF, a));
				Ui.centered(ctx, r == pagerL ? "\u2039" : "\u203A", r[0] + r[2] / 2 + 1, r[1] + dy + 2, Theme.fade(over ? accent : 0xFFC9D0DC, a));
			}
			String pg = (page + 1) + " / " + pages;
			Ui.centered(ctx, pg, (pagerL[0] + pagerR[0] + pagerR[2]) / 2, pagerL[1] + dy + 2, Theme.fade(0xFF8A93A6, a));
		}

		// live preview of what you're pointing at
		if (tab != Tab.EMOTES) {
			Cosmetic.Slot slot = Cosmetic.Slot.valueOf(tab.name());
			if (hovered instanceof Cosmetic c) Cosmetics.preview(slot, c);
			else if (hovered instanceof Cosmetic.Slot) Cosmetics.preview(slot, null);
			else Cosmetics.clearPreview();
		}

		// footer: what the hovered/equipped item is
		String info;
		if (hovered == Cosmetic.IMAGE_CAPE) info = dev.coreclient.cosmetic.ImageCape.hasImage() ? "Your picture as a cape \u00B7 \"Cape picture\u2026\" to change it" : "Click to choose a picture for your cape";
		else if (hovered instanceof Cosmetic c) info = c.desc;
		else if (hovered instanceof Emote e) info = (e.loop ? "Click: play (loops)" : "Click: play") + "  \u00B7  Right-click: " + (Favorites.has(e) ? "unstar" : "\u2605");
		else if (hovered instanceof Cosmetic.Slot) info = "Take off whatever is in this slot";
		else if (tab == Tab.TRAIL) info = "Trails show at your feet while you walk";
		else if (tab == Tab.EMOTES) info = "\u2605 favourites go on the first page of the wheel (B)";
		else info = "Hover to preview, click to equip";
		Ui.scaled(ctx, info, px + stageW + 12, y0 + ph - 20, 0.8f, Theme.fade(0xFF8A93A6, a), false);
	}

	private void drawPlayer(DrawContext ctx, int x, int y, int w, int h, float alpha) {
		ClientPlayerEntity player = client.player;
		if (player == null) {
			Ui.centered(ctx, "Join a world to preview", x + w / 2, y + h / 2, Theme.fade(0xFF8A93A6, alpha));
			return;
		}
		var renderer = client.getEntityRenderDispatcher().getRenderer(player);
		EntityRenderState state = renderer.getAndUpdateRenderState(player, 1.0f);
		state.light = 0xF000F0;
		state.outlineColor = 0;
		state.shadowPieces.clear();
		if (state instanceof LivingEntityRenderState living) {
			living.bodyYaw = 180f + yaw;
			living.relativeHeadYaw = 0f;
			living.pitch = -6f;
		}
		float scale = player.getScale();
		Quaternionf rot = new Quaternionf().rotateZ((float) Math.PI);
		Quaternionf camera = new Quaternionf().rotateX((float) Math.toRadians(-8));
		rot.mul(camera);
		Vector3f offset = new Vector3f(0f, player.getHeight() / 2f + 0.0625f * scale, 0f);
		int size = Math.round(Math.min(w * 0.55f, h * 0.36f));
		ctx.addEntity(state, size / scale, offset, rot, camera, x, y + 16, x + w, y + h - 22);
	}

	/** The four skin colours, top-right of the stage. */
	private void drawColours(DrawContext ctx, int right, int y, float a) {
		int[] cols = {Palette.primary(), Palette.secondary(), Palette.accent(), Palette.dark()};
		for (int i = 0; i < 4; i++) {
			int x = right - (4 - i) * 9;
			Ui.round(ctx, x, y, 7, 7, Theme.fade(cols[i], a));
		}
	}

	private static String title(Object item) {
		if (item instanceof Cosmetic c) return c.title;
		if (item instanceof Emote e) return e.title;
		return "None";
	}

	private static boolean isEquipped(Object item) {
		if (item instanceof Cosmetic c) return Cosmetics.equipped(c.slot) == c;
		if (item instanceof Cosmetic.Slot s) return Cosmetics.equipped(s) == null;
		return false;
	}

	private static boolean inside(int[] r, int mx, int my) {
		return mx >= r[0] && my >= r[1] && mx < r[0] + r[2] && my < r[1] + r[3];
	}

	// ---------------------------------------------------------------- input

	@Override
	protected void onMouse(int mouseX, int mouseY, boolean leftDown, boolean leftPressed, boolean rightPressed) {
		boolean inStage = mouseX >= px && mouseX < px + stageW && mouseY >= py && mouseY < py + ph;
		if (leftPressed && inStage) {
			dragging = true;
			dragLastX = mouseX;
		}
		if (dragging) {
			if (!leftDown) {
				dragging = false;
			} else {
				float d = (mouseX - dragLastX) * 2.2f;
				yaw -= d;
				yawVel = -d * 0.5f;
				dragLastX = mouseX;
				lastInput = System.nanoTime();
			}
			return;
		}
		if (rightPressed && tab == Tab.EMOTES) {
			for (int i = 0; i < cardRects.size(); i++) {
				if (inside(cardRects.get(i), mouseX, mouseY) && cardItems.get(i) instanceof Emote e) {
					Favorites.toggle(e);
					return;
				}
			}
		}
		if (!leftPressed) return;
		if (pagerL != null && (inside(pagerL, mouseX, mouseY) || inside(pagerR, mouseX, mouseY))) {
			page = (page + (inside(pagerR, mouseX, mouseY) ? 1 : pages - 1)) % pages;
			tabTime = time;
			layoutCards();
			return;
		}
		for (int i = 0; i < tabRects.size(); i++) {
			if (inside(tabRects.get(i), mouseX, mouseY)) {
				Tab t = Tab.values()[i];
				if (t != tab) {
					tab = t;
					page = 0;
					tabTime = time;
					Cosmetics.clearPreview();
					layoutCards();
				}
				return;
			}
		}
		for (int i = 0; i < cardRects.size(); i++) {
			if (inside(cardRects.get(i), mouseX, mouseY)) {
				Object item = cardItems.get(i);
				lastInput = System.nanoTime();
				if (item == Cosmetic.IMAGE_CAPE && !dev.coreclient.cosmetic.ImageCape.hasImage()) dev.coreclient.cosmetic.ImageCape.pick();
				else if (item instanceof Cosmetic c) Cosmetics.toggle(c);
				else if (item instanceof Cosmetic.Slot s) Cosmetics.set(s, null);
				else if (item instanceof Emote e) {
					yaw = 200f; // turn to face the camera
					Emotes.play(e);
				}
				return;
			}
		}
	}
}
