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
	public boolean customTitle = true;

	// Look
	public int accent = 0;          // index into Theme.ACCENTS
	public int hudOpacity = 120;    // 0-255 background alpha for HUD pills
	public boolean textShadow = true;

	// HUD modules on/off, and their positions as screen fractions [x, y]
	public Map<String, Boolean> modules = new LinkedHashMap<>();
	public Map<String, float[]> positions = new LinkedHashMap<>();

	public boolean isOn(String id) {
		return modules.getOrDefault(id, true);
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
