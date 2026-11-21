package net.celestialmc.dungeons.util;

import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachmentInfo;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Resolves numeric permission nodes such as {@code dungeons.multiplier.money.2.5} or
 * {@code dungeons.autofight.range.12}. Scanning effective permissions is too slow to do on every
 * kill, so results are cached per player for a few seconds.
 */
public final class PermissionCache {

    private static final long TTL_MS = 10_000L;

    private record Entry(double value, long expires) {
    }

    private final Map<UUID, Map<String, Entry>> cache = new HashMap<>();

    public double highest(Player player, String prefix, double def) {
        return resolve(player, prefix, def, true);
    }

    public double lowest(Player player, String prefix, double def) {
        return resolve(player, prefix, def, false);
    }

    private double resolve(Player player, String prefix, double def, boolean highest) {
        long now = System.currentTimeMillis();
        Map<String, Entry> entries = cache.computeIfAbsent(player.getUniqueId(), id -> new HashMap<>());
        String cacheKey = (highest ? "+" : "-") + prefix;
        Entry cached = entries.get(cacheKey);
        if (cached != null && cached.expires > now) return Double.isNaN(cached.value) ? def : cached.value;

        double best = Double.NaN;
        for (PermissionAttachmentInfo info : player.getEffectivePermissions()) {
            if (!info.getValue()) continue;
            String node = info.getPermission();
            if (!node.startsWith(prefix)) continue;
            try {
                double value = Double.parseDouble(node.substring(prefix.length()));
                if (Double.isNaN(best) || (highest ? value > best : value < best)) best = value;
            } catch (NumberFormatException ignored) {
                // not a numeric node (e.g. a wildcard), skip it
            }
        }
        entries.put(cacheKey, new Entry(best, now + TTL_MS));
        return Double.isNaN(best) ? def : best;
    }

    public void invalidate(UUID uuid) {
        cache.remove(uuid);
    }
}
