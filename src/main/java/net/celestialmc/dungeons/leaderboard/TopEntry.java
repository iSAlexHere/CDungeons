package net.celestialmc.dungeons.leaderboard;

import java.util.UUID;

/** One row of a cached leaderboard. */
public record TopEntry(UUID uuid, String name, double value) {
}
