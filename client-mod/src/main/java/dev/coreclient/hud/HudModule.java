package dev.coreclient.hud;

import dev.coreclient.CoreClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/** One movable HUD element. Position is stored as a fraction of the screen size. */
public abstract class HudModule {
	public final String id;
	public final String name;
	private final float defX, defY;

	/** Bounds from the last frame, used for clamping and the HUD editor. */
	public int x, y, w = 40, h = 12;

	protected HudModule(String id, String name, float defX, float defY) {
		this.id = id;
		this.name = name;
		this.defX = defX;
		this.defY = defY;
	}

	public boolean enabled() {
		return CoreClient.CONFIG.isOn(id);
	}

	public float[] pos() {
		return CoreClient.CONFIG.positions.computeIfAbsent(id, k -> new float[]{defX, defY});
	}

	public void resetPos() {
		CoreClient.CONFIG.positions.put(id, new float[]{defX, defY});
	}

	/** Work out the on-screen position from the stored fraction, clamped to the screen. */
	public void layout(int screenW, int screenH) {
		float[] p = pos();
		x = Math.max(0, Math.min(screenW - w, Math.round(p[0] * screenW)));
		y = Math.max(0, Math.min(screenH - h, Math.round(p[1] * screenH)));
	}

	/** Whether there is anything to show right now (e.g. ping only on servers). */
	public boolean visible(MinecraftClient client, boolean editor) {
		return true;
	}

	/** Draw at (x, y) and update w/h to the drawn size. */
	public abstract void render(DrawContext ctx, MinecraftClient client, float dt, boolean editor);
}
