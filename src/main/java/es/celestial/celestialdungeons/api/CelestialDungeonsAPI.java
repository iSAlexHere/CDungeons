package es.celestial.celestialdungeons.api;

import es.celestial.celestialdungeons.CelestialDungeons;
import es.celestial.celestialdungeons.manager.*;
import es.celestial.celestialdungeons.model.*;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.UUID;

/**
 * Public API for CelestialDungeons
 * Allows other plugins to interact with CelestialDungeons features
 */
public class CelestialDungeonsAPI {

    private static CelestialDungeonsAPI instance;
    private final CelestialDungeons plugin;

    public CelestialDungeonsAPI(CelestialDungeons plugin) {
        this.plugin = plugin;
    }

    /**
     * Get API instance
     */
    public static CelestialDungeonsAPI getInstance() {
        return instance;
    }

    /**
     * Set API instance (internal use only)
     */
    public static void setInstance(CelestialDungeonsAPI api) {
        instance = api;
    }

    // ===== Zone API =====

    /**
     * Get zone by ID
     */
    public Zone getZone(String zoneId) {
        return plugin.getZoneManager().getZone(zoneId);
    }

    /**
     * Get all zones
     */
    public Collection<Zone> getAllZones() {
        return plugin.getZoneManager().getAllZones();
    }

    /**
     * Join a zone
     */
    public boolean joinZone(Player player, String zoneId) {
        return plugin.getZoneManager().joinZone(player, zoneId);
    }

    /**
     * Leave current zone
     */
    public boolean leaveZone(Player player) {
        return plugin.getZoneManager().leaveZone(player);
    }

    /**
     * Check if player is in a zone
     */
    public boolean isInZone(UUID playerId) {
        return plugin.getZoneManager().isInZone(playerId);
    }

    /**
     * Get player's current zone session
     */
    public ZoneSession getPlayerZoneSession(UUID playerId) {
        return plugin.getZoneManager().getPlayerSession(playerId);
    }

    // ===== Leveling API =====

    /**
     * Get player level
     */
    public int getPlayerLevel(UUID playerId) {
        return plugin.getLevelingManager().getLevel(playerId);
    }

    /**
     * Get player XP
     */
    public double getPlayerXP(UUID playerId) {
        return plugin.getLevelingManager().getXP(playerId);
    }

    /**
     * Add XP to player
     */
    public void addXP(Player player, double amount) {
        plugin.getLevelingManager().addXP(player, amount);
    }

    /**
     * Set player level
     */
    public void setPlayerLevel(UUID playerId, int level) {
        plugin.getLevelingManager().setLevel(playerId, level);
    }

    /**
     * Get required XP for a level
     */
    public double getRequiredXP(int level) {
        return plugin.getLevelingManager().getRequiredXP(level);
    }

    // ===== Currency API =====

    /**
     * Get player currency
     */
    public double getCurrency(UUID playerId, String currencyType) {
        return plugin.getCurrencyManager().getCurrency(playerId, currencyType);
    }

    /**
     * Add currency to player
     */
    public void addCurrency(UUID playerId, String currencyType, double amount) {
        plugin.getCurrencyManager().addCurrency(playerId, currencyType, amount);
    }

    /**
     * Remove currency from player
     */
    public boolean removeCurrency(UUID playerId, String currencyType, double amount) {
        return plugin.getCurrencyManager().removeCurrency(playerId, currencyType, amount);
    }

    /**
     * Check if player has currency
     */
    public boolean hasCurrency(UUID playerId, String currencyType, double amount) {
        return plugin.getCurrencyManager().hasCurrency(playerId, currencyType, amount);
    }

    // ===== Sword API =====

    /**
     * Get custom sword by ID
     */
    public CustomSword getSword(String swordId) {
        return plugin.getSwordManager().getSword(swordId);
    }

    /**
     * Get all custom swords
     */
    public Collection<CustomSword> getAllSwords() {
        return plugin.getSwordManager().getAllSwords();
    }

    /**
     * Give sword to player
     */
    public void giveSword(Player player, String swordId) {
        plugin.getSwordManager().giveSword(player, swordId);
    }

    /**
     * Get player's current sword damage
     */
    public double getPlayerSwordDamage(Player player) {
        return plugin.getSwordManager().getPlayerSwordDamage(player);
    }

    // ===== Enchantment API =====

    /**
     * Get custom enchantment by ID
     */
    public CustomEnchant getEnchant(String enchantId) {
        return plugin.getEnchantManager().getEnchant(enchantId);
    }

    /**
     * Get all custom enchantments
     */
    public Collection<CustomEnchant> getAllEnchants() {
        return plugin.getEnchantManager().getAllEnchants();
    }

    /**
     * Get player enchantment level
     */
    public int getEnchantLevel(UUID playerId, String enchantId) {
        return plugin.getEnchantManager().getEnchantLevel(playerId, enchantId);
    }

    /**
     * Set player enchantment level
     */
    public void setEnchantLevel(UUID playerId, String enchantId, int level) {
        plugin.getEnchantManager().setEnchantLevel(playerId, enchantId, level);
    }

    /**
     * Add enchantment levels to player
     */
    public void addEnchantLevel(UUID playerId, String enchantId, int levels) {
        plugin.getEnchantManager().addEnchantLevel(playerId, enchantId, levels);
    }

    // ===== Booster API =====

    /**
     * Activate a booster for a player
     */
    public void activateBooster(UUID playerId, BoosterManager.BoosterType type, double multiplier, long durationSeconds) {
        plugin.getBoosterManager().activateBooster(playerId, type, multiplier, durationSeconds);
    }

    /**
     * Check if player has a booster active
     */
    public boolean hasBooster(UUID playerId, BoosterManager.BoosterType type) {
        return plugin.getBoosterManager().hasBooster(playerId, type);
    }

    /**
     * Get XP multiplier for player
     */
    public double getXPMultiplier(UUID playerId) {
        return plugin.getBoosterManager().getXPMultiplier(playerId);
    }

    /**
     * Get damage multiplier for player
     */
    public double getDamageMultiplier(UUID playerId) {
        return plugin.getBoosterManager().getDamageMultiplier(playerId);
    }

    // ===== Mob API =====

    /**
     * Get dungeon mob by ID
     */
    public DungeonMob getMob(String mobId) {
        return plugin.getMobManager().getMob(mobId);
    }

    /**
     * Get all dungeon mobs
     */
    public Collection<DungeonMob> getAllMobs() {
        return plugin.getMobManager().getAllMobs();
    }

    /**
     * Get mob instance by entity ID
     */
    public MobInstance getMobInstance(UUID entityId) {
        return plugin.getMobManager().getMobInstance(entityId);
    }

    // ===== Crystal API =====

    /**
     * Get player crystals
     */
    public int getCrystals(UUID playerId, String crystalType) {
        return plugin.getCrystalManager().getCrystals(playerId, crystalType);
    }

    /**
     * Add crystals to player
     */
    public void addCrystals(UUID playerId, String crystalType, int amount) {
        plugin.getCrystalManager().addCrystals(playerId, crystalType, amount);
    }

    /**
     * Remove crystals from player
     */
    public boolean removeCrystals(UUID playerId, String crystalType, int amount) {
        return plugin.getCrystalManager().removeCrystals(playerId, crystalType, amount);
    }

    // ===== Utility =====

    /**
     * Get plugin instance
     */
    public CelestialDungeons getPlugin() {
        return plugin;
    }

    /**
     * Get plugin version
     */
    public String getVersion() {
        return plugin.getDescription().getVersion();
    }
}
