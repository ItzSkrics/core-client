package dev.coreclient.mixin;

import dev.coreclient.feature.Freelook;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** While freelooking, mouse movement turns the camera, not your player. */
@Mixin(Entity.class)
public abstract class FreelookMixin {
	@Inject(method = "changeLookDirection", at = @At("HEAD"), cancellable = true)
	private void core$freelook(double dx, double dy, CallbackInfo ci) {
		if (Freelook.active && (Object) this == MinecraftClient.getInstance().player) {
			Freelook.turn(dx, dy);
			ci.cancel();
		}
	}
}
