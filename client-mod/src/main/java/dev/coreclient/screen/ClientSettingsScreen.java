package dev.coreclient.screen;

import dev.coreclient.CoreClient;
import dev.coreclient.config.CoreConfig;
import dev.coreclient.cosmetic.Cosmetic;
import dev.coreclient.cosmetic.Cosmetics;
import dev.coreclient.hud.Hud;
import dev.coreclient.hud.HudModule;
import dev.coreclient.hud.HudStyle;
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
import dev.coreclient.feature.Keys;
import net.minecraft.client.gui.screen.option.KeybindsScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;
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
	private enum Category { HUD("HUD"), MODS("Mods"), COLOUR("Colour"), KEYBINDS("Keybinds"), COSMETICS("Cosmetics"), EMOTES("Emotes"), LOOK("Look");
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
	private float categoryTime;
	private static int page;
	private int pages = 1;
	/** A mod's settings page (null = the category grid). */
	private static String detail;
	private static final Map<String, String> DETAIL_TITLES = Map.of("zoom", "Zoom", "freelook", "Freelook",
			"fullbright", "Fullbright", "crosshair", "Custom crosshair", "time", "Time changer", "emotes", "Emote wheel",
			"hud", "HUD style");
	/** Keybind waiting for a key press, if any. */
	private KeyBinding listening;
	private float listenStart;
	private final boolean[] keyWas = new boolean[GLFW.GLFW_KEY_LAST + 1];
	private final boolean[] mouseWas = new boolean[8];
	private static final int[] KEY_CODES = validKeys();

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
		boolean compact = category == Category.COLOUR;
		int cx = px + sideW + 4, cw = (pw - sideW - 4 - 12 - 6) / 2, ch = compact ? 28 : 32, gap = compact ? 5 : 6;
		int cy = py + 40;
		List<UiButton> list = new ArrayList<>();
		if (detail != null) {
			detailCards(detail, list, cw, ch);
			add(UiButton.of(cx, py + 11, 16, 16, "\u2039", this::back));
		} else switch (category) {
			case HUD -> {
				list.add(new UiButton(0, 0, cw, ch, () -> "HUD style", () -> open("hud"))
						.card("Look, colours, size").value(() -> HudStyle.style().title));
				list.add(UiButton.of(0, 0, cw, ch, "Edit layout", () -> client.setScreen(new HudEditorScreen(this)))
						.card("Drag elements around").value(() -> "\u2192"));
				for (HudModule m : Hud.MODULES) {
					String d = HUD_DESC.getOrDefault(m.id, HUD_DESC_2.getOrDefault(m.id, ""));
					list.add(UiButton.of(0, 0, cw, ch, m.name, () -> cfg.toggle(m.id)).toggle(m::enabled).card(d));
				}
			}
			case MODS -> {
				list.add(toggle(cw, ch, "Zoom", "Key: " + Keys.name(Keys.ZOOM), () -> cfg.zoom, () -> cfg.zoom = !cfg.zoom).settings(() -> open("zoom")));
				list.add(toggle(cw, ch, "Freelook", "Key: " + Keys.name(Keys.FREELOOK), () -> cfg.freelook, () -> cfg.freelook = !cfg.freelook).settings(() -> open("freelook")));
				list.add(toggle(cw, ch, "Fullbright", "See clearly in the dark", () -> cfg.fullbright, () -> cfg.fullbright = !cfg.fullbright).settings(() -> open("fullbright")));
				list.add(toggle(cw, ch, "Custom crosshair", Crosshair.STYLES[Math.max(1, Math.min(4, cfg.crosshairStyle))], () -> cfg.crosshairOn, () -> cfg.crosshairOn = !cfg.crosshairOn).settings(() -> open("crosshair")));
				list.add(toggle(cw, ch, "Time changer", "Only you see it \u00B7 " + Features.clock(cfg.timeOfDay), () -> cfg.timeLockOn, () -> cfg.timeLockOn = !cfg.timeLockOn).settings(() -> open("time")));
				list.add(toggle(cw, ch, "Toggle sprint", "Keep sprinting while walking", () -> cfg.toggleSprint, () -> cfg.toggleSprint = !cfg.toggleSprint));
				list.add(toggle(cw, ch, "Clear weather", "No rain, only for you", () -> cfg.clearWeather, () -> cfg.clearWeather = !cfg.clearWeather));
				list.add(toggle(cw, ch, "Hide scoreboard", "Removes the sidebar", () -> cfg.hideScoreboard, () -> cfg.hideScoreboard = !cfg.hideScoreboard));
				list.add(toggle(cw, ch, "Hide effect icons", "When the Effects HUD is on", () -> cfg.hideEffectIcons, () -> cfg.hideEffectIcons = !cfg.hideEffectIcons));
				list.add(toggle(cw, ch, "Window title", "Shows Core Client in the title", () -> cfg.customTitle, () -> {
					cfg.customTitle = !cfg.customTitle;
					CoreClient.updateTitle();
				}));
			}
			case KEYBINDS -> {
				list.add(keyCard(cw, ch, "Core menu", Keys.MENU));
				list.add(keyCard(cw, ch, "Zoom", Keys.ZOOM));
				list.add(keyCard(cw, ch, "Freelook", Keys.FREELOOK));
				list.add(keyCard(cw, ch, "Emote wheel", Keys.EMOTES));
				list.add(keyCard(cw, ch, "Toggle fullbright", Keys.FULLBRIGHT));
				list.add(keyCard(cw, ch, "Edit HUD", Keys.HUD_EDITOR));
				list.add(UiButton.of(0, 0, cw, ch, "All controls", () -> client.setScreen(new KeybindsScreen(this, client.options)))
						.card("Minecraft's own keybinds").value(() -> "\u2192"));
			}
			case COLOUR -> {
				list.add(toggle(cw, ch, "Colour grading", "Sliders below, 0 = normal", () -> cfg.grading, () -> cfg.grading = !cfg.grading));
				list.add(UiButton.of(0, 0, cw, ch, "Reset all", Grading::reset).card("Put every slider back to 0").value(() -> "\u21BA"));
				list.add(slider(cw, ch, "Brightness", -1f, 1f, () -> cfg.colBrightness, v -> cfg.colBrightness = v));
				list.add(slider(cw, ch, "Contrast", -1f, 1f, () -> cfg.colContrast, v -> cfg.colContrast = v));
				list.add(slider(cw, ch, "Saturation", -1f, 1f, () -> cfg.colSaturation, v -> cfg.colSaturation = v));
				list.add(slider(cw, ch, "Vibrance", -1f, 1f, () -> cfg.colVibrance, v -> cfg.colVibrance = v));
				list.add(slider(cw, ch, "Temperature", -1f, 1f, () -> cfg.colTemperature, v -> cfg.colTemperature = v));
				list.add(slider(cw, ch, "Tint", -1f, 1f, () -> cfg.colTint, v -> cfg.colTint = v));
				list.add(slider(cw, ch, "Sharpness", 0f, 1f, () -> cfg.colSharpness, v -> cfg.colSharpness = v));
				list.add(slider(cw, ch, "Vignette", 0f, 1f, () -> cfg.colVignette, v -> cfg.colVignette = v));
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
				list.add(toggle(cw, ch, "Emote wheel", "Hold " + Keys.name(Keys.EMOTES) + " \u00B7 Q/E pages \u00B7 F star", () -> cfg.emotes, () -> cfg.emotes = !cfg.emotes).settings(() -> open("emotes")));
				list.add(toggle(cw, ch, "Front camera", "See yourself while emoting", () -> cfg.emoteCamera, () -> cfg.emoteCamera = !cfg.emoteCamera));
				list.add(toggle(cw, ch, "Bendy limbs", "Elbows and knees bend in emotes", () -> cfg.emoteBendArms, () -> cfg.emoteBendArms = !cfg.emoteBendArms));
				list.add(toggle(cw, ch, "Stop when moving", "Walking or clicking ends it", () -> cfg.emoteStopOnMove, () -> cfg.emoteStopOnMove = !cfg.emoteStopOnMove));
			}
			case LOOK -> {
				list.add(toggle(cw, ch, "Core main menu", "Replaces the title screen", () -> cfg.customMenu, () -> cfg.customMenu = !cfg.customMenu));
				list.add(cycle(cw, ch, "Menu background", "Behind the main menu", () -> new String[]{"Liquid metal", "Panorama", "Plain"}[Math.floorMod(cfg.menuStyle, 3)],
						() -> cfg.menuStyle = Math.floorMod(cfg.menuStyle + 1, 3)));
				list.add(new UiButton(0, 0, cw, ch, () -> "Accent", () -> {
					cfg.accent = Math.floorMod(cfg.accent + 1, Theme.ACCENTS.length);
					cfg.save();
				}).card("Click to change").value(Theme::accentName));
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

	private void detailCards(String id, List<UiButton> list, int cw, int ch) {
		CoreConfig cfg = CoreClient.CONFIG;
		switch (id) {
			case "zoom" -> {
				list.add(keyCard(cw, ch, "Zoom key", Keys.ZOOM));
				list.add(cycle(cw, ch, "Mode", "Hold the key, or press once", () -> cfg.zoomToggle ? "Toggle" : "Hold", () -> cfg.zoomToggle = !cfg.zoomToggle));
				list.add(new UiSlider(cw, ch, "Zoom level", 1.5f, 10f, 0.5f, () -> cfg.zoomLevel, v -> cfg.zoomLevel = v, v -> String.format("%.1fx", v)));
				list.add(toggle(cw, ch, "Scroll to zoom", "Mouse wheel zooms in and out", () -> cfg.zoomScroll, () -> cfg.zoomScroll = !cfg.zoomScroll));
				list.add(toggle(cw, ch, "Smooth zoom", "Glide in and out", () -> cfg.zoomAnimate, () -> cfg.zoomAnimate = !cfg.zoomAnimate));
				list.add(toggle(cw, ch, "Cinematic camera", "Smooth mouse while zoomed", () -> cfg.zoomSmoothCamera, () -> cfg.zoomSmoothCamera = !cfg.zoomSmoothCamera));
			}
			case "freelook" -> {
				list.add(keyCard(cw, ch, "Freelook key", Keys.FREELOOK));
				list.add(cycle(cw, ch, "Mode", "Hold the key, or press once", () -> cfg.freelookToggle ? "Toggle" : "Hold", () -> cfg.freelookToggle = !cfg.freelookToggle));
			}
			case "fullbright" -> list.add(keyCard(cw, ch, "Toggle key", Keys.FULLBRIGHT));
			case "crosshair" -> {
				list.add(cycle(cw, ch, "Style", "Click to change", () -> Crosshair.STYLES[Math.max(1, Math.min(4, cfg.crosshairStyle))],
						() -> cfg.crosshairStyle = cfg.crosshairStyle % 4 + 1));
				list.add(cycle(cw, ch, "Colour", "Click to change", () -> Crosshair.COLOR_NAMES[Math.floorMod(cfg.crosshairColor, Crosshair.COLOR_NAMES.length)],
						() -> cfg.crosshairColor = Math.floorMod(cfg.crosshairColor + 1, Crosshair.COLOR_NAMES.length)));
				list.add(new UiSlider(cw, ch, "Size", 1f, 10f, 1f, () -> (float) cfg.crosshairSize, v -> cfg.crosshairSize = Math.round(v), v -> String.valueOf(Math.round(v))));
				list.add(new UiSlider(cw, ch, "Gap", 0f, 8f, 1f, () -> (float) cfg.crosshairGap, v -> cfg.crosshairGap = Math.round(v), v -> String.valueOf(Math.round(v))));
				list.add(toggle(cw, ch, "Outline", "Dark edge so it shows on any block", () -> cfg.crosshairOutline, () -> cfg.crosshairOutline = !cfg.crosshairOutline));
				list.add(toggle(cw, ch, "Custom crosshair", "Off = vanilla crosshair", () -> cfg.crosshairOn, () -> cfg.crosshairOn = !cfg.crosshairOn));
			}
			case "time" -> {
				list.add(new UiSlider(cw, ch, "Time of day", 0f, 24000f, 250f, () -> (float) cfg.timeOfDay, v -> cfg.timeOfDay = Math.round(v), v -> Features.clock(Math.round(v))));
				list.add(toggle(cw, ch, "Time changer", "Only you see it", () -> cfg.timeLockOn, () -> cfg.timeLockOn = !cfg.timeLockOn));
				list.add(cycle(cw, ch, "Sunrise", "Jump to 6:00", () -> "06:00", () -> cfg.timeOfDay = 0));
				list.add(cycle(cw, ch, "Noon", "Jump to 12:00", () -> "12:00", () -> cfg.timeOfDay = 6000));
				list.add(cycle(cw, ch, "Sunset", "Jump to 18:30", () -> "18:30", () -> cfg.timeOfDay = 12500));
				list.add(cycle(cw, ch, "Midnight", "Jump to 00:00", () -> "00:00", () -> cfg.timeOfDay = 18000));
			}
			case "emotes" -> list.add(keyCard(cw, ch, "Emote wheel key", Keys.EMOTES));
			case "hud" -> {
				list.add(cycle(cw, ch, "Style", "Vanilla uses the hotbar slot", () -> HudStyle.style().title,
						() -> cfg.hudStyle = Math.floorMod(cfg.hudStyle + 1, HudStyle.Style.values().length)));
				list.add(new UiSlider(cw, ch, "Size", 0.5f, 2f, 0.05f, () -> cfg.hudScale, v -> cfg.hudScale = v, v -> String.format("%.2fx", v)));
				list.add(cycle(cw, ch, "Value colour", "The numbers", () -> HudStyle.COLOR_NAMES[Math.floorMod(cfg.hudTextColor, HudStyle.COLOR_NAMES.length)],
						() -> cfg.hudTextColor = Math.floorMod(cfg.hudTextColor + 1, HudStyle.COLOR_NAMES.length)));
				list.add(cycle(cw, ch, "Label colour", "FPS, CPS, PING...", () -> HudStyle.COLOR_NAMES[Math.floorMod(cfg.hudLabelColor, HudStyle.COLOR_NAMES.length)],
						() -> cfg.hudLabelColor = Math.floorMod(cfg.hudLabelColor + 1, HudStyle.COLOR_NAMES.length)));
				list.add(cycle(cw, ch, "Label format", "How labels are written", () -> HudStyle.FORMATS[Math.floorMod(cfg.hudLabelFormat, HudStyle.FORMATS.length)],
						() -> cfg.hudLabelFormat = Math.floorMod(cfg.hudLabelFormat + 1, HudStyle.FORMATS.length)));
				list.add(new UiSlider(cw, ch, "Background", 0f, 255f, 5f, () -> (float) cfg.hudOpacity, v -> cfg.hudOpacity = Math.round(v),
						v -> Math.round(v / 2.55f) + "%"));
				list.add(toggle(cw, ch, "Text shadow", "Shadow under HUD text", () -> cfg.textShadow, () -> cfg.textShadow = !cfg.textShadow));
			}
			default -> { }
		}
	}

	/** A card that shows a value and changes it when clicked. */
	private UiButton cycle(int w, int h, String title, String desc, java.util.function.Supplier<String> value, Runnable change) {
		return new UiButton(0, 0, w, h, () -> title, () -> {
			change.run();
			CoreClient.CONFIG.save();
		}).card(desc).value(value);
	}

	/** A keybind card: click it, then press the new key (Esc cancels, Backspace clears). */
	private UiButton keyCard(int w, int h, String title, KeyBinding k) {
		return new UiButton(0, 0, w, h, () -> title, () -> startListening(k))
				.card(listening == k ? "Esc cancels \u00B7 Backspace clears" : "Click, then press a key")
				.value(() -> listening == k ? ((int) (time * 3) % 2 == 0 ? "Press a key..." : "") : Keys.name(k));
	}

	private void startListening(KeyBinding k) {
		listening = k;
		listenStart = time;
		long h = client.getWindow().getHandle();
		for (int code : KEY_CODES) keyWas[code] = GLFW.glfwGetKey(h, code) == GLFW.GLFW_PRESS;
		for (int b = 0; b < mouseWas.length; b++) mouseWas[b] = GLFW.glfwGetMouseButton(h, b) == GLFW.GLFW_PRESS;
		init();
	}

	private void finishListening(InputUtil.Key key) {
		if (listening != null && key != null) Keys.set(listening, key);
		listening = null;
		init();
	}

	/** Polls for the next key or extra mouse button while a keybind card is listening. */
	private void pollListening() {
		if (listening == null || time - listenStart < 0.12f) return;
		long h = client.getWindow().getHandle();
		for (int code : KEY_CODES) {
			boolean down = GLFW.glfwGetKey(h, code) == GLFW.GLFW_PRESS;
			boolean fresh = down && !keyWas[code];
			keyWas[code] = down;
			if (!fresh || code == GLFW.GLFW_KEY_ESCAPE) continue;
			if (code == GLFW.GLFW_KEY_BACKSPACE || code == GLFW.GLFW_KEY_DELETE) finishListening(InputUtil.UNKNOWN_KEY);
			else finishListening(InputUtil.Type.KEYSYM.createFromCode(code));
			return;
		}
		// middle and side mouse buttons can be keybinds too (left/right are for clicking the menu)
		for (int b = 2; b < mouseWas.length; b++) {
			boolean down = GLFW.glfwGetMouseButton(h, b) == GLFW.GLFW_PRESS;
			boolean fresh = down && !mouseWas[b];
			mouseWas[b] = down;
			if (fresh) {
				finishListening(InputUtil.Type.MOUSE.createFromCode(b));
				return;
			}
		}
	}

	/** Every real GLFW key code (asking GLFW about codes that don't exist logs errors). */
	private static int[] validKeys() {
		List<Integer> out = new ArrayList<>();
		int[][] ranges = {{32, 32}, {39, 39}, {44, 57}, {59, 59}, {61, 61}, {65, 93}, {96, 96}, {161, 162}, {256, 269}, {280, 284}, {290, 314}, {320, 336}, {340, 348}};
		for (int[] r : ranges) for (int c = r[0]; c <= r[1]; c++) out.add(c);
		return out.stream().mapToInt(Integer::intValue).toArray();
	}

	private void open(String id) {
		detail = id;
		page = 0;
		categoryTime = time;
		init();
	}

	private void back() {
		listening = null;
		detail = null;
		page = 0;
		categoryTime = time;
		init();
	}

	private void turnPage(int dir) {
		page = Math.floorMod(page + dir, pages);
		categoryTime = time;
		init();
	}

	/** A colour slider shown as -100..100 (or 0..100), with 0 meaning no change. */
	private UiSlider slider(int w, int h, String title, float min, float max, java.util.function.Supplier<Float> get,
							java.util.function.Consumer<Float> set) {
		return new UiSlider(w, h, title, min, max, 0.01f, get, v -> {
			set.accept(v);
			Grading.markDirty();
		}, v -> {
			int n = Math.round(v * 100);
			return (n > 0 && min < 0 ? "+" : "") + n;
		});
	}

	@Override
	protected void onMouse(int mouseX, int mouseY, boolean leftDown, boolean leftPressed, boolean rightPressed) {
		pollListening();
		boolean dragging = false;
		for (UiSlider s : sliders) {
			dragging |= s.drag(mouseX, mouseY, leftDown, leftPressed);
			if (rightPressed) s.resetIfOver(mouseX, mouseY);
		}
		long now = System.nanoTime();
		float dt = lastPeek == 0 ? 0f : Math.min(0.1f, (now - lastPeek) / 1e9f);
		lastPeek = now;
		peek = Ui.approach(peek, dragging ? 1f : 0f, 10f, dt);
	}

	@Override
	public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
		if ((category == Category.COLOUR || "hud".equals(detail)) && this.client != null && this.client.world != null) {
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
		if (category == c && detail == null) return;
		category = c;
		detail = null;
		listening = null;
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

	/** A live sample of the HUD in the chosen style, under the HUD style settings. */
	private void drawHudPreview(DrawContext ctx, int x, int y, float a) {
		if (a < 0.9f) return;
		Ui.scaled(ctx, "Preview", x, y - 10, 0.75f, 0xFF5C6475, false);
		float sc = Math.max(0.5f, Math.min(1.25f, CoreClient.CONFIG.hudScale));
		ctx.getMatrices().pushMatrix();
		ctx.getMatrices().translate(x, y);
		ctx.getMatrices().scale(sc, sc);
		int px0 = 0;
		String[][] samples = {{"FPS", "240"}, {"CPS", "9 | 3"}, {"REACH", "3.04"}};
		int pad = HudStyle.pad(), lh = HudStyle.lineHeight();
		for (String[] smp : samples) {
			int w = pad * 2 + HudStyle.line(ctx, smp[0], smp[1], 0, 0, false);
			HudStyle.panel(ctx, px0, 0, w, lh);
			HudStyle.line(ctx, smp[0], smp[1], px0 + pad, (lh - 8) / 2, true);
			px0 += w + 4;
		}
		// a key that presses itself so you can see the pressed look
		float pressed = (float) (0.5 + 0.5 * Math.sin(time * 4));
		int fg = HudStyle.key(ctx, px0, 0, 20, 20, pressed);
		Ui.text(ctx, "W", px0 + 7, 6, fg);
		ctx.getMatrices().popMatrix();
	}

	@Override
	public void close() {
		// Esc while picking a key cancels; Esc on a settings page goes back
		if (listening != null) {
			listening = null;
			init();
			return;
		}
		if (detail != null) {
			back();
			return;
		}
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
		String head = detail != null ? DETAIL_TITLES.getOrDefault(detail, "Settings") : category.title;
		int hx = detail != null ? cx + 22 : cx;
		Ui.text(ctx, head, hx, y + 16, Theme.fade(Theme.TEXT, a));
		int on = 0;
		for (UiButton b : cards) if (b.isToggleOn()) on++;
		String count = detail != null ? "settings" : cards.stream().anyMatch(UiButton::isToggle) ? on + " on" : "";
		Ui.text(ctx, count, hx + Ui.width(head) + 8, y + 16, Theme.fade(0xFF5C6475, a));
		if (pages > 1) {
			String pg = (page + 1) + "/" + pages;
			int ax = px + pw - 12 - 64;
			Ui.centered(ctx, pg, ax + 29, y + 15, Theme.fade(0xFF8A93A6, a));
		}
		if ("hud".equals(detail)) drawHudPreview(ctx, cx, y + ph - 34, a);
		String hint = Keys.name(Keys.MENU);
		if (pages <= 1) Ui.scaled(ctx, hint, px + pw - 12 - Math.round(Ui.width(hint) * 0.75f), y + 17, 0.75f, Theme.fade(0xFF5C6475, a), false);
	}
}
