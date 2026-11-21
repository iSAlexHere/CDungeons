package net.celestialmc.dungeons.sword;

import net.celestialmc.dungeons.CelestialDungeons;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerArmorStandManipulateEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.ItemStack;

import java.util.Iterator;

/** Keeps the sword bound to its owner: no dropping, no containers, no item frames, kept on death. */
public final class SwordListener implements Listener {

    private final CelestialDungeons plugin;

    public SwordListener(CelestialDungeons plugin) {
        this.plugin = plugin;
    }

    private boolean isSword(ItemStack item) {
        return plugin.swords().isSword(item);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        if (isSword(event.getItemDrop().getItemStack())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        boolean involved = isSword(event.getCurrentItem()) || isSword(event.getCursor())
                || (event.getClick() == ClickType.NUMBER_KEY && isSword(player.getInventory().getItem(event.getHotbarButton())))
                || (event.getClick() == ClickType.SWAP_OFFHAND && isSword(player.getInventory().getItemInOffHand()));
        if (!involved) return;

        // Strict mode: the sword cannot be moved at all.
        if (plugin.getConfig().getBoolean("sword.lock-slot", false)) {
            event.setCancelled(true);
            return;
        }
        // Otherwise it may only be rearranged inside the player's own storage/hotbar, and only while
        // no container is open (CRAFTING is the type of the plain player inventory view).
        boolean ownInventoryOnly = event.getView().getTopInventory().getType() == InventoryType.CRAFTING;
        boolean storageSlot = event.getSlotType() == InventoryType.SlotType.CONTAINER
                || event.getSlotType() == InventoryType.SlotType.QUICKBAR;
        boolean dropping = event.getClick() == ClickType.DROP || event.getClick() == ClickType.CONTROL_DROP
                || event.getClick() == ClickType.WINDOW_BORDER_LEFT || event.getClick() == ClickType.WINDOW_BORDER_RIGHT;
        if (!ownInventoryOnly || !storageSlot || dropping || event.getClickedInventory() == null
                || event.getClick() == ClickType.SWAP_OFFHAND) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onDrag(InventoryDragEvent event) {
        if (!isSword(event.getOldCursor())) return;
        if (plugin.getConfig().getBoolean("sword.lock-slot", false)
                || event.getView().getTopInventory().getType() != InventoryType.CRAFTING) {
            event.setCancelled(true);
            return;
        }
        // In the plain inventory view raw slots 0-8 are crafting/armor and 45 is the offhand.
        for (int raw : event.getRawSlots()) {
            if (raw < 9 || raw > 44) {
                event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onSwap(PlayerSwapHandItemsEvent event) {
        if (isSword(event.getMainHandItem()) || isSword(event.getOffHandItem())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onInteractEntity(PlayerInteractEntityEvent event) {
        // Item frames, allays and similar would take the item out of the player's hand.
        if (isSword(event.getPlayer().getInventory().getItem(event.getHand()))) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onArmorStand(PlayerArmorStandManipulateEvent event) {
        if (isSword(event.getPlayerItem())) event.setCancelled(true);
    }

    /** The sword never drops on death; it is handed back on respawn by the server. */
    @EventHandler(priority = EventPriority.HIGH)
    public void onDeath(PlayerDeathEvent event) {
        if (event.getKeepInventory()) return;
        for (Iterator<ItemStack> iterator = event.getDrops().iterator(); iterator.hasNext(); ) {
            ItemStack item = iterator.next();
            if (isSword(item)) {
                iterator.remove();
                event.getItemsToKeep().add(item);
            }
        }
    }
}
