package es.celestial.celestialdungeons.manager;

import es.celestial.celestialdungeons.CelestialDungeons;
import es.celestial.celestialdungeons.model.Companion;
import es.celestial.celestialdungeons.model.Companion.CompanionRarity;
import es.celestial.celestialdungeons.storage.data.EdPlayer;
import es.celestial.celestialdungeons.util.Logger;
import es.celestial.celestialdungeons.util.MessageUtil;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;

/**
 * Manager for Companion System
 * Based on EnchantedMC Dungeons wiki - "Main source of money multiplier"
 */
public class CompanionManager {

    private final CelestialDungeons plugin;
    private final boolean enabled;
    private final double eggDropChance;
    private final Map<String, CompanionType> companionTypes;

    // Upgrade costs
    private final int fusionCost; // Cost to fuse two companions
    private final Map<String, Integer> upgradeCosts; // slot, multiplier, etc

    public CompanionManager(CelestialDungeons plugin) {
        this.plugin = plugin;
        FileConfiguration config = plugin.getConfig();

        this.enabled = config.getBoolean("companions.enabled", true);
        this.eggDropChance = config.getDouble("companions.egg-drop-chance", 0.1);
        this.fusionCost = config.getInt("companions.fusion-cost", 1000);

        this.companionTypes = new HashMap<>();
        this.upgradeCosts = new HashMap<>();

        // Load companion types from config
        loadCompanionTypes();
        loadUpgradeCosts();
    }

    /**
     * Load companion types from config
     */
    private void loadCompanionTypes() {
        // Default companion types
        companionTypes.put("chicken", new CompanionType("chicken", "Chicken", Material.EGG));
        companionTypes.put("cow", new CompanionType("cow", "Cow", Material.LEATHER));
        companionTypes.put("pig", new CompanionType("pig", "Pig", Material.PORKCHOP));
        companionTypes.put("sheep", new CompanionType("sheep", "Sheep", Material.WHITE_WOOL));
        companionTypes.put("zombie", new CompanionType("zombie", "Zombie", Material.ROTTEN_FLESH));
        companionTypes.put("skeleton", new CompanionType("skeleton", "Skeleton", Material.BONE));
        companionTypes.put("creeper", new CompanionType("creeper", "Creeper", Material.GUNPOWDER));
        companionTypes.put("enderman", new CompanionType("enderman", "Enderman", Material.ENDER_PEARL));
        companionTypes.put("blaze", new CompanionType("blaze", "Blaze", Material.BLAZE_ROD));
        companionTypes.put("dragon", new CompanionType("dragon", "Dragon", Material.DRAGON_HEAD));

        Logger.debug("Loaded " + companionTypes.size() + " companion types");
    }

    /**
     * Load upgrade costs
     */
    private void loadUpgradeCosts() {
        upgradeCosts.put("slot", 5000);
        upgradeCosts.put("multiplier_boost", 10000);
    }

    /**
     * Handle mob death - chance to drop companion egg
     */
    public void onMobKill(Player player, String mobType, String zoneId, int zoneLevel) {
        if (!enabled) return;

        EdPlayer edPlayer = plugin.getStorageManager().getPlayer(player.getUniqueId());
        if (edPlayer == null) return;

        // Random chance to drop egg
        Random random = new Random();
        if (random.nextDouble() > eggDropChance) {
            return; // No egg drop
        }

        // Determine companion type based on mob
        String companionType = getCompanionTypeFromMob(mobType);
        if (companionType == null) {
            companionType = "chicken"; // Default fallback
        }

        // Give companion egg item
        giveCompanionEgg(player, companionType, zoneId, zoneLevel);
    }

    /**
     * Map mob type to companion type
     */
    private String getCompanionTypeFromMob(String mobType) {
        // Direct mapping where possible
        if (companionTypes.containsKey(mobType.toLowerCase())) {
            return mobType.toLowerCase();
        }

        // Fallback mappings
        if (mobType.contains("zombie") || mobType.contains("undead")) {
            return "zombie";
        } else if (mobType.contains("skeleton") || mobType.contains("bone")) {
            return "skeleton";
        } else if (mobType.contains("creeper")) {
            return "creeper";
        } else if (mobType.contains("ender")) {
            return "enderman";
        } else if (mobType.contains("blaze") || mobType.contains("fire")) {
            return "blaze";
        } else if (mobType.contains("dragon") || mobType.contains("boss")) {
            return "dragon";
        }

        return "chicken"; // Ultimate fallback
    }

    /**
     * Give companion egg item to player
     */
    public void giveCompanionEgg(Player player, String companionType, String zoneId, int zoneLevel) {
        ItemStack egg = createCompanionEgg(companionType, zoneId, zoneLevel);

        // Add to inventory or drop
        HashMap<Integer, ItemStack> leftover = player.getInventory().addItem(egg);
        if (!leftover.isEmpty()) {
            player.getWorld().dropItemNaturally(player.getLocation(), egg);
        }

        // Send message
        CompanionType type = companionTypes.get(companionType);
        String typeName = type != null ? type.displayName : companionType;
        MessageUtil.sendRaw(player, "&e&l✦ &6You found a &e" + typeName + " Companion Egg&6! &7(Right-click to open)");

        Logger.debug(player.getName() + " received companion egg: " + companionType + " from zone " + zoneId);
    }

    /**
     * Create companion egg item
     */
    private ItemStack createCompanionEgg(String companionType, String zoneId, int zoneLevel) {
        CompanionType type = companionTypes.getOrDefault(companionType, companionTypes.get("chicken"));

        ItemStack egg = new ItemStack(Material.EGG);
        ItemMeta meta = egg.getItemMeta();

        if (meta != null) {
            meta.setDisplayName(MessageUtil.colorize("&e&lCompanion Egg &7(" + type.displayName + ")"));

            List<String> lore = new ArrayList<>();
            lore.add(MessageUtil.colorize("&7Right-click to hatch!"));
            lore.add(MessageUtil.colorize(""));
            lore.add(MessageUtil.colorize("&eType: &f" + type.displayName));
            lore.add(MessageUtil.colorize("&eZone: &f" + zoneId + " (Lv." + zoneLevel + ")"));
            lore.add(MessageUtil.colorize(""));
            lore.add(MessageUtil.colorize("&7This companion will give you"));
            lore.add(MessageUtil.colorize("&7a money multiplier boost!"));
            lore.add(MessageUtil.colorize(""));
            lore.add(MessageUtil.colorize("&8CompanionEgg:" + companionType + ":" + zoneId + ":" + zoneLevel));

            meta.setLore(lore);
            egg.setItemMeta(meta);
        }

        return egg;
    }

    /**
     * Open companion egg
     */
    public boolean openCompanionEgg(Player player, ItemStack eggItem) {
        if (!enabled) return false;

        EdPlayer edPlayer = plugin.getStorageManager().getPlayer(player.getUniqueId());
        if (edPlayer == null) return false;

        // Parse egg data from lore
        ItemMeta meta = eggItem.getItemMeta();
        if (meta == null || !meta.hasLore()) return false;

        List<String> lore = meta.getLore();
        String dataLine = lore.get(lore.size() - 1); // Last line has data

        if (!dataLine.contains("CompanionEgg:")) return false;

        String[] parts = dataLine.replace("§8CompanionEgg:", "").split(":");
        if (parts.length < 4) return false;

        String companionType = parts[0];
        String zoneId = parts[1];
        int zoneLevel = Integer.parseInt(parts[2]);

        // Check if player has space
        if (edPlayer.isCompanionSlotsFull()) {
            MessageUtil.sendRaw(player, "&cYou don't have any companion slots available!");
            MessageUtil.sendRaw(player, "&eUpgrade your slots in /companions menu");
            return false;
        }

        // Determine rarity (random with weighting)
        CompanionRarity rarity = rollCompanionRarity();

        // Create companion
        Companion companion = new Companion(companionType, rarity, zoneId, zoneLevel, player.getUniqueId());

        // Add to player
        edPlayer.addCompanion(companion);

        // Send messages
        MessageUtil.sendRaw(player, "");
        MessageUtil.sendRaw(player, "&e&l✦✦✦ COMPANION HATCHED ✦✦✦");
        MessageUtil.sendRaw(player, "");
        MessageUtil.sendRaw(player, "&7You hatched: " + companion.getDisplayName());
        MessageUtil.sendRaw(player, "&eMultiplier: &f+" + String.format("%.2f", companion.getMoneyMultiplier()) + "x Money");
        MessageUtil.sendRaw(player, "");

        // Show title
        plugin.getTitleManager().sendTitle(player, "&e&l✦ COMPANION HATCHED!",
            "&6" + companion.getRarity().getDisplayName(), 10, 50, 10);

        // Play sound
        player.playSound(player.getLocation(), org.bukkit.Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.5f);

        // Remove egg from inventory
        eggItem.setAmount(eggItem.getAmount() - 1);

        Logger.debug(player.getName() + " hatched companion: " + companion);
        return true;
    }

    /**
     * Roll companion rarity with weighted randomness
     */
    private CompanionRarity rollCompanionRarity() {
        Random random = new Random();
        double roll = random.nextDouble();

        // Weighted chances
        if (roll < 0.45) return CompanionRarity.COMMON;      // 45%
        if (roll < 0.70) return CompanionRarity.UNCOMMON;    // 25%
        if (roll < 0.85) return CompanionRarity.RARE;        // 15%
        if (roll < 0.95) return CompanionRarity.EPIC;        // 10%
        if (roll < 0.99) return CompanionRarity.LEGENDARY;   // 4%
        return CompanionRarity.MYTHIC;                        // 1%
    }

    /**
     * Fuse two companions to upgrade rarity
     */
    public boolean fuseCompanions(Player player, UUID companion1Id, UUID companion2Id) {
        EdPlayer edPlayer = plugin.getStorageManager().getPlayer(player.getUniqueId());
        if (edPlayer == null) return false;

        Companion comp1 = edPlayer.getCompanion(companion1Id);
        Companion comp2 = edPlayer.getCompanion(companion2Id);

        if (comp1 == null || comp2 == null) {
            MessageUtil.sendRaw(player, "&cOne or both companions not found!");
            return false;
        }

        if (!comp1.canFuseWith(comp2)) {
            MessageUtil.sendRaw(player, "&cThese companions cannot be fused!");
            MessageUtil.sendRaw(player, "&7They must be the same type and rarity.");
            return false;
        }

        if (!comp1.getRarity().canUpgrade()) {
            MessageUtil.sendRaw(player, "&cThis companion is already max rarity!");
            return false;
        }

        // Check fusion cost
        double money = edPlayer.getCurrency("money");
        if (money < fusionCost) {
            MessageUtil.sendRaw(player, "&cYou need $" + fusionCost + " to fuse companions!");
            return false;
        }

        // Perform fusion
        edPlayer.setCurrency("money", money - fusionCost);
        comp1.upgradeRarity();
        edPlayer.removeCompanion(companion2Id);

        // Send messages
        MessageUtil.sendRaw(player, "");
        MessageUtil.sendRaw(player, "&a&lCOMPANIONS FUSED!");
        MessageUtil.sendRaw(player, "&7Your companion has been upgraded to: " + comp1.getDisplayName());
        MessageUtil.sendRaw(player, "&eNew Multiplier: &f+" + String.format("%.2f", comp1.getMoneyMultiplier()) + "x");
        MessageUtil.sendRaw(player, "");

        // Play sound
        player.playSound(player.getLocation(), org.bukkit.Sound.BLOCK_ANVIL_USE, 1.0f, 1.5f);

        Logger.debug(player.getName() + " fused companions, result: " + comp1);
        return true;
    }

    /**
     * Purchase companion slot upgrade
     */
    public boolean purchaseCompanionSlot(Player player) {
        EdPlayer edPlayer = plugin.getStorageManager().getPlayer(player.getUniqueId());
        if (edPlayer == null) return false;

        int cost = upgradeCosts.get("slot");
        double money = edPlayer.getCurrency("money");

        if (money < cost) {
            MessageUtil.sendRaw(player, "&cYou need $" + cost + " to purchase a companion slot!");
            return false;
        }

        edPlayer.setCurrency("money", money - cost);
        edPlayer.addCompanionSlots(1);

        MessageUtil.sendRaw(player, "&a&lCOMPANION SLOT PURCHASED!");
        MessageUtil.sendRaw(player, "&eTotal Slots: &f" + edPlayer.getCompanionSlots());

        player.playSound(player.getLocation(), org.bukkit.Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.5f);

        return true;
    }

    /**
     * Get upgrade cost
     */
    public int getUpgradeCost(String upgradeType) {
        return upgradeCosts.getOrDefault(upgradeType, 0);
    }

    /**
     * Get fusion cost
     */
    public int getFusionCost() {
        return fusionCost;
    }

    /**
     * Get companion types
     */
    public Map<String, CompanionType> getCompanionTypes() {
        return companionTypes;
    }

    // Getters
    public boolean isEnabled() {
        return enabled;
    }

    /**
     * Companion type configuration
     */
    public static class CompanionType {
        public final String id;
        public final String displayName;
        public final Material iconMaterial;

        public CompanionType(String id, String displayName, Material iconMaterial) {
            this.id = id;
            this.displayName = displayName;
            this.iconMaterial = iconMaterial;
        }
    }
}
