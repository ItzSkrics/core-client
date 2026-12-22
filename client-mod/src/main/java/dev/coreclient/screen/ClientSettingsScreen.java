package dev.coreclient.screen;

import dev.coreclient.CoreClient;
import dev.coreclient.config.CoreConfig;
import dev.coreclient.cosmetic.Cosmetic;
import dev.coreclient.cosmetic.Cosmetics;
import dev.coreclient.hud.Hud;
import dev.coreclient.hud.HudModule;
import dev.coreclient.ui.Anim;
import dev.coreclient.ui.Logo;
import dev.coreclient.ui.Theme;
import dev.coreclient.ui.Ui;
import dev.coreclient.ui.UiButton;
import dev.coreclient.ui.UiScreen;
import dev.coreclient.ui.UiSlider;
import dev.coreclient.feature.Crosshair;
import dev.coreclient.feature.Features;
import dev.coreclient.feature.Grading;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;

/**
 * The Core mod menu (Right Shift): a sidebar of categories and a grid of mod cards, each with
 * a short description and a switch, like the menus in Lunar, Dawn and LabyMod.
 */
public class ClientSettingsScreen extends UiScreen {
	private enum Category { HUD("HUD"), MODS("Mods"), COLOUR("Colour"), COSMETICS("Cosmetics"), EMOTES("Emotes"), LOOK("Look");
		final String title; Category(String t) { title = t; } }

	private static Category category = Category.HUD; // remembered while the game runs

	private static final Map<String, String> HUD_DESC = Map.of(
			"fps", "Frames per second", "cps", "Clicks per second", "ping", "Latency on servers",
			"coords", "Your X Y Z position", "direction", "Which way you face", "keystrokes", "WASD, mouse and space",
			"armor", "Armor and durability", "server", "Current server address", "clock", "Real-world time",
			"sprint", "Shows toggle sprint");
	private static final Map<String, String> HUD_DESC_2 = Map.of(
			"reach", "Distance of your last hit", "combo", "Hits in a row", "speed", "Blocks per second",
			"totems", "Totems in your inventory", "memory", "RAM the game is using", "biome", "Biome you're in",
			"day", "Days in this world", "effects", "Potion effects and time left", "target", "Health of who you hit");

	private int px, py, pw, ph, sideW;
	private final List<UiButton> cards = new ArrayList<>();
	private final List<UiSlider> sliders = new ArrayList<>();
	private UiButton lookCard;
	private float categoryTime;
	private static int page;
	private int pages = 1;
	private long lastPeek;
	private float peek; // 0..1 while dragging a colour slider: the menu fades so you can see the world

	public ClientSettingsScreen(Screen parent) {
		super("Core", parent);
	}

	@Override
	protected void build() {
		CoreConfig cfg = CoreClient.CONFIG;
		pw = Math.min(452, this.width - 16);
		ph = Math.min(256, this.height - 12);
		px = (this.width - pw) / 2;
		py = (this.height - ph) / 2;
		sideW = 104;

		// sidebar
		int ny = py + 44;
		for (Category c : Category.values()) {
			add(UiButton.of(px + 8, ny, sideW - 16, 18, c.title, () -> switchTo(c)).nav(() -> category == c));
			ny += 21;
		}
		add(UiButton.of(px + 8, py + ph - 50, sideW - 16, 18, "Edit HUD", () -> client.setScreen(new HudEditorScreen(this))));
		add(UiButton.of(px + 8, py + ph - 27, sideW - 16, 18, "Done", this::close).primary());

		// cards
		cards.clear();
		sliders.clear();
		lookCard = null;
		boolean compact = category == Category.COLOUR;
		int cx = px + sideW + 4, cw = (pw - sideW - 4 - 12 - 6) / 2, ch = compact ? 28 : 32, gap = compact ? 5 : 6;
		int cy = py + 40;
		List<UiButton> list = new ArrayList<>();
		switch (category) {
			case HUD -> {
				for (HudModule m : Hud.MODULES) {
					String d = HUD_DESC.getOrDefault(m.id, HUD_DESC_2.getOrDefault(m.id, ""));
					list.add(UiButton.of(0, 0, cw, ch, m.name, () -> cfg.toggle(m.id)).toggle(m::enabled).card(d));
				}
			}
			case MODS -> {
				list.add(toggle(cw, ch, "Freelook", "Hold Left Alt to look around", () -> cfg.freelook, () -> cfg.freelook = !cfg.freelook));
				list.add(toggle(cw, ch, "Fullbright", "See clearly in the dark", () -> cfg.fullbright, () -> cfg.fullbright = !cfg.fullbright));
				list.add(toggle(cw, ch, "Zoom", "Hold C to zoom in", () -> cfg.zoom, () -> cfg.zoom = !cfg.zoom));
				list.add(toggle(cw, ch, "Toggle sprint", "Keep sprinting while walking", () -> cfg.toggleSprint, () -> cfg.toggleSprint = !cfg.toggleSprint));
				list.add(new UiButton(0, 0, cw, ch, () -> "Crosshair", () -> {
					cfg.crosshair = Math.floorMod(cfg.crosshair + 1, Crosshair.STYLES.length);
					cfg.save();
				}).card("Click to change").value(() -> Crosshair.STYLES[Math.floorMod(cfg.crosshair, Crosshair.STYLES.length)]));
				list.add(new UiButton(0, 0, cw, ch, () -> "Crosshair colour", () -> {
					cfg.crosshairAccent = !cfg.crosshairAccent;
					cfg.save();
				}).card("For custom crosshairs").value(() -> cfg.crosshairAccent ? "Accent" : "White"));
				list.add(new UiButton(0, 0, cw, ch, () -> "Time changer", () -> {
					cfg.timeLock = Math.floorMod(cfg.timeLock + 1, Features.TIMES.length);
					cfg.save();
				}).card("Only you see it").value(() -> Features.TIMES[Math.floorMod(cfg.timeLock, Features.TIMES.length)]));
				list.add(toggle(cw, ch, "Clear weather", "No rain, only for you", () -> cfg.clearWeather, () -> cfg.clearWeather = !cfg.clearWeather));
				list.add(toggle(cw, ch, "Hide scoreboard", "Removes the sidebar", () -> cfg.hideScoreboard, () -> cfg.hideScoreboard = !cfg.hideScoreboard));
				list.add(toggle(cw, ch, "Hide effect icons", "When the Effects HUD is on", () -> cfg.hideEffectIcons, () -> cfg.hideEffectIcons = !cfg.hideEffectIcons));
				list.add(toggle(cw, ch, "Window title", "Shows Core Client in the title", () -> cfg.customTitle, () -> {
					cfg.customTitle = !cfg.customTitle;
					CoreClient.updateTitle();
				}));
			}
			case COLOUR -> {
				list.add(toggle(cw, ch, "Colour grading", "Film-style looks", () -> cfg.grading, () -> cfg.grading = !cfg.grading));
				lookCard = new UiButton(0, 0, cw, ch, () -> "Look", () -> Grading.cycleLook(1))
						.card("Click: next \u00B7 right-click: back").value(Grading::lookTitle);
				list.add(lookCard);
				list.add(slider(cw, ch, "Strength", 0f, 1f, 0.05f, () -> cfg.gradeStrength, v -> cfg.gradeStrength = v, false, ClientSettingsScreen::pct));
				list.add(slider(cw, ch, "Brightness", -1f, 1f, 0.05f, () -> cfg.gradeExposure, v -> cfg.gradeExposure = v, true, ClientSettingsScreen::signed));
				list.add(slider(cw, ch, "Contrast", 0.5f, 1.5f, 0.02f, () -> cfg.gradeContrast, v -> cfg.gradeContrast = v, true, ClientSettingsScreen::pct));
				list.add(slider(cw, ch, "Saturation", 0f, 2f, 0.05f, () -> cfg.gradeSaturation, v -> cfg.gradeSaturation = v, true, ClientSettingsScreen::pct));
				list.add(slider(cw, ch, "Temperature", -1f, 1f, 0.05f, () -> cfg.gradeTemperature, v -> cfg.gradeTemperature = v, true,
						v -> Math.abs(v) < 0.025f ? "Neutral" : (v > 0 ? "Warm " : "Cool ") + Math.round(Math.abs(v) * 100)));
				list.add(slider(cw, ch, "Tint", -1f, 1f, 0.05f, () -> cfg.gradeTint, v -> cfg.gradeTint = v, true,
						v -> Math.abs(v) < 0.025f ? "Neutral" : (v > 0 ? "Pink " : "Green ") + Math.round(Math.abs(v) * 100)));
				list.add(slider(cw, ch, "Vignette", 0f, 1f, 0.05f, () -> cfg.gradeVignette, v -> cfg.gradeVignette = v, true, ClientSettingsScreen::pct));
				list.add(slider(cw, ch, "Clarity", 0f, 1f, 0.05f, () -> cfg.gradeSharpen, v -> cfg.gradeSharpen = v, true, ClientSettingsScreen::pct));
				list.add(UiButton.of(0, 0, cw, ch, "Reset look", () -> Grading.applyLook(Grading.Look.of(cfg.gradeLook)))
						.card("Undo your slider changes").value(() -> "\u21BA"));
			}
			case COSMETICS -> {
				list.add(UiButton.of(0, 0, cw, ch, "Open wardrobe", () -> client.setScreen(new WardrobeScreen(this)))
						.card(client.player != null ? "Preview everything on you" : "Join a world to preview")
						.value(() -> "\u2192"));
				for (Cosmetic.Slot slot : Cosmetic.Slot.values()) {
					list.add(new UiButton(0, 0, cw, ch, () -> slot.title, () -> Cosmetics.cycle(slot))
							.card("Click to change").value(() -> {
								Cosmetic c = Cosmetics.equipped(slot);
								return c == null ? "None" : c.title;
							}));
				}
				list.add(new UiButton(0, 0, cw, ch, () -> "Colours", () -> {})
						.card(cfg.cosmeticPalette != null ? "Matched to your skin" : "Theme colour (launch from Core)")
						.value(() -> cfg.cosmeticPalette != null ? "Skin" : "Theme"));
			}
			case EMOTES -> {
				list.add(toggle(cw, ch, "Emote wheel", "Hold B \u00B7 Q/E pages \u00B7 F star", () -> cfg.emotes, () -> cfg.emotes = !cfg.emotes));
				list.add(toggle(cw, ch, "Front camera", "See yourself while emoting", () -> cfg.emoteCamera, () -> cfg.emoteCamera = !cfg.emoteCamera));
				list.add(toggle(cw, ch, "Bendy limbs", "Elbows and knees bend in emotes", () -> cfg.emoteBendArms, () -> cfg.emoteBendArms = !cfg.emoteBendArms));
				list.add(toggle(cw, ch, "Stop when moving", "Walking or clicking ends it", () -> cfg.emoteStopOnMove, () -> cfg.emoteStopOnMove = !cfg.emoteStopOnMove));
			}
			case LOOK -> {
				list.add(toggle(cw, ch, "Core main menu", "Replaces the title screen", () -> cfg.customMenu, () -> cfg.customMenu = !cfg.customMenu));
				list.add(toggle(cw, ch, "Menu panorama", "Moving world behind the menu", () -> cfg.panorama, () -> cfg.panorama = !cfg.panorama));
				list.add(toggle(cw, ch, "Text shadow", "Shadow under HUD text", () -> cfg.textShadow, () -> cfg.textShadow = !cfg.textShadow));
				list.add(new UiButton(0, 0, cw, ch, () -> "Accent", () -> {
					cfg.accent = Math.floorMod(cfg.accent + 1, Theme.ACCENTS.length);
					cfg.save();
				}).card("Click to change").value(Theme::accentName));
				list.add(new UiButton(0, 0, cw, ch, () -> "HUD background", () -> {
					int[] steps = {0, 60, 120, 180, 230};
					int next = steps[0];
					for (int s : steps) if (s > cfg.hudOpacity) { next = s; break; }
					cfg.hudOpacity = next;
					cfg.save();
				}).card("Opacity behind HUD").value(() -> Math.round(cfg.hudOpacity / 2.55f) + "%"));
			}
		}

		// pages, when a category has more cards than fit
		int rows = Math.max(1, (py + ph - 8 - cy + gap) / (ch + gap));
		int perPage = rows * 2;
		pages = Math.max(1, (list.size() + perPage - 1) / perPage);
		if (page >= pages) page = pages - 1;
		List<UiButton> shown = list.subList(page * perPage, Math.min(list.size(), (page + 1) * perPage));
		for (int i = 0; i < shown.size(); i++) {
			UiButton b = shown.get(i);
			b.x = cx + (i % 2) * (cw + gap);
			b.y = cy + (i / 2) * (ch + gap);
			cards.add(add(b));
			if (b instanceof UiSlider sl) sliders.add(sl);
		}
		if (pages > 1) {
			int ax = px + pw - 12 - 64;
			add(UiButton.of(ax, py + 12, 14, 14, "\u2039", () -> turnPage(-1)));
			add(UiButton.of(ax + 44, py + 12, 14, 14, "\u203A", () -> turnPage(1)));
		}
	}

	private void turnPage(int dir) {
		page = Math.floorMod(page + dir, pages);
		categoryTime = time;
		init();
	}

	private UiSlider slider(int w, int h, String title, float min, float max, float step, java.util.function.Supplier<Float> get,
							java.util.function.Consumer<Float> set, boolean editsLook, java.util.function.Function<Float, String> fmt) {
		return new UiSlider(w, h, title, min, max, step, get, v -> {
			set.accept(v);
			if (editsLook) CoreClient.CONFIG.gradeEdited = true;
			Grading.markDirty();
		}, fmt);
	}

	private static String pct(float v) {
		return Math.round(v * 100) + "%";
	}

	private static String signed(float v) {
		int n = Math.round(v * 100);
		return (n > 0 ? "+" : "") + n;
	}

	@Override
	protected void onMouse(int mouseX, int mouseY, boolean leftDown, boolean leftPressed, boolean rightPressed) {
		boolean dragging = false;
		for (UiSlider s : sliders) dragging |= s.drag(mouseX, mouseY, leftDown, leftPressed);
		long now = System.nanoTime();
		float dt = lastPeek == 0 ? 0f : Math.min(0.1f, (now - lastPeek) / 1e9f);
		lastPeek = now;
		peek = Ui.approach(peek, dragging ? 1f : 0f, 10f, dt);
		if (rightPressed && lookCard != null && lookCard.isOver(mouseX, mouseY)) Grading.cycleLook(-1);
	}

	@Override
	public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
		if (category == Category.COLOUR && this.client != null && this.client.world != null) {
			// light dim so you can judge the colours
			ctx.fill(0, 0, this.width, this.height, Theme.withAlpha(0x080A0F, Math.round(0x40 * (1f - peek))));
			return;
		}
		super.renderBackground(ctx, mouseX, mouseY, delta);
	}

	private UiButton toggle(int w, int h, String title, String desc, BooleanSupplier state, Runnable flip) {
		return UiButton.of(0, 0, w, h, title, () -> {
			flip.run();
			CoreClient.CONFIG.save();
		}).toggle(state).card(desc);
	}

	private void switchTo(Category c) {
		if (category == c) return;
		category = c;
		page = 0;
		categoryTime = time;
		init();
	}

	@Override
	protected void animate(float t) {
		float open = openProgress();
		for (UiButton b : buttons) {
			int i = cards.indexOf(b);
			if (i < 0) {
				b.alpha = open;
				b.slideY = 0f;
			} else {
				// cards rise in one after another when the menu opens or the category changes
				float p = Anim.cubicOut(Anim.seg(time, Math.max(categoryTime, 0.05f) + i * 0.025f, 0.25f));
				boolean held = b instanceof UiSlider sl && sl.isDragging();
				b.alpha = p * open * (held ? 1f : 1f - 0.75f * peek);
				b.slideY = (1f - p) * 6f;
			}
		}
	}

	@Override
	public void close() {
		CoreClient.CONFIG.save();
		// If the custom menu was just turned off while on the menu, fall back to vanilla
		if (parent instanceof CoreMenuScreen && !CoreClient.CONFIG.customMenu) {
			client.setScreen(new TitleScreen());
			return;
		}
		client.setScreen(parent);
	}

	@Override
	protected void drawContent(DrawContext ctx, int mouseX, int mouseY, float dt) {
		float a = openProgress();
		int y = Math.round(py + (1f - a) * 6f);

		// panel + sidebar
		float panel = a * (1f - 0.8f * peek);
		Ui.round(ctx, px, y, pw, ph, Theme.fade(0xF20E1117, panel));
		Ui.round(ctx, px + 3, y + 3, sideW - 6, ph - 6, Theme.fade(0x0DFFFFFF, panel));

		// brand in the sidebar
		Logo.mark(ctx, px + 20, y + 20, 18, a);
		Logo.wordmark(ctx, px + 33, y + 15, 9, a);

		// content header
		int cx = px + sideW + 4;
		Ui.text(ctx, category.title, cx, y + 16, Theme.fade(Theme.TEXT, a));
		int on = 0;
		for (UiButton b : cards) if (b.isToggleOn()) on++;
		String count = cards.stream().anyMatch(UiButton::isToggle) ? on + " on" : "";
		Ui.text(ctx, count, cx + Ui.width(category.title) + 8, y + 16, Theme.fade(0xFF5C6475, a));
		if (pages > 1) {
			String pg = (page + 1) + "/" + pages;
			int ax = px + pw - 12 - 64;
			Ui.centered(ctx, pg, ax + 29, y + 15, Theme.fade(0xFF8A93A6, a));
		}
		String hint = "Right Shift";
		if (pages <= 1) Ui.scaled(ctx, hint, px + pw - 12 - Math.round(Ui.width(hint) * 0.75f), y + 17, 0.75f, Theme.fade(0xFF5C6475, a), false);
	}
}
