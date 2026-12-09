package dev.coreclient.screen;

import dev.coreclient.CoreClient;
import dev.coreclient.config.CoreConfig;
import dev.coreclient.hud.Hud;
import dev.coreclient.hud.HudModule;
import dev.coreclient.ui.Anim;
import dev.coreclient.ui.Logo;
import dev.coreclient.ui.UiButton;
import dev.coreclient.ui.UiScreen;
import dev.coreclient.ui.Theme;
import dev.coreclient.ui.Ui;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;

/** Core settings: HUD modules on the left, client options on the right. */
public class ClientSettingsScreen extends UiScreen {
	private int panelX, panelY, panelW, panelH, colW;

	public ClientSettingsScreen(Screen parent) {
		super("Core Settings", parent);
	}

	@Override
	protected void build() {
		CoreConfig cfg = CoreClient.CONFIG;
		int rowH = 18, gap = 3;
		colW = 128;
		int hudRows = (Hud.MODULES.size() + 1) / 2;
		int rows = Math.max(hudRows, 8);
		panelW = colW * 3 + 12 * 2 + 4 + 14;
		panelH = 48 + rows * (rowH + gap) + 32;
		panelX = this.width / 2 - panelW / 2;
		panelY = Math.max(4, this.height / 2 - panelH / 2);

		int lx = panelX + 12, rx = panelX + 12 + colW * 2 + 4 + 14;
		int y = panelY + 48;

		for (int i = 0; i < Hud.MODULES.size(); i++) {
			HudModule m = Hud.MODULES.get(i);
			int col = i / hudRows, row = i % hudRows;
			add(UiButton.of(lx + col * (colW + 4), y + row * (rowH + gap), colW, rowH, m.name,
					() -> cfg.toggle(m.id)).toggle(m::enabled));
		}

		y = panelY + 48;
		add(UiButton.of(rx, y, colW, rowH, "Custom main menu", () -> {
			cfg.customMenu = !cfg.customMenu;
			cfg.save();
		}).toggle(() -> cfg.customMenu));
		y += rowH + gap;
		add(UiButton.of(rx, y, colW, rowH, "Toggle sprint", () -> {
			cfg.toggleSprint = !cfg.toggleSprint;
			cfg.save();
		}).toggle(() -> cfg.toggleSprint));
		y += rowH + gap;
		add(UiButton.of(rx, y, colW, rowH, "Zoom (hold C)", () -> {
			cfg.zoom = !cfg.zoom;
			cfg.save();
		}).toggle(() -> cfg.zoom));
		y += rowH + gap;
		add(UiButton.of(rx, y, colW, rowH, "Text shadow", () -> {
			cfg.textShadow = !cfg.textShadow;
			cfg.save();
		}).toggle(() -> cfg.textShadow));
		y += rowH + gap;
		add(UiButton.of(rx, y, colW, rowH, "Window title", () -> {
			cfg.customTitle = !cfg.customTitle;
			cfg.save();
			CoreClient.updateTitle();
		}).toggle(() -> cfg.customTitle));
		y += rowH + gap;
		add(new UiButton(rx, y, colW, rowH, () -> "Accent: " + Theme.accentName(), () -> {
			cfg.accent = Math.floorMod(cfg.accent + 1, Theme.ACCENTS.length);
			cfg.save();
		}));
		y += rowH + gap;
		add(new UiButton(rx, y, colW, rowH, () -> "HUD background: " + Math.round(cfg.hudOpacity / 2.55f) + "%", () -> {
			int[] steps = {0, 60, 120, 180, 230};
			int next = steps[0];
			for (int s : steps) if (s > cfg.hudOpacity) { next = s; break; }
			cfg.hudOpacity = next;
			cfg.save();
		}));
		y += rowH + gap;
		add(UiButton.of(rx, y, colW, rowH, "Edit HUD layout", () -> client.setScreen(new HudEditorScreen(this))));

		int by = panelY + panelH - 26;
		add(UiButton.of(panelX + panelW / 2 - 50, by, 100, 18, "Done", this::close).primary());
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
		int py = Math.round(panelY + (1f - a) * 6f);
		Ui.round(ctx, panelX, py, panelW, panelH, Theme.fade(Theme.PANEL, a));

		// header: logo mark + title
		Logo.mark(ctx, panelX + 19, py + 16, 16, a);
		Ui.text(ctx, "Core", panelX + 31, py + 13, Theme.fade(Theme.TEXT, a));
		String hint = "Right Shift in-game";
		Ui.text(ctx, hint, panelX + panelW - 12 - Ui.width(hint), py + 13, Theme.fade(0xFF5C6475, a));
		ctx.fill(panelX + 12, py + 31, panelX + panelW - 12, py + 32, Theme.fade(0x14FFFFFF, a));

		Ui.text(ctx, "HUD", panelX + 12, py + 36, Theme.fade(0xFF5C6475, a));
		Ui.text(ctx, "CLIENT", panelX + 12 + colW * 2 + 4 + 14, py + 36, Theme.fade(0xFF5C6475, a));
	}
}
