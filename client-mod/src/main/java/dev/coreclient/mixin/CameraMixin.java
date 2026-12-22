package dev.coreclient.mixin;

import dev.coreclient.feature.Freelook;
import net.minecraft.client.render.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Freelook: the camera uses its own angles (the third-person orbit follows them too). */
@Mixin(Camera.class)
public abstract class CameraMixin {
	@ModifyVariable(method = "setRotation", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private float core$yaw(float yaw) {
		return Freelook.active ? Freelook.yaw : yaw;
	}

	@ModifyVariable(method = "setRotation", at = @At("HEAD"), argsOnly = true, ordinal = 1)
	private float core$pitch(float pitch) {
		return Freelook.active ? Freelook.pitch : pitch;
	}
}
