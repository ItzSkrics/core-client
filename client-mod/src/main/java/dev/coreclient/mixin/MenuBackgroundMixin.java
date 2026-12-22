package dev.coreclient.mixin;

import dev.coreclient.CoreClient;
import dev.coreclient.ui.LiquidShader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Core's animated background behind every menu (Singleplayer, Multiplayer, Options, loading screens...) instead of the panorama. */
@Mixin(Screen.class)
public abstract class MenuBackgroundMixin {
	@Inject(method = "renderPanoramaBackground", at = @At("HEAD"), cancellable = true, require = 0)
	private void core$liquid(DrawContext ctx, float delta, CallbackInfo ci) {
		if (!LiquidShader.active()) return;
		MinecraftClient c = MinecraftClient.getInstance();
		Screen self = (Screen) (Object) this;
		int ww = Math.max(1, c.getWindow().getWidth()), wh = Math.max(1, c.getWindow().getHeight());
		int mx = (int) (c.mouse.getX() * self.width / ww), my = (int) (c.mouse.getY() * self.height / wh);
		if (LiquidShader.draw(ctx, self.width, self.height, mx, my, 1f)) ci.cancel();
	}
}
