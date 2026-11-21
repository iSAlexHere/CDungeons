package net.celestialmc.dungeons.api.event;

import net.celestialmc.dungeons.dungeon.Dungeon;
import net.celestialmc.dungeons.mob.ActiveMob;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

/**
 * Fired when a player kills their zone boss. It is a {@link DungeonMobKillEvent}, so listeners of
 * the parent event receive boss kills too (check {@link #isBoss()}).
 */
public class DungeonBossKillEvent extends DungeonMobKillEvent {

    public DungeonBossKillEvent(@NotNull Player player, @NotNull Dungeon dungeon, @NotNull ActiveMob mob,
                                @NotNull Map<String, Double> rewards, double xp) {
        super(player, dungeon, mob, rewards, xp);
    }
}
