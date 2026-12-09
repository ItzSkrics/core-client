package dev.coreclient.screen;

import dev.coreclient.CoreClient;
import dev.coreclient.hud.Hud;
import dev.coreclient.hud.HudModule;
import dev.coreclient.ui.UiButton;
import dev.coreclient.ui.UiScreen;
import dev.coreclient.ui.Theme;
import dev.coreclient.ui.Ui;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;

/** Drag HUD modules around. Right-click a module to hide/show it. */
public class HudEditorScreen extends UiScreen {
	private static final int SNAP = 4;
	private HudModule dragging;
	private int offX, offY;
	private boolean snappedX, snappedY;

	public HudEditorScreen(Screen parent) {
		super("Edit HUD", parent);
	}

	@Override
	protected void build() {
		int cx = this.width / 2;
		int cy = this.height / 2;
		add(UiButton.of(cx - 82, cy + 14, 80, 20, "Reset", () -> {
			for (HudModule m : Hud.MODULES) m.resetPos();
			CoreClient.CONFIG.save();
		}));
		add(UiButton.of(cx + 2, cy + 14, 80, 20, "Done", this::close).primary());
	}

	@Override
	public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
		ctx.fill(0, 0, this.width, this.height, client.world != null ? 0x40000000 : 0xFF10131A);
	}

	@Override
	protected void drawContent(DrawContext ctx, int mouseX, int mouseY, float dt) {
		int accent = Theme.accent();
		// center guides (brighter while snapped)
		ctx.fill(this.width / 2, 0, this.width / 2 + 1, this.height, Theme.withAlpha(accent, snappedX ? 160 : 30));
		ctx.fill(0, this.height / 2, this.width, this.height / 2 + 1, Theme.withAlpha(accent, snappedY ? 160 : 30));

		Ui.centered(ctx, "Drag to move  •  Right-click to hide/show", this.width / 2, this.height / 2 - 6, Theme.TEXT_DIM);

		Hud.render(ctx, true);

		for (HudModule m : Hud.MODULES) {
			if (m.w <= 0) continue;
			boolean over = isOver(m, mouseX, mouseY);
			if (over || m == dragging) {
				Ui.outline(ctx, m.x - 1, m.y - 1, m.w + 2, m.h + 2, accent);
				Ui.text(ctx, m.name + (m.enabled() ? "" : " (hidden)"), m.x, m.y - 10 < 0 ? m.y + m.h + 2 : m.y - 10, Theme.TEXT);
			} else {
				Ui.outline(ctx, m.x - 1, m.y - 1, m.w + 2, m.h + 2, 0x30FFFFFF);
			}
		}
	}

	private static boolean isOver(HudModule m, double mx, double my) {
		return mx >= m.x && my >= m.y && mx < m.x + m.w && my < m.y + m.h;
	}

	@Override
	protected void onMouse(int mouseX, int mouseY, boolean leftDown, boolean leftPressed, boolean rightPressed) {
		boolean overButton = buttons.stream().anyMatch(b -> b.isOver(mouseX, mouseY));

		if (leftPressed && !overButton) {
			for (int i = Hud.MODULES.size() - 1; i >= 0; i--) {
				HudModule m = Hud.MODULES.get(i);
				if (m.w > 0 && isOver(m, mouseX, mouseY)) {
					dragging = m;
					offX = mouseX - m.x;
					offY = mouseY - m.y;
					break;
				}
			}
		}
		if (rightPressed) {
			for (HudModule m : Hud.MODULES) {
				if (m.w > 0 && isOver(m, mouseX, mouseY)) {
					CoreClient.CONFIG.toggle(m.id);
					break;
				}
			}
		}

		if (dragging != null) {
			if (!leftDown) {
				dragging = null;
				snappedX = snappedY = false;
				CoreClient.CONFIG.save();
				return;
			}
			int nx = Math.max(0, Math.min(this.width - dragging.w, mouseX - offX));
			int ny = Math.max(0, Math.min(this.height - dragging.h, mouseY - offY));
			// snap module center to screen center lines
			snappedX = Math.abs(nx + dragging.w / 2 - this.width / 2) <= SNAP;
			snappedY = Math.abs(ny + dragging.h / 2 - this.height / 2) <= SNAP;
			if (snappedX) nx = this.width / 2 - dragging.w / 2;
			if (snappedY) ny = this.height / 2 - dragging.h / 2;
			float[] p = dragging.pos();
			p[0] = nx / (float) this.width;
			p[1] = ny / (float) this.height;
		}
	}

	@Override
	public boolean shouldPause() {
		return false;
	}
}
