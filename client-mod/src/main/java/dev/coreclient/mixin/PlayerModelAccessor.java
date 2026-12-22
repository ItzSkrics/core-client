package dev.coreclient.mixin;

import net.minecraft.client.render.entity.model.PlayerEntityModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Slim (Alex) or wide (Steve) arms, so bent arms use the right size. */
@Mixin(PlayerEntityModel.class)
public interface PlayerModelAccessor {
	@Accessor("thinArms")
	boolean core$thinArms();
}
