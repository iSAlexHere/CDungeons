package es.celestial.celestialdungeons.manager;

import es.celestial.celestialdungeons.CelestialDungeons;
import es.celestial.celestialdungeons.util.Logger;
import es.celestial.celestialdungeons.util.MessageUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;

/**
 * Manager for GUI interfaces
 */
public class GuiManager {

    private final CelestialDungeons plugin;
    private final Map<UUID, String> openGuis;

    public GuiManager(CelestialDungeons plugin) {
        this.plugin = plugin;
        this.openGuis = new HashMap<>();
    }

    /**
     * Load GUI data
     */
    public void load() {
        Logger.debug("GuiManager loaded");
    }

    /**
     * Reload GUI data
     */
    public void reload() {
        Logger.debug("GuiManager reloaded");
    }

    /**
     * Open zones list GUI
     */
    public void openZonesGui(Player player) {
        Inventory inv = Bukkit.createInventory(null, 54, MessageUtil.colorize("&6&lZones"));

        int slot = 0;
        for (es.celestial.celestialdungeons.model.Zone zone : plugin.getZoneManager().getAllZones()) {
            if (!zone.isEnabled()) {
                continue;
            }

            ItemStack item = new ItemStack(Material.DIAMOND_SWORD);
            ItemMeta meta = item.getItemMeta();

            if (meta != null) {
                meta.setDisplayName(MessageUtil.colorize("&e&l" + zone.getDisplayName()));

                List<String> lore = new ArrayList<>();
                lore.add(MessageUtil.colorize("&7" + zone.getDescription()));
                lore.add("");
                lore.add(MessageUtil.colorize("&eStages: &f" + zone.getStages().size()));
                lore.add(MessageUtil.colorize("&eMax Players: &f" + zone.getMaxPlayers()));
                lore.add("");
                lore.add(MessageUtil.colorize("&aClick to join!"));

                meta.setLore(lore);
                item.setItemMeta(meta);
            }

            inv.setItem(slot++, item);

            if (slot >= 54) {
                break;
            }
        }

        player.openInventory(inv);
        openGuis.put(player.getUniqueId(), "zones");

        Logger.debug(player.getName() + " opened zones GUI");
    }

    /**
     * Open boosters GUI
     */
    public void openBoostersGui(Player player) {
        Inventory inv = Bukkit.createInventory(null, 27, MessageUtil.colorize("&6&lActive Boosters"));

        Map<BoosterManager.BoosterType, BoosterManager.Booster> boosters =
            plugin.getBoosterManager().getActiveBoosters(player.getUniqueId());

        int slot = 0;
        for (Map.Entry<BoosterManager.BoosterType, BoosterManager.Booster> entry : boosters.entrySet()) {
            BoosterManager.Booster booster = entry.getValue();

            ItemStack item = new ItemStack(Material.POTION);
            ItemMeta meta = item.getItemMeta();

            if (meta != null) {
                meta.setDisplayName(MessageUtil.colorize("&d&l" + booster.getType().getDisplayName()));

                List<String> lore = new ArrayList<>();
                lore.add(MessageUtil.colorize("&eMultiplier: &f" + booster.getMultiplier() + "x"));
                lore.add(MessageUtil.colorize("&eTime Left: &a" + MessageUtil.formatDuration(booster.getTimeLeft())));

                meta.setLore(lore);
                item.setItemMeta(meta);
            }

            inv.setItem(slot++, item);
        }

        player.openInventory(inv);
        openGuis.put(player.getUniqueId(), "boosters");

        Logger.debug(player.getName() + " opened boosters GUI");
    }

    /**
     * Check if player has GUI open
     */
    public boolean hasGuiOpen(UUID playerId) {
        return openGuis.containsKey(playerId);
    }

    /**
     * Get open GUI type
     */
    public String getOpenGuiType(UUID playerId) {
        return openGuis.get(playerId);
    }

    /**
     * Close GUI for player
     */
    public void closeGui(UUID playerId) {
        openGuis.remove(playerId);
    }

    /**
     * Open rebirth GUI
     */
    public void openRebirthGui(Player player) {
        es.celestial.celestialdungeons.storage.data.EdPlayer edPlayer =
            plugin.getStorageManager().getPlayer(player.getUniqueId());

        if (edPlayer == null) return;

        Inventory inv = Bukkit.createInventory(null, 27, MessageUtil.colorize("&d&l✦ Rebirth Menu"));

        // Info item (slot 4)
        List<String> infoLore = new ArrayList<>();
        infoLore.add("&7");
        infoLore.add("&eRebirths: &f" + edPlayer.getRebirths());
        infoLore.add("&eRebirth Points: &f" + edPlayer.getRebirthPoints());
        infoLore.add("&7");
        infoLore.add("&eMoney: &f$" + String.format("%.0f", edPlayer.getCurrency("money")));
        infoLore.add("&eRequired: &6$" + String.format("%.0f",
            plugin.getRebirthManager().getMoneyRequired(edPlayer.getRebirths())));
        infoLore.add("&7");
        infoLore.add("&6Multipliers:");
        infoLore.add("&eMoney: &f" + String.format("%.2fx",
            plugin.getRebirthManager().getMoneyMultiplier(edPlayer)));

        ItemStack infoItem = createItem(Material.NETHER_STAR, "&d&l✦ &5Rebirth Info", infoLore);
        inv.setItem(4, infoItem);

        // Rebirth button (slot 13)
        List<String> rebirthLore = new ArrayList<>();
        rebirthLore.add("&7");
        double required = plugin.getRebirthManager().getMoneyRequired(edPlayer.getRebirths());
        double current = edPlayer.getCurrency("money");

        if (current >= required) {
            rebirthLore.add("&aYou can rebirth!");
            rebirthLore.add("&7");
            rebirthLore.add("&eClick to rebirth!");
        } else {
            rebirthLore.add("&cYou need more money!");
            rebirthLore.add("&7");
            rebirthLore.add("&eNeed: &6$" + String.format("%.0f", required - current));
        }

        Material rebirthMat = current >= required ? Material.EMERALD : Material.REDSTONE;
        ItemStack rebirthItem = createItem(rebirthMat, "&6&l⟪ REBIRTH ⟫", rebirthLore);
        inv.setItem(13, rebirthItem);

        // Upgrade items (slots 20-23)
        addUpgradeItem(inv, 20, "souls", "&b&lSouls Multiplier", Material.SOUL_SAND, edPlayer);
        addUpgradeItem(inv, 21, "essence", "&d&lEssence Multiplier", Material.DRAGON_BREATH, edPlayer);
        addUpgradeItem(inv, 22, "enchant", "&5&lEnchant Multiplier", Material.ENCHANTED_BOOK, edPlayer);
        addUpgradeItem(inv, 23, "damage", "&c&lDamage Multiplier", Material.DIAMOND_SWORD, edPlayer);

        player.openInventory(inv);
        openGuis.put(player.getUniqueId(), "rebirth");

        Logger.debug(player.getName() + " opened rebirth GUI");
    }

    /**
     * Add upgrade item to rebirth GUI
     */
    private void addUpgradeItem(Inventory inv, int slot, String upgradeType, String name,
                                Material material, es.celestial.celestialdungeons.storage.data.EdPlayer edPlayer) {
        int currentLevel = edPlayer.getRebirthUpgrade(upgradeType);
        int cost = plugin.getRebirthManager().getUpgradeCost(upgradeType, currentLevel);
        double multiplier = plugin.getRebirthManager().getUpgradeMultiplier(edPlayer, upgradeType);
        int points = edPlayer.getRebirthPoints();

        List<String> lore = new ArrayList<>();
        lore.add("&7");
        lore.add("&eCurrent Level: &f" + currentLevel);
        lore.add("&eMultiplier: &f" + String.format("%.2fx", multiplier));
        lore.add("&7");
        lore.add("&eUpgrade Cost: &d" + cost + " Points");
        lore.add("&eYour Points: &f" + points);
        lore.add("&7");

        if (points >= cost) {
            lore.add("&aClick to upgrade!");
        } else {
            lore.add("&cNot enough points!");
        }

        ItemStack item = createItem(material, name, lore);
        inv.setItem(slot, item);
    }

    /**
     * Open companion GUI (Phase 3)
     */
    public void openCompanionGui(Player player) {
        es.celestial.celestialdungeons.storage.data.EdPlayer edPlayer =
            plugin.getStorageManager().getPlayer(player.getUniqueId());

        if (edPlayer == null) return;

        Inventory inv = Bukkit.createInventory(null, 54, MessageUtil.colorize("&e&lCompanions Storage"));

        Map<UUID, es.celestial.celestialdungeons.model.Companion> companions = edPlayer.getCompanions();
        UUID activeId = edPlayer.getActiveCompanion() != null ?
            edPlayer.getActiveCompanion().getCompanionId() : null;

        // Info item (slot 4)
        List<String> infoLore = new ArrayList<>();
        infoLore.add("&7");
        infoLore.add("&eCompanions: &f" + companions.size() + "/" + edPlayer.getCompanionSlots());
        infoLore.add("&eActive Multiplier: &a+" +
            String.format("%.2f", (edPlayer.getCompanionMoneyMultiplier() - 1.0)) + "x Money");
        infoLore.add("&7");
        infoLore.add("&7Companions give you increased");
        infoLore.add("&7money from mob kills!");

        ItemStack infoItem = createItem(Material.BOOK, "&e&lCompanions Info", infoLore);
        inv.setItem(4, infoItem);

        // Add companion slots button (slot 49)
        List<String> slotLore = new ArrayList<>();
        slotLore.add("&7");
        slotLore.add("&eCurrent Slots: &f" + edPlayer.getCompanionSlots());
        slotLore.add("&eCost: &6$" + plugin.getCompanionManager().getUpgradeCost("slot"));
        slotLore.add("&7");
        slotLore.add("&aClick to purchase!");

        ItemStack slotItem = createItem(Material.CHEST, "&6&lBuy Companion Slot", slotLore);
        inv.setItem(49, slotItem);

        // Display companions (slots 10-43)
        int[] displaySlots = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43
        };

        int slotIndex = 0;
        for (es.celestial.celestialdungeons.model.Companion companion : companions.values()) {
            if (slotIndex >= displaySlots.length) break;

            boolean isActive = companion.getCompanionId().equals(activeId);

            List<String> companionLore = new ArrayList<>();
            companionLore.add("&7");
            companionLore.add(companion.getRarity().getDisplayName());
            companionLore.add("&7");
            companionLore.add("&eLevel: &f" + companion.getLevel());
            companionLore.add("&eZone: &f" + companion.getSourceZone() + " (Lv." + companion.getZoneLevel() + ")");
            companionLore.add("&eMultiplier: &a+" + String.format("%.2f", companion.getMoneyMultiplier()) + "x");
            companionLore.add("&7");

            if (isActive) {
                companionLore.add("&a&l✔ ACTIVE");
                companionLore.add("&7Click to deactivate");
            } else {
                companionLore.add("&7Click to activate");
            }

            companionLore.add("&7Shift+Click to select for fusion");
            companionLore.add("&7");
            companionLore.add("&8ID: " + companion.getCompanionId().toString().substring(0, 8));

            // Get material based on companion type
            CompanionManager.CompanionType type = plugin.getCompanionManager()
                .getCompanionTypes().get(companion.getCompanionType());
            Material mat = type != null ? type.iconMaterial : Material.EGG;

            ItemStack companionItem = createItem(mat, companion.getDisplayName(), companionLore);

            // Add glow effect if active
            if (isActive) {
                // Use unbreaking enchantment for glow effect (1.21+ compatible)
                org.bukkit.enchantments.Enchantment unbreaking = org.bukkit.enchantments.Enchantment.getByKey(
                    org.bukkit.NamespacedKey.minecraft("unbreaking")
                );
                if (unbreaking != null) {
                    companionItem.addUnsafeEnchantment(unbreaking, 1);
                }
                ItemMeta meta = companionItem.getItemMeta();
                if (meta != null) {
                    meta.addItemFlags(org.bukkit.inventory.ItemFlag.HIDE_ENCHANTS);
                    companionItem.setItemMeta(meta);
                }
            }

            inv.setItem(displaySlots[slotIndex++], companionItem);
        }

        // Empty slots display
        for (int i = slotIndex; i < Math.min(displaySlots.length, edPlayer.getCompanionSlots()); i++) {
            List<String> emptyLore = new ArrayList<>();
            emptyLore.add("&7This slot is empty!");
            emptyLore.add("&7");
            emptyLore.add("&eHatch companion eggs to fill it!");

            ItemStack emptySlot = createItem(Material.LIGHT_GRAY_STAINED_GLASS_PANE,
                "&7Empty Slot", emptyLore);
            inv.setItem(displaySlots[i], emptySlot);
        }

        player.openInventory(inv);
        openGuis.put(player.getUniqueId(), "companions");

        Logger.debug(player.getName() + " opened companions GUI");
    }

    /**
     * Create item with name and lore
     */
    public ItemStack createItem(Material material, String name, List<String> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();

        if (meta != null) {
            meta.setDisplayName(MessageUtil.colorize(name));

            if (lore != null && !lore.isEmpty()) {
                List<String> coloredLore = new ArrayList<>();
                for (String line : lore) {
                    coloredLore.add(MessageUtil.colorize(line));
                }
                meta.setLore(coloredLore);
            }

            item.setItemMeta(meta);
        }

        return item;
    }
}
