package dev.coreclient.mixin;

import dev.coreclient.feature.Features;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Time changer: server time updates don't undo the time you picked (only you see it). */
@Mixin(ClientWorld.class)
public abstract class ClientWorldMixin {
	@ModifyVariable(method = "setTime", at = @At("HEAD"), argsOnly = true, ordinal = 1, require = 0)
	private long core$lockTime(long timeOfDay) {
		long locked = Features.lockedTime();
		return locked >= 0 ? locked : timeOfDay;
	}
}
