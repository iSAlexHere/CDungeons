package net.celestialmc.dungeons.util;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

import java.util.Locale;

/**
 * A location stored by world name, so zones can be loaded before (or without) their world.
 * Serialized as "world,x,y,z[,yaw,pitch]".
 */
public record LocationRef(String world, double x, double y, double z, float yaw, float pitch) {

    public static LocationRef of(Location location) {
        return new LocationRef(location.getWorld().getName(), round(location.getX()), round(location.getY()), round(location.getZ()),
                Math.round(location.getYaw()), Math.round(location.getPitch()));
    }

    private static double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    /** @return the parsed reference or null if the string is empty/invalid */
    public static LocationRef parse(String text) {
        if (text == null || text.isBlank()) return null;
        String[] parts = text.split(",");
        if (parts.length < 4) return null;
        try {
            return new LocationRef(parts[0].trim(), Double.parseDouble(parts[1].trim()), Double.parseDouble(parts[2].trim()),
                    Double.parseDouble(parts[3].trim()),
                    parts.length > 4 ? Float.parseFloat(parts[4].trim()) : 0f,
                    parts.length > 5 ? Float.parseFloat(parts[5].trim()) : 0f);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public String serialize() {
        return String.format(Locale.US, "%s,%.2f,%.2f,%.2f,%.0f,%.0f", world, x, y, z, yaw, pitch);
    }

    /** @return a fresh Location, or null while the world is not loaded */
    public Location toLocation() {
        World bukkitWorld = Bukkit.getWorld(world);
        return bukkitWorld == null ? null : new Location(bukkitWorld, x, y, z, yaw, pitch);
    }

    public double distanceSquared(Location location) {
        double dx = location.getX() - x, dy = location.getY() - y, dz = location.getZ() - z;
        return dx * dx + dy * dy + dz * dz;
    }
}
