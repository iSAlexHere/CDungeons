package net.celestialmc.dungeons.api.event;

import net.celestialmc.dungeons.dungeon.Dungeon;
import net.celestialmc.dungeons.mob.ActiveMob;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

/**
 * Fired when a player kills one of their dungeon mobs, after all core multipliers were applied and
 * before the rewards are given. The rewards map (currency id -> amount) and the xp are editable.
 * Also fired for bosses, as a {@link DungeonBossKillEvent}.
 */
public class DungeonMobKillEvent extends PlayerEvent {

    private final ActiveMob mob;
    private final Dungeon dungeon;
    private final Map<String, Double> rewards;
    private double xp;

    public DungeonMobKillEvent(@NotNull Player player, @NotNull Dungeon dungeon, @NotNull ActiveMob mob,
                               @NotNull Map<String, Double> rewards, double xp) {
        super(player);
        this.dungeon = dungeon;
        this.mob = mob;
        this.rewards = rewards;
        this.xp = xp;
    }

    public @NotNull ActiveMob getMob() {
        return mob;
    }

    public @NotNull Dungeon getDungeon() {
        return dungeon;
    }

    public boolean isBoss() {
        return mob.isBoss();
    }

    /** Mutable map of final rewards. Add, remove or scale entries freely; unknown currencies are ignored. */
    public @NotNull Map<String, Double> getRewards() {
        return rewards;
    }

    public double getReward(@NotNull String currency) {
        return rewards.getOrDefault(currency, 0.0);
    }

    public void setReward(@NotNull String currency, double amount) {
        if (amount <= 0) rewards.remove(currency);
        else rewards.put(currency, amount);
    }

    public double getXp() {
        return xp;
    }

    public void setXp(double xp) {
        this.xp = Math.max(0, xp);
    }

    private static final HandlerList HANDLERS = new HandlerList();

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }
}
