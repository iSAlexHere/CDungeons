package es.celestial.celestialdungeons.event;

import es.celestial.celestialdungeons.model.CustomEnchant;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;

/**
 * Event fired when a custom enchantment activates
 */
public class EnchantActivateEvent extends CelestialDungeonsEvent implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();
    private boolean cancelled = false;

    private final Player player;
    private final CustomEnchant enchant;
    private final int level;

    public EnchantActivateEvent(Player player, CustomEnchant enchant, int level) {
        this.player = player;
        this.enchant = enchant;
        this.level = level;
    }

    public Player getPlayer() {
        return player;
    }

    public CustomEnchant getEnchant() {
        return enchant;
    }

    public int getLevel() {
        return level;
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void setCancelled(boolean cancel) {
        this.cancelled = cancel;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
