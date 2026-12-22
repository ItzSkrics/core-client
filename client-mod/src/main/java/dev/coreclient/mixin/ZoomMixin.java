package dev.coreclient.mixin;

import dev.coreclient.feature.Zoom;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Zoom scales the world FOV (not your hand, and not your FOV setting). */
@Mixin(GameRenderer.class)
public abstract class ZoomMixin {
	@Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
	private void core$zoom(Camera camera, float tickDelta, boolean changingFov, CallbackInfoReturnable<Float> cir) {
		if (!changingFov) return;
		float f = Zoom.factor();
		if (f != 1f) cir.setReturnValue(cir.getReturnValueF() * f);
	}
}
