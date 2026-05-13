package org.mewaxdev.eventsmp.lang;

import org.bukkit.ChatColor;
import org.bukkit.configuration.file.YamlConfiguration;
import org.mewaxdev.eventsmp.EventSMPPlugin;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

public class LangManager {
    private final EventSMPPlugin plugin;
    private YamlConfiguration config;

    public LangManager(EventSMPPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        String lang = plugin.getConfig().getString("language", "fr_fr");
        File file = new File(plugin.getDataFolder(), "lang/" + lang + ".lang");
        if (!file.exists()) {
            plugin.saveResource("lang/" + lang + ".lang", false);
        }
        config = YamlConfiguration.loadConfiguration(file);
        InputStream stream = plugin.getResource("lang/" + lang + ".lang");
        if (stream != null) {
            YamlConfiguration defaults = YamlConfiguration.loadConfiguration(
                    new InputStreamReader(stream, StandardCharsets.UTF_8));
            config.setDefaults(defaults);
        }
    }

    public String get(String key, Object... args) {
        String value = config.getString(key, key);
        for (int i = 0; i < args.length; i++) {
            value = value.replace("{" + i + "}", String.valueOf(args[i]));
        }
        return ChatColor.translateAlternateColorCodes('&', value);
    }
}
