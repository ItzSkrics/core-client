package dev.coreclient.mixin;

import dev.coreclient.feature.Zoom;
import net.minecraft.client.Mouse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Scroll while zoomed to zoom further in or out instead of changing hotbar slot. */
@Mixin(Mouse.class)
public abstract class MouseScrollMixin {
	@Inject(method = "onMouseScroll", at = @At("HEAD"), cancellable = true, require = 0)
	private void core$zoomScroll(long window, double horizontal, double vertical, CallbackInfo ci) {
		if (Zoom.scroll(vertical)) ci.cancel();
	}
}
