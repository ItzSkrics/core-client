package dev.coreclient.mixin;

import net.minecraft.client.render.GameRenderer;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Colour grading loads its post effect the same way spectating a creeper does. */
@Mixin(GameRenderer.class)
public interface GameRendererInvoker {
	@Invoker("setPostProcessor")
	void core$setPostProcessor(Identifier id);
}
