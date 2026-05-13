package org.mewaxdev.eventsmp.config;

import lombok.Getter;
import org.bukkit.configuration.ConfigurationSection;
import org.mewaxdev.eventsmp.EventSMPPlugin;
import org.mewaxdev.eventsmp.api.config.ConfigAPI;
import org.mewaxdev.eventsmp.event.AbstractEvent;
import org.mewaxdev.eventsmp.event.EventType;
import org.mewaxdev.eventsmp.event.EventZone;
import org.mewaxdev.eventsmp.event.types.CrystalFFAEvent;
import org.mewaxdev.eventsmp.event.types.HitTheBlockEvent;
import org.mewaxdev.eventsmp.event.types.KoTHEvent;
import org.mewaxdev.eventsmp.event.types.SwordFFAEvent;

import java.util.ArrayList;
import java.util.List;

public class EventConfig {
    private final EventSMPPlugin plugin;
    @Getter
    private final ConfigAPI configAPI;

    public EventConfig(EventSMPPlugin plugin) {
        this.plugin = plugin;
        java.io.File eventsFile = new java.io.File(plugin.getDataFolder(), "events.yml");
        if (!eventsFile.exists() && plugin.getResource("events.yml") != null) {
            plugin.saveResource("events.yml", false);
        }
        this.configAPI = new ConfigAPI(plugin, "", "events.yml");
    }

    public List<AbstractEvent> loadEvents() {
        List<AbstractEvent> result = new ArrayList<>();
        ConfigurationSection section = configAPI.getConfig().getConfigurationSection("events");
        if (section == null) return result;

        for (String id : section.getKeys(false)) {
            ConfigurationSection es = section.getConfigurationSection(id);
            if (es == null) continue;

            String typeStr = es.getString("type", "KOTH");
            EventType type;
            try { type = EventType.valueOf(typeStr); } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("Type inconnu : " + typeStr);
                continue;
            }

            ConfigurationSection zs = es.getConfigurationSection("zone");
            if (zs == null) { plugin.getLogger().warning("Zone manquante pour : " + id); continue; }

            EventZone zone = EventZone.fromConfig(id, zs);
            if (zone == null) { plugin.getLogger().warning("Zone invalide pour : " + id); continue; }

            int duration = es.getInt("duration", 600);
            List<String> rewards = es.getStringList("rewards");

            AbstractEvent event = switch (type) {
                case KOTH -> new KoTHEvent(id, zone, plugin);
                case HIT_THE_BLOCK -> new HitTheBlockEvent(id, zone, plugin);
                case SWORD_FFA -> new SwordFFAEvent(id, zone, plugin);
                case CRYSTAL_FFA -> new CrystalFFAEvent(id, zone, plugin);
            };

            event.setDuration(duration);
            event.setRewardCommands(rewards);
            result.add(event);
        }

        return result;
    }

    public void saveEvent(AbstractEvent event) {
        var c = configAPI.getConfig();
        String path = "events." + event.getId();
        c.set(path + ".type", event.getType().name());
        c.set(path + ".duration", event.durationSeconds);
        event.getZone().toConfig(c.createSection(path + ".zone"));
        configAPI.save();
    }

    public void deleteEvent(String id) {
        configAPI.getConfig().set("events." + id, null);
        configAPI.save();
    }
}
