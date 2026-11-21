package net.celestialmc.dungeons.api.event;

import net.celestialmc.dungeons.dungeon.Dungeon;
import net.celestialmc.dungeons.mob.MobType;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;
import org.jetbrains.annotations.NotNull;

/** Fired before a zone boss spawns for a player. Cancelling keeps the kill counter where it is. */
public class DungeonBossSpawnEvent extends PlayerEvent implements Cancellable {

    private final Dungeon dungeon;
    private final MobType boss;

    public DungeonBossSpawnEvent(@NotNull Player player, @NotNull Dungeon dungeon, @NotNull MobType boss) {
        super(player);
        this.dungeon = dungeon;
        this.boss = boss;
    }

    public @NotNull Dungeon getDungeon() {
        return dungeon;
    }

    public @NotNull MobType getBoss() {
        return boss;
    }

    private boolean cancelled;

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void setCancelled(boolean cancel) {
        this.cancelled = cancel;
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
