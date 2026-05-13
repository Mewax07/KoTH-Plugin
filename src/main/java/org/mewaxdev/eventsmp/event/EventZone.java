package org.mewaxdev.eventsmp.event;

import org.bukkit.Location;
import org.bukkit.World;

public class EventZone {
    private final String name;
    private final Location min;
    private final Location max;

    public EventZone(String name, Location min, Location max) {
        this.name = name;
        this.min = min;
        this.max = max;
    }

    public boolean contains(Location loc) {
        World w = min.getWorld();
        if (w == null || !w.equals(loc.getWorld())) return false;

        double x = loc.getX(), y = loc.getY(), z = loc.getZ();
        return x >= Math.min(min.getX(), max.getX()) && x <= Math.max(min.getX(), max.getX())
            && y >= Math.min(min.getY(), max.getY()) && y <= Math.max(min.getY(), max.getY())
            && z >= Math.min(min.getZ(), max.getZ()) && z <= Math.max(min.getZ(), max.getZ());
    }

    public Location getCenter() {
        return new Location(
            min.getWorld(),
            (min.getX() + max.getX()) / 2,
            (min.getY() + max.getY()) / 2,
            (min.getZ() + max.getZ()) / 2
        );
    }

    public String getName() { return name; }
    public Location getMin() { return min; }
    public Location getMax() { return max; }

    public static EventZone fromConfig(String name, org.bukkit.configuration.ConfigurationSection s) {
        Location min = deserializeLoc(s.getConfigurationSection("min"));
        Location max = deserializeLoc(s.getConfigurationSection("max"));
        if (min == null || max == null) return null;
        return new EventZone(name, min, max);
    }

    public void toConfig(org.bukkit.configuration.ConfigurationSection s) {
        serializeLoc(s.createSection("min"), min);
        serializeLoc(s.createSection("max"), max);
    }

    private static Location deserializeLoc(org.bukkit.configuration.ConfigurationSection s) {
        if (s == null) return null;
        World w = org.bukkit.Bukkit.getWorld(s.getString("world", "world"));
        if (w == null) return null;
        return new Location(w, s.getDouble("x"), s.getDouble("y"), s.getDouble("z"));
    }

    private static void serializeLoc(org.bukkit.configuration.ConfigurationSection s, Location l) {
        s.set("world", l.getWorld() != null ? l.getWorld().getName() : "world");
        s.set("x", l.getX()); s.set("y", l.getY()); s.set("z", l.getZ());
    }
}