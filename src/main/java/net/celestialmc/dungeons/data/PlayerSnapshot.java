package net.celestialmc.dungeons.data;

import java.util.Map;
import java.util.UUID;

/**
 * Immutable copy of a {@link PlayerData}, taken on the main thread and handed to the database
 * thread. This is what makes async saving safe: the writer never touches live, mutable state.
 */
public record PlayerSnapshot(UUID uuid, String name, int level, double xp, int rebirths, double rebirthPoints,
                             long kills, long bossKills, Map<String, Double> balances, Map<String, Integer> enchants,
                             String extra) {
}
