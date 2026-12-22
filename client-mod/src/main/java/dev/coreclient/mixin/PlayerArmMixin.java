package dev.coreclient.mixin;

import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Safety net: emotes hide the vanilla arms while they draw bendy ones, so make sure your first-person hand is always shown. */
@Mixin(PlayerEntityRenderer.class)
public abstract class PlayerArmMixin {
	@Inject(method = "renderArm", at = @At("HEAD"), require = 0)
	private void core$showArm(MatrixStack matrices, OrderedRenderCommandQueue queue, int light, Identifier skin, ModelPart arm, boolean sleeveVisible, CallbackInfo ci) {
		arm.visible = true;
	}
}
