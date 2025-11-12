package es.celestial.celestialdungeons.listener;

import es.celestial.celestialdungeons.CelestialDungeons;
import es.celestial.celestialdungeons.database.DatabaseManager.PlayerData;
import es.celestial.celestialdungeons.model.CustomSword;
import es.celestial.celestialdungeons.storage.data.EdPlayer;
import es.celestial.celestialdungeons.util.Logger;
import es.celestial.celestialdungeons.util.MessageUtil;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Listener for player events
 */
public class PlayerListener implements Listener {

    private final CelestialDungeons plugin;

    public PlayerListener(CelestialDungeons plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        UUID playerId = player.getUniqueId();

        // Load player data
        PlayerData data = plugin.getDatabaseManager().loadPlayerData(playerId);
        data.setName(player.getName());
        data.setLastSeen(System.currentTimeMillis());
        plugin.getDatabaseManager().savePlayerData(data);

        // Give starter sword if first join (no sword in slot 0)
        ItemStack slotZero = player.getInventory().getItem(0);
        if (slotZero == null || slotZero.getType().isAir()) {
            giveStarterSword(player);
        }

        // Update XP bar
        plugin.getXpBarManager().updateXPBar(player);

        // Load message data
        MessageUtil.load();

        Logger.debug("Player " + player.getName() + " joined (Level: " + data.getLevel() + ")");
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        UUID playerId = player.getUniqueId();

        // Leave zone if in one
        if (plugin.getZoneManager().isInZone(playerId)) {
            plugin.getZoneManager().leaveZone(player);
        }

        // Save player data
        PlayerData data = plugin.getLevelingManager().getPlayerData(playerId);
        if (data != null) {
            data.setLastSeen(System.currentTimeMillis());
            plugin.getDatabaseManager().savePlayerData(data);
        }

        // Clear caches
        plugin.getLevelingManager().clearCache(playerId);
        plugin.getCurrencyManager().clearCache(playerId);
        plugin.getEnchantManager().clearCache(playerId);
        plugin.getBoosterManager().clearBoosters(playerId);
        plugin.getCrystalManager().clearCache(playerId);

        Logger.debug("Player " + player.getName() + " quit");
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        ItemStack item = event.getItem();

        // Check if player right-clicked with an item
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }

        if (item == null || !item.hasItemMeta()) {
            return;
        }

        // Check if it's a companion egg
        if (item.getItemMeta().hasDisplayName() &&
            item.getItemMeta().getDisplayName().contains("Companion Egg")) {

            event.setCancelled(true);

            // Try to open the egg
            plugin.getCompanionManager().openCompanionEgg(player, item);
        }
    }

    /**
     * Give starter sword to player
     */
    private void giveStarterSword(Player player) {
        // Get starter sword from config or default
        String starterSwordId = plugin.getConfig().getString("swords.starter-sword-id", "wooden_starter");

        CustomSword starterSword = plugin.getSwordManager().getSword(starterSwordId);
        if (starterSword == null) {
            // Fallback: create basic wooden sword
            ItemStack basicSword = new ItemStack(Material.WOODEN_SWORD);
            ItemMeta meta = basicSword.getItemMeta();
            if (meta != null) {
                meta.setDisplayName(MessageUtil.colorize("&7Starter Sword"));
                List<String> lore = new ArrayList<>();
                lore.add(MessageUtil.colorize("&7Your main weapon"));
                lore.add(MessageUtil.colorize("&cCannot be dropped or moved!"));
                lore.add(MessageUtil.colorize(""));
                lore.add(MessageUtil.colorize("&eLevel: &f1"));
                lore.add(MessageUtil.colorize("&eXP: &f0/100"));
                meta.setLore(lore);
                basicSword.setItemMeta(meta);
            }
            player.getInventory().setItem(0, basicSword);
        } else {
            // Give custom starter sword
            ItemStack sword = starterSword.toItemStack();
            ItemMeta meta = sword.getItemMeta();
            if (meta != null) {
                List<String> lore = meta.hasLore() ? new ArrayList<>(meta.getLore()) : new ArrayList<>();
                lore.add(MessageUtil.colorize("&cCannot be dropped or moved!"));
                lore.add(MessageUtil.colorize(""));
                lore.add(MessageUtil.colorize("&eLevel: &f1"));
                lore.add(MessageUtil.colorize("&eXP: &f0/100"));
                meta.setLore(lore);
                sword.setItemMeta(meta);
            }
            player.getInventory().setItem(0, sword);
        }

        MessageUtil.sendRaw(player, "&a&l✓ &aYou received your starter sword!");
        Logger.debug("Gave starter sword to " + player.getName());
    }

    /**
     * Prevent dropping sword from slot 0
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerDropItem(PlayerDropItemEvent event) {
        Player player = event.getPlayer();
        ItemStack droppedItem = event.getItemDrop().getItemStack();

        // Check if it's the main sword (slot 0)
        ItemStack mainSword = player.getInventory().getItem(0);
        if (mainSword != null && mainSword.isSimilar(droppedItem)) {
            event.setCancelled(true);
            MessageUtil.sendRaw(player, "&c&l✖ &cYou cannot drop your main sword!");
        }
    }

    /**
     * Prevent moving sword from slot 0
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;

        Player player = (Player) event.getWhoClicked();

        // Prevent removing item from slot 0
        if (event.getSlot() == 0 && event.getClickedInventory() == player.getInventory()) {
            ItemStack item = event.getCurrentItem();
            if (item != null && !item.getType().isAir()) {
                // Allow shift-clicking to move TO slot 0, but not FROM it
                if (event.getClick().isShiftClick() || event.isLeftClick() || event.isRightClick()) {
                    // Check if trying to move away from slot 0
                    if (event.getCursor() == null || event.getCursor().getType().isAir()) {
                        // Trying to pick up from slot 0
                        event.setCancelled(true);
                        MessageUtil.sendRaw(player, "&c&l✖ &cYou cannot move your main sword!");
                        return;
                    }
                }
            }
        }

        // Prevent shift-clicking items INTO slot 0 if there's already a sword there
        if (event.getClick().isShiftClick() && event.getClickedInventory() != player.getInventory()) {
            ItemStack mainSword = player.getInventory().getItem(0);
            if (mainSword != null && !mainSword.getType().isAir()) {
                ItemStack clicked = event.getCurrentItem();
                if (clicked != null && clicked.getType().toString().contains("SWORD")) {
                    // This would try to go to slot 0, prevent it
                    event.setCancelled(true);
                }
            }
        }
    }

    /**
     * Prevent dragging items to/from slot 0
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onInventoryDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;

        Player player = (Player) event.getWhoClicked();

        // Check if slot 0 is involved in the drag
        if (event.getInventorySlots().contains(0)) {
            ItemStack mainSword = player.getInventory().getItem(0);
            if (mainSword != null && !mainSword.getType().isAir()) {
                event.setCancelled(true);
                MessageUtil.sendRaw(player, "&c&l✖ &cYou cannot modify your main sword slot!");
            }
        }
    }
}
