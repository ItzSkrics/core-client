package dev.coreclient.mixin;

import dev.coreclient.emote.Emotes;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** After vanilla poses a player, layer the emote on top. Optional: if this ever fails to apply, emotes just don't animate. */
@Mixin(BipedEntityModel.class)
public abstract class BipedModelMixin {
	@Inject(method = "setAngles(Lnet/minecraft/client/render/entity/state/BipedEntityRenderState;)V", at = @At("TAIL"), require = 0)
	private void core$applyEmote(BipedEntityRenderState state, CallbackInfo ci) {
		if (state instanceof PlayerEntityRenderState player) {
			Emotes.apply((BipedEntityModel<?>) (Object) this, player.id, Emotes.grounded(player));
		}
	}
}
