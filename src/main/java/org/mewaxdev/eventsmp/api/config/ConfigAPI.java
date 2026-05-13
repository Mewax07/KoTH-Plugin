package org.mewaxdev.eventsmp.api.config;

import lombok.Getter;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.io.IOException;

public class ConfigAPI {
	@Getter
	private final Plugin plugin;
	@Getter
	private final File file;
	@Getter
	private FileConfiguration config;

	public ConfigAPI(Plugin plugin, String relativePath, String fileName) {
		this.plugin = plugin;

		File folder = new File(plugin.getDataFolder(), relativePath);
		if (!folder.exists()) {
			folder.mkdirs();
		}

		this.file = new File(folder, fileName);

		if (!file.exists()) {
			try {
				file.createNewFile();
			} catch (IOException e) {
				plugin.getLogger().warning("Failed to create config file: " + file.getPath());
			}
		}

		reload();
	}

	public void reload() {
		this.config = YamlConfiguration.loadConfiguration(file);
	}

	public void save() {
		try {
			config.save(file);
		} catch (IOException e) {
			plugin.getLogger().warning("Failed to save config: " + file.getPath());
		}
	}
}
