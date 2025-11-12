package es.celestial.celestialdungeons.storage.data;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Represents a player's data in CelestialDungeons
 */
public class EdPlayer {

    private final UUID uuid;
    private String name;

    // Leveling
    private int level;
    private double xp;

    // Currencies
    private Map<String, Double> currencies;

    // Enchantments
    private Map<String, Integer> enchantments;

    // Crystals
    private Map<String, Integer> crystals;

    // Zone data
    private String currentZoneId;
    private int currentStage;

    // Boosters
    private Map<String, Booster> activeBoosters;

    // Sword Leveling (Tool EXP)
    private int swordLevel;
    private double swordExp;
    private long totalSwings;

    // Rebirth System
    private int rebirths;
    private int rebirthPoints;
    private Map<String, Integer> rebirthUpgrades; // souls, essence, enchant, damage

    // Companions (Phase 3)
    private Map<UUID, es.celestial.celestialdungeons.model.Companion> companions;
    private UUID activeCompanionId;
    private int companionSlots; // Max companions player can store

    // Stats
    private long lastSeen;
    private long firstJoin;
    private int totalKills;
    private int totalDeaths;
    private long totalPlaytime;

    public EdPlayer(UUID uuid, String name) {
        this.uuid = uuid;
        this.name = name;
        this.level = 1;
        this.xp = 0;
        this.currencies = new HashMap<>();
        this.enchantments = new HashMap<>();
        this.crystals = new HashMap<>();
        this.activeBoosters = new HashMap<>();
        this.currentZoneId = null;
        this.currentStage = 0;

        // Sword Leveling
        this.swordLevel = 1;
        this.swordExp = 0;
        this.totalSwings = 0;

        // Rebirth System
        this.rebirths = 0;
        this.rebirthPoints = 0;
        this.rebirthUpgrades = new HashMap<>();
        this.rebirthUpgrades.put("souls", 0);
        this.rebirthUpgrades.put("essence", 0);
        this.rebirthUpgrades.put("enchant", 0);
        this.rebirthUpgrades.put("damage", 0);

        // Companions
        this.companions = new HashMap<>();
        this.activeCompanionId = null;
        this.companionSlots = 5; // Default 5 slots

        this.firstJoin = System.currentTimeMillis();
        this.lastSeen = System.currentTimeMillis();
        this.totalKills = 0;
        this.totalDeaths = 0;
        this.totalPlaytime = 0;
    }

    // UUID and Name
    public UUID getUuid() {
        return uuid;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    // Leveling
    public int getLevel() {
        return level;
    }

    public void setLevel(int level) {
        this.level = level;
    }

    public double getXp() {
        return xp;
    }

    public void setXp(double xp) {
        this.xp = xp;
    }

    public void addXp(double amount) {
        this.xp += amount;
    }

    // Currencies
    public Map<String, Double> getCurrencies() {
        return currencies;
    }

    public double getCurrency(String type) {
        return currencies.getOrDefault(type, 0.0);
    }

    public void setCurrency(String type, double amount) {
        currencies.put(type, amount);
    }

    public void addCurrency(String type, double amount) {
        currencies.put(type, getCurrency(type) + amount);
    }

    public boolean removeCurrency(String type, double amount) {
        double current = getCurrency(type);
        if (current < amount) {
            return false;
        }
        currencies.put(type, current - amount);
        return true;
    }

    // Enchantments
    public Map<String, Integer> getEnchantments() {
        return enchantments;
    }

    public int getEnchantmentLevel(String enchantId) {
        return enchantments.getOrDefault(enchantId, 0);
    }

    public void setEnchantmentLevel(String enchantId, int level) {
        enchantments.put(enchantId, level);
    }

    public void addEnchantmentLevel(String enchantId, int levels) {
        enchantments.put(enchantId, getEnchantmentLevel(enchantId) + levels);
    }

    // Crystals
    public Map<String, Integer> getCrystals() {
        return crystals;
    }

    public int getCrystalAmount(String type) {
        return crystals.getOrDefault(type, 0);
    }

    public void setCrystalAmount(String type, int amount) {
        crystals.put(type, amount);
    }

    public void addCrystals(String type, int amount) {
        crystals.put(type, getCrystalAmount(type) + amount);
    }

    public boolean removeCrystals(String type, int amount) {
        int current = getCrystalAmount(type);
        if (current < amount) {
            return false;
        }
        crystals.put(type, current - amount);
        return true;
    }

    // Zone data
    public String getCurrentZoneId() {
        return currentZoneId;
    }

    public void setCurrentZoneId(String currentZoneId) {
        this.currentZoneId = currentZoneId;
    }

    public int getCurrentStage() {
        return currentStage;
    }

    public void setCurrentStage(int currentStage) {
        this.currentStage = currentStage;
    }

    public boolean isInZone() {
        return currentZoneId != null;
    }

    // Boosters
    public Map<String, Booster> getActiveBoosters() {
        return activeBoosters;
    }

    public void addBooster(String type, Booster booster) {
        activeBoosters.put(type, booster);
    }

    public void removeBooster(String type) {
        activeBoosters.remove(type);
    }

    public Booster getBooster(String type) {
        return activeBoosters.get(type);
    }

    public boolean hasBooster(String type) {
        Booster booster = activeBoosters.get(type);
        return booster != null && !booster.isExpired();
    }

    public void removeExpiredBoosters() {
        activeBoosters.entrySet().removeIf(entry -> entry.getValue().isExpired());
    }

    // Stats
    public long getLastSeen() {
        return lastSeen;
    }

    public void setLastSeen(long lastSeen) {
        this.lastSeen = lastSeen;
    }

    public long getFirstJoin() {
        return firstJoin;
    }

    public void setFirstJoin(long firstJoin) {
        this.firstJoin = firstJoin;
    }

    public int getTotalKills() {
        return totalKills;
    }

    public void setTotalKills(int totalKills) {
        this.totalKills = totalKills;
    }

    public void addKill() {
        this.totalKills++;
    }

    public int getTotalDeaths() {
        return totalDeaths;
    }

    public void setTotalDeaths(int totalDeaths) {
        this.totalDeaths = totalDeaths;
    }

    public void addDeath() {
        this.totalDeaths++;
    }

    public long getTotalPlaytime() {
        return totalPlaytime;
    }

    public void setTotalPlaytime(long totalPlaytime) {
        this.totalPlaytime = totalPlaytime;
    }

    public void addPlaytime(long time) {
        this.totalPlaytime += time;
    }

    // Sword Leveling
    public int getSwordLevel() {
        return swordLevel;
    }

    public void setSwordLevel(int swordLevel) {
        this.swordLevel = swordLevel;
    }

    public double getSwordExp() {
        return swordExp;
    }

    public void setSwordExp(double swordExp) {
        this.swordExp = swordExp;
    }

    public void addSwordExp(double amount) {
        this.swordExp += amount;
    }

    public long getTotalSwings() {
        return totalSwings;
    }

    public void setTotalSwings(long totalSwings) {
        this.totalSwings = totalSwings;
    }

    public void addSwing() {
        this.totalSwings++;
    }

    // Rebirth System
    public int getRebirths() {
        return rebirths;
    }

    public void setRebirths(int rebirths) {
        this.rebirths = rebirths;
    }

    public void addRebirth() {
        this.rebirths++;
    }

    public int getRebirthPoints() {
        return rebirthPoints;
    }

    public void setRebirthPoints(int rebirthPoints) {
        this.rebirthPoints = rebirthPoints;
    }

    public void addRebirthPoints(int amount) {
        this.rebirthPoints += amount;
    }

    public boolean removeRebirthPoints(int amount) {
        if (this.rebirthPoints < amount) {
            return false;
        }
        this.rebirthPoints -= amount;
        return true;
    }

    public Map<String, Integer> getRebirthUpgrades() {
        return rebirthUpgrades;
    }

    public int getRebirthUpgrade(String type) {
        return rebirthUpgrades.getOrDefault(type, 0);
    }

    public void setRebirthUpgrade(String type, int level) {
        rebirthUpgrades.put(type, level);
    }

    public void addRebirthUpgrade(String type, int levels) {
        rebirthUpgrades.put(type, getRebirthUpgrade(type) + levels);
    }

    // ===== Companion Methods (Phase 3) =====

    /**
     * Get all companions
     */
    public Map<UUID, es.celestial.celestialdungeons.model.Companion> getCompanions() {
        return companions;
    }

    /**
     * Add companion
     */
    public boolean addCompanion(es.celestial.celestialdungeons.model.Companion companion) {
        if (companions.size() >= companionSlots) {
            return false; // No slots available
        }
        companions.put(companion.getCompanionId(), companion);
        return true;
    }

    /**
     * Remove companion
     */
    public void removeCompanion(UUID companionId) {
        companions.remove(companionId);
        if (companionId.equals(activeCompanionId)) {
            activeCompanionId = null;
        }
    }

    /**
     * Get companion by ID
     */
    public es.celestial.celestialdungeons.model.Companion getCompanion(UUID companionId) {
        return companions.get(companionId);
    }

    /**
     * Get active companion
     */
    public es.celestial.celestialdungeons.model.Companion getActiveCompanion() {
        if (activeCompanionId == null) {
            return null;
        }
        return companions.get(activeCompanionId);
    }

    /**
     * Set active companion
     */
    public void setActiveCompanion(UUID companionId) {
        // Deactivate current
        if (activeCompanionId != null) {
            es.celestial.celestialdungeons.model.Companion current = companions.get(activeCompanionId);
            if (current != null) {
                current.setActive(false);
            }
        }

        // Activate new
        this.activeCompanionId = companionId;
        if (companionId != null) {
            es.celestial.celestialdungeons.model.Companion newActive = companions.get(companionId);
            if (newActive != null) {
                newActive.setActive(true);
            }
        }
    }

    /**
     * Get companion money multiplier
     */
    public double getCompanionMoneyMultiplier() {
        es.celestial.celestialdungeons.model.Companion active = getActiveCompanion();
        if (active == null) {
            return 1.0; // No bonus
        }
        return 1.0 + active.getMoneyMultiplier();
    }

    /**
     * Get number of companion slots
     */
    public int getCompanionSlots() {
        return companionSlots;
    }

    /**
     * Set companion slots
     */
    public void setCompanionSlots(int slots) {
        this.companionSlots = Math.max(1, slots);
    }

    /**
     * Add companion slots
     */
    public void addCompanionSlots(int amount) {
        this.companionSlots += amount;
    }

    /**
     * Check if companion slots are full
     */
    public boolean isCompanionSlotsFull() {
        return companions.size() >= companionSlots;
    }

    /**
     * Get available companion slots
     */
    public int getAvailableCompanionSlots() {
        return Math.max(0, companionSlots - companions.size());
    }
}
