package net.celestialmc.dungeons.api;

import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * Lets an addon (pets, armor sets, perks, totems...) contribute to the unified multiplier
 * calculation. Register with {@link DungeonsAPI#registerMultiplierProvider}.
 */
@FunctionalInterface
public interface MultiplierProvider {

    /**
     * Called on the main thread on every hit and kill, so it must be fast: read from your own
     * cache, never from a database.
     *
     * @param type "damage", "xp" or a currency id such as "money", "souls", "gems"
     * @return the multiplier to apply; 1.0 means no change, 1.5 means +50%
     */
    double getMultiplier(@NotNull Player player, @NotNull String type);
}
