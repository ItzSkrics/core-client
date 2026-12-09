package dev.coreclient.mixin;

import dev.coreclient.CoreClient;
import dev.coreclient.screen.CoreMenuScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Swaps the vanilla title screen for the Core menu whenever the game opens it. */
@Mixin(MinecraftClient.class)
public abstract class MinecraftClientMixin {
	@ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
	private Screen core$replaceTitleScreen(Screen screen) {
		if (screen instanceof TitleScreen && CoreClient.CONFIG.customMenu) {
			return new CoreMenuScreen();
		}
		return screen;
	}
}
