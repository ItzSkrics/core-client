package dev.coreclient;

import dev.coreclient.config.CoreConfig;
import dev.coreclient.cosmetic.Cosmetics;
import dev.coreclient.emote.Emotes;
import dev.coreclient.feature.Features;
import dev.coreclient.hud.Hud;
import dev.coreclient.screen.ClientSettingsScreen;
import dev.coreclient.screen.WardrobeScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public class CoreClient implements ClientModInitializer {
	public static final String MOD_ID = "core-client";
	public static final CoreConfig CONFIG = CoreConfig.load();
	public static final String VERSION = FabricLoader.getInstance().getModContainer(MOD_ID)
			.map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("1.0.0");

	private static int titleTimer;

	@Override
	public void onInitializeClient() {
		dev.coreclient.feature.Keys.init();
		Emotes.init();
		dev.coreclient.feature.Combat.init();
		Cosmetics.init();
		HudElementRegistry.addLast(Identifier.of("core-client", "hud"), (ctx, tick) -> Hud.render(ctx, false));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			Features.tick(client);
			Emotes.tick(client);
			Cosmetics.tick(client);
			// vanilla resets the title on world/screen changes; keep ours applied
			if (++titleTimer >= 40) {
				titleTimer = 0;
				updateTitle();
			}
		});

		ClientLifecycleEvents.CLIENT_STOPPING.register(Features::stopZoom);
		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> updateTitle());

		// "Core" button in the pause menu
		ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
			if (screen instanceof GameMenuScreen) {
				Screens.getButtons(screen).add(ButtonWidget.builder(Text.literal("Core"),
						b -> client.setScreen(new ClientSettingsScreen(screen))).dimensions(6, 6, 60, 20).build());
				Screens.getButtons(screen).add(ButtonWidget.builder(Text.literal("Wardrobe"),
						b -> client.setScreen(new WardrobeScreen(screen))).dimensions(70, 6, 70, 20).build());
			}
			updateTitle();
		});
	}

	public static void updateTitle() {
		if (!CONFIG.customTitle) return;
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.getWindow() != null) {
			client.getWindow().setTitle("Core Client " + VERSION + " | 1.21.11");
		}
	}
}
