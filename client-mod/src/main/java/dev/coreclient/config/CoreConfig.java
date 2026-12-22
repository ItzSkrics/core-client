package dev.coreclient.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/** All client settings, saved to config/core-client.json. */
public class CoreConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("core-client.json");

	// General
	public boolean customMenu = true;
	public boolean toggleSprint = false;
	public boolean zoom = true;
	public float zoomLevel = 4f;           // times closer when you start zooming
	public boolean zoomScroll = true;      // mouse wheel zooms further in/out
	public boolean zoomAnimate = true;     // glide in and out
	public boolean zoomSmoothCamera = true;// cinematic camera while zoomed
	public boolean zoomToggle = false;     // press once instead of holding
	public boolean customTitle = true;
	public boolean panorama = true;       // animated world panorama behind the main menu
	public int menuStyle = 0;             // main menu background: 0 liquid metal, 1 panorama, 2 plain

	// Gameplay mods
	public boolean fullbright = false;
	public double savedGamma = 0.5;        // brightness to go back to when fullbright is turned off
	public boolean clearWeather = false;   // no rain or thunder (only for you)
	public boolean timeLockOn = false;     // time changer (only for you)
	public int timeOfDay = 6000;           // 0..24000, 6000 = noon
	public boolean freelook = true;        // look around without turning
	public boolean freelookToggle = false; // press once instead of holding
	public boolean crosshairOn = false;    // custom crosshair
	public int crosshairStyle = 1;         // 1 cross, 2 dot, 3 circle, 4 plus dot
	public int crosshairColor = 0;         // index into Crosshair.COLORS
	public int crosshairSize = 4;          // arm length / radius in pixels
	public int crosshairGap = 2;
	public boolean crosshairOutline = true;
	public boolean hideScoreboard = false;
	public boolean hideEffectIcons = true; // hide vanilla effect icons when the Effects module is on

	// Colour grading: plain sliders, 0 = no change. -1..1 (or 0..1 for sharpness and vignette).
	public boolean grading = true;
	public float colBrightness = 0f, colContrast = 0f, colSaturation = 0f, colVibrance = 0f;
	public float colTemperature = 0f, colTint = 0f, colSharpness = 0f, colVignette = 0f;

	// Cosmetics: one per slot ("" = none). Colours come from your skin (written by the launcher).
	public String cosHead = "";
	public String cosBack = "CAPE";
	public String cosAura = "";
	public String cosTrail = "";
	public int[] cosmeticPalette;          // primary, secondary, accent, dark (RGB), or null

	// Emotes
	public boolean emotes = true;          // hold B for the emote wheel
	public boolean emoteCamera = true;     // switch to front view while emoting
	public boolean emoteStopOnMove = true; // moving or clicking ends the emote
	public boolean emoteBendArms = true;   // arms bend at the elbow while emoting
	public int[] emoteFavorites;           // emote ids on the wheel's first page (up to 8), or null for the defaults

	// Look
	public int accent = 0;          // index into Theme.ACCENTS
	public int hudOpacity = 120;    // 0-255 background alpha for HUD pills
	public int hudStyle = 0;        // HudStyle.Style: Core, Vanilla, Classic, Text only
	public float hudScale = 1f;
	public int hudTextColor = 0;    // index into HudStyle.COLOR_NAMES
	public int hudLabelColor = 6;
	public int hudLabelFormat = 0;  // index into HudStyle.FORMATS
	public boolean textShadow = true;

	// HUD modules on/off, and their positions as screen fractions [x, y]
	public Map<String, Boolean> modules = new LinkedHashMap<>();
	public Map<String, float[]> positions = new LinkedHashMap<>();

	/** Modules that start switched off for a clean first look (players can turn them on). */
	private static final java.util.Set<String> OFF_BY_DEFAULT = java.util.Set.of("coords", "direction", "server", "clock", "memory", "biome", "day", "speed");

	public boolean isOn(String id) {
		Boolean v = modules.get(id);
		return v != null ? v : !OFF_BY_DEFAULT.contains(id);
	}

	public void toggle(String id) {
		modules.put(id, !isOn(id));
		save();
	}

	public static CoreConfig load() {
		try {
			if (Files.exists(FILE)) {
				try (Reader r = Files.newBufferedReader(FILE)) {
					CoreConfig c = GSON.fromJson(r, CoreConfig.class);
					if (c != null) {
						if (c.modules == null) c.modules = new LinkedHashMap<>();
						if (c.positions == null) c.positions = new LinkedHashMap<>();
						return c;
					}
				}
			}
		} catch (Exception e) {
			System.err.println("[Core Client] Could not read config, using defaults: " + e);
		}
		CoreConfig c = new CoreConfig();
		c.save();
		return c;
	}

	public void save() {
		try {
			Files.createDirectories(FILE.getParent());
			try (Writer w = Files.newBufferedWriter(FILE)) {
				GSON.toJson(this, w);
			}
		} catch (Exception e) {
			System.err.println("[Core Client] Could not save config: " + e);
		}
	}
}
