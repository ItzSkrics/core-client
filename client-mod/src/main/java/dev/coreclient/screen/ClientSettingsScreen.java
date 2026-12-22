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
	private enum Category { HUD("HUD"), COSMETICS("Cosmetics"), EMOTES("Emotes"), GAMEPLAY("Gameplay"), LOOK("Look");
		final String title; Category(String t) { title = t; } }

	private static Category category = Category.HUD; // remembered while the game runs

	private static final Map<String, String> HUD_DESC = Map.of(
			"fps", "Frames per second", "cps", "Clicks per second", "ping", "Latency on servers",
			"coords", "Your X Y Z position", "direction", "Which way you face", "keystrokes", "WASD, mouse and space",
			"armor", "Armor and durability", "server", "Current server address", "clock", "Real-world time",
			"sprint", "Shows toggle sprint");

	private int px, py, pw, ph, sideW;
	private final List<UiButton> cards = new ArrayList<>();
	private float categoryTime;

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
		int cx = px + sideW + 4, cw = (pw - sideW - 4 - 12 - 6) / 2, ch = 32, gap = 6;
		int cy = py + 40;
		List<UiButton> list = new ArrayList<>();
		switch (category) {
			case HUD -> {
				for (HudModule m : Hud.MODULES) {
					list.add(UiButton.of(0, 0, cw, ch, m.name, () -> cfg.toggle(m.id)).toggle(m::enabled)
							.card(HUD_DESC.getOrDefault(m.id, "")));
				}
			}
			case GAMEPLAY -> {
				list.add(toggle(cw, ch, "Toggle sprint", "Keep sprinting while walking", () -> cfg.toggleSprint, () -> cfg.toggleSprint = !cfg.toggleSprint));
				list.add(toggle(cw, ch, "Zoom", "Hold C to zoom in", () -> cfg.zoom, () -> cfg.zoom = !cfg.zoom));
				list.add(toggle(cw, ch, "Window title", "Shows Core Client in the title", () -> cfg.customTitle, () -> {
					cfg.customTitle = !cfg.customTitle;
					CoreClient.updateTitle();
				}));
			}
			case COSMETICS -> {
				list.add(UiButton.of(0, 0, cw, ch, "Open wardrobe", () -> client.setScreen(new WardrobeScreen(this)))
						.card(client.player != null ? "Preview everything on you" : "Join a world to preview")
						.value(() -> "→"));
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
		for (int i = 0; i < list.size(); i++) {
			UiButton b = list.get(i);
			b.x = cx + (i % 2) * (cw + gap);
			b.y = cy + (i / 2) * (ch + gap);
			cards.add(add(b));
		}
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
				b.alpha = p * open;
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
		Ui.round(ctx, px, y, pw, ph, Theme.fade(0xF20E1117, a));
		Ui.round(ctx, px + 3, y + 3, sideW - 6, ph - 6, Theme.fade(0x0DFFFFFF, a));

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
		String hint = "Right Shift";
		Ui.scaled(ctx, hint, px + pw - 12 - Math.round(Ui.width(hint) * 0.75f), y + 17, 0.75f, Theme.fade(0xFF5C6475, a), false);
	}
}
