package dev.coreclient.mixin;

import dev.coreclient.CoreClient;
import dev.coreclient.feature.Crosshair;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Custom crosshair, hide scoreboard, and hide vanilla effect icons when the Effects module shows them. */
@Mixin(InGameHud.class)
public abstract class InGameHudMixin {
	@Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true, require = 0)
	private void core$crosshair(DrawContext ctx, RenderTickCounter tick, CallbackInfo ci) {
		if (Crosshair.draw(ctx)) ci.cancel();
	}

	@Inject(method = "renderScoreboardSidebar(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/client/render/RenderTickCounter;)V",
			at = @At("HEAD"), cancellable = true, require = 0)
	private void core$scoreboard(DrawContext ctx, RenderTickCounter tick, CallbackInfo ci) {
		if (CoreClient.CONFIG.hideScoreboard) ci.cancel();
	}

	@Inject(method = "renderStatusEffectOverlay", at = @At("HEAD"), cancellable = true, require = 0)
	private void core$effects(DrawContext ctx, RenderTickCounter tick, CallbackInfo ci) {
		if (CoreClient.CONFIG.hideEffectIcons && CoreClient.CONFIG.isOn("effects")) ci.cancel();
	}
}
