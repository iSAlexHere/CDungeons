package net.celestialmc.dungeons.api.event;

import net.celestialmc.dungeons.dungeon.Dungeon;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;
import org.jetbrains.annotations.NotNull;

/** Fired after a player left a zone and their mobs were removed. */
public class DungeonLeaveEvent extends PlayerEvent {

    public enum Reason {
        /** /dungeon leave or a menu action. */
        COMMAND,
        /** Moving to another zone. */
        SWITCH,
        /** Disconnected. */
        QUIT,
        /** Changed world or walked out of the zone radius. */
        LEFT_AREA,
        /** The zone was removed or broken by a reload. */
        RELOAD,
        /** Plugin shutdown or an addon call. */
        PLUGIN
    }

    private final Dungeon dungeon;
    private final Reason reason;

    public DungeonLeaveEvent(@NotNull Player player, @NotNull Dungeon dungeon, @NotNull Reason reason) {
        super(player);
        this.dungeon = dungeon;
        this.reason = reason;
    }

    public @NotNull Dungeon getDungeon() {
        return dungeon;
    }

    public @NotNull Reason getReason() {
        return reason;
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
