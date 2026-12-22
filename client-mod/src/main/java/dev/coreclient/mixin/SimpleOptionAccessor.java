package dev.coreclient.mixin;

import net.minecraft.client.option.SimpleOption;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Fullbright needs a brightness above the slider's 100%, which the normal setter refuses. */
@Mixin(SimpleOption.class)
public interface SimpleOptionAccessor {
	@Accessor("value")
	void core$setRaw(Object value);
}
