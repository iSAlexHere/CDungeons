package net.celestialmc.dungeons.api.event;

import net.celestialmc.dungeons.dungeon.Dungeon;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;
import org.jetbrains.annotations.NotNull;

/** Fired before a player enters a zone (requirements already passed, unlock cost not yet charged). */
public class DungeonEnterEvent extends PlayerEvent implements Cancellable {

    private final Dungeon dungeon;

    public DungeonEnterEvent(@NotNull Player player, @NotNull Dungeon dungeon) {
        super(player);
        this.dungeon = dungeon;
    }

    public @NotNull Dungeon getDungeon() {
        return dungeon;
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
