package dev.coreclient.screen;

import dev.coreclient.CoreClient;
import dev.coreclient.ui.Anim;
import dev.coreclient.ui.Logo;
import dev.coreclient.ui.LiquidMetal;
import dev.coreclient.ui.LiquidShader;
import dev.coreclient.ui.UiButton;
import dev.coreclient.ui.UiScreen;
import dev.coreclient.ui.Theme;
import dev.coreclient.ui.Ui;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;

/**
 * The Core main menu. The first time it opens: the three pieces fly in and lock together,
 * the triangle core pops in with the theme color, the logo zooms in, the CORE text
 * fades in, then the buttons rise. Coming back to the menu later only plays a short fade.
 */
public class CoreMenuScreen extends UiScreen {
	private static boolean introPlayed;

	private static final float MARK = 50;     // final logo size in GUI px
	private static final float WORD_H = 13;   // wordmark height in GUI px
	private static final int BW = 150, BH = 20, GAP = 5;

	private final boolean intro;

	public CoreMenuScreen() {
		super("Core Client", null);
		intro = !introPlayed;
		introPlayed = true;
	}

	/** Timeline time: with no intro, jump straight to the end. */
	private float t() {
		return intro ? time : 10f;
	}

	private int buttonsTop() {
		return this.height / 2 + 4;
	}

	@Override
	protected void build() {
		int cx = this.width / 2 - BW / 2;
		int y = buttonsTop();
		add(UiButton.of(cx, y, BW, BH, "Singleplayer", () -> client.setScreen(new SelectWorldScreen(this))).primary().metal());
		y += BH + GAP;
		add(UiButton.of(cx, y, BW, BH, "Multiplayer", () -> client.setScreen(new MultiplayerScreen(this))).metal());
		y += BH + GAP;
		int half = (BW - GAP) / 2;
		add(UiButton.of(cx, y, half, BH, "Options", () -> client.setScreen(new OptionsScreen(this, client.options))).metal());
		add(UiButton.of(cx + half + GAP, y, BW - half - GAP, BH, "Core", () -> client.setScreen(new ClientSettingsScreen(this))).metal());
		y += BH + GAP;
		add(UiButton.of(cx, y, BW, BH, "Quit", () -> client.scheduleStop()).metal());
	}

	/** Any of Core's animated backgrounds (they all get the chrome logo). */
	private static boolean liquid() {
		return LiquidShader.active();
	}

	/** Liquid metal (default), or vanilla's rotating world panorama dimmed so the menu stays readable. */
	@Override
	public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
		if (liquid()) {
			float bright = Anim.cubicOut(Anim.seg(t(), 0f, 1.2f));
			// full-resolution GPU shader; the simpler CPU version if the shader can't run
			if (LiquidShader.draw(ctx, this.width, this.height, mouseX, mouseY, bright)) return;
			if (CoreClient.CONFIG.menuStyle == 0 && LiquidMetal.background(ctx, this.width, this.height, bright)) return;
		}
		if (CoreClient.CONFIG.menuStyle == 2) {
			super.renderBackground(ctx, mouseX, mouseY, delta);
			return;
		}
		this.renderPanoramaBackground(ctx, delta);
		ctx.fillGradient(0, 0, this.width, this.height, 0xB80B0D12, 0xE60B0D12);
		// soft vignette towards the edges
		int edge = Math.max(24, this.width / 8);
		ctx.fillGradient(0, this.height - edge, this.width, this.height, 0x000B0D12, 0xC00B0D12);
		ctx.fillGradient(0, 0, this.width, edge, 0xA00B0D12, 0x000B0D12);
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}

	@Override
	protected void animate(float unused) {
		float t = t();
		float fade = intro ? 1f : openProgress();
		int row = 0, lastY = -1;
		for (UiButton b : buttons) {
			if (b.y != lastY) { lastY = b.y; row++; }
			float p = Anim.cubicOut(Anim.seg(t, 1.8f + row * 0.07f, 0.45f));
			b.alpha = p * fade;
			b.slideY = (1f - p) * 10f;
		}
	}

	@Override
	protected void drawContent(DrawContext ctx, int mouseX, int mouseY, float dt) {
		float t = t();
		float fade = intro ? 1f : openProgress();

		// Logo block: mark above wordmark, centered horizontally
		float wordW = WORD_H * Logo.WORD_ASPECT;
		float blockH = MARK + 12 + WORD_H;
		float top = buttonsTop() - 20 - blockH;
		float cx = this.width / 2f, cy = top + MARK / 2f;

		// 1. shards fly in, one after another
		float[] shards = new float[Logo.PIECES];
		for (int i = 0; i < Logo.PIECES; i++) shards[i] = Anim.seg(t, 0.1f + i * 0.09f, 0.55f);
		// 2. the accent star pops in, with a flash of glow
		float core = Anim.seg(t, 0.62f, 0.45f);
		float flash = Anim.seg(t, 0.65f, 0.25f) * (1f - Anim.seg(t, 0.95f, 0.6f));
		float breathe = 0.28f + 0.07f * (float) Math.sin(time * 1.8f);
		float glow = Math.max(flash, core * breathe);
		// 3. the whole logo zooms in
		float zoom = 0.62f + 0.38f * Anim.backOut(Anim.seg(t, 1.0f, 0.55f));
		// 5. once assembled, the logo turns to liquid metal
		float chrome = liquid() ? Anim.cubicOut(Anim.seg(t, 1.25f, 0.6f)) : 0f;
		Logo.mark(ctx, cx, cy, MARK * zoom, shards, core, glow, fade * (1f - chrome));
		if (chrome > 0f && !LiquidMetal.mark(ctx, cx, cy, MARK * zoom, fade * chrome)) {
			Logo.mark(ctx, cx, cy, MARK * zoom, shards, core, glow, fade * chrome);
		}

		// 4. the text fades in underneath
		float text = Anim.cubicOut(Anim.seg(t, 1.45f, 0.5f));
		float wy = top + MARK + 12 + (1f - text) * 5f;
		Logo.wordmark(ctx, cx - wordW / 2f, wy, WORD_H, text * fade * (1f - chrome));
		if (chrome > 0f && !LiquidMetal.wordmark(ctx, cx - wordW / 2f, wy, WORD_H, text * fade * chrome)) {
			Logo.wordmark(ctx, cx - wordW / 2f, wy, WORD_H, text * fade * chrome);
		}

		// Footer
		float foot = Anim.seg(t, 2.1f, 0.5f) * fade;
		if (foot > 0.02f) {
			Ui.text(ctx, "v" + CoreClient.VERSION + "  ·  1.21.11", 8, this.height - 14, Theme.fade(0xFF5C6475, foot));
			String user = client.getSession().getUsername();
			int uw = Ui.width(user);
			int ux = this.width - uw - 8;
			ctx.fill(ux - 8, this.height - 11, ux - 4, this.height - 7, Theme.fade(0xFF4DFFB0, foot));
			Ui.text(ctx, user, ux, this.height - 14, Theme.fade(0xFFC9D0DC, foot));
		}
	}
}
