package es.celestial.celestialdungeons.manager;

import es.celestial.celestialdungeons.CelestialDungeons;
import es.celestial.celestialdungeons.enums.CurrencyType;
import es.celestial.celestialdungeons.enums.MobRarity;
import es.celestial.celestialdungeons.model.DungeonMob;
import es.celestial.celestialdungeons.model.MobInstance;
import es.celestial.celestialdungeons.model.Zone.ZoneStage;
import es.celestial.celestialdungeons.model.ZoneSession;
import es.celestial.celestialdungeons.storage.data.EdPlayer;
import es.celestial.celestialdungeons.util.Logger;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;

import java.util.*;

/**
 * Manager for dungeon mobs
 */
public class MobManager {

    private final CelestialDungeons plugin;
    private final Map<String, DungeonMob> mobs;
    private final Map<UUID, MobInstance> activeMobs;

    public MobManager(CelestialDungeons plugin) {
        this.plugin = plugin;
        this.mobs = new HashMap<>();
        this.activeMobs = new HashMap<>();
    }

    /**
     * Load mobs
     */
    public void load() {
        mobs.clear();

        FileConfiguration config = plugin.getConfigManager().getMobsConfig();
        ConfigurationSection mobsSection = config.getConfigurationSection("mobs");

        if (mobsSection != null) {
            for (String key : mobsSection.getKeys(false)) {
                DungeonMob mob = loadMob(key, mobsSection.getConfigurationSection(key));
                if (mob != null) {
                    mobs.put(key, mob);
                    Logger.debug("Loaded mob: " + key);
                }
            }
        }

        Logger.debug("MobManager loaded (" + mobs.size() + " mobs)");
    }

    /**
     * Load a single mob
     */
    private DungeonMob loadMob(String id, ConfigurationSection section) {
        if (section == null) {
            return null;
        }

        DungeonMob mob = new DungeonMob(id);
        mob.setDisplayName(section.getString("display-name", id));
        mob.setMaxHealth(section.getDouble("max-health", 100.0));
        mob.setDamage(section.getDouble("damage", 10.0));
        mob.setDefense(section.getDouble("defense", 0.0));
        mob.setModelId(section.getString("model-id", null));
        mob.setBoss(section.getBoolean("is-boss", false));

        // Entity type
        String typeStr = section.getString("entity-type", "ZOMBIE");
        try {
            mob.setEntityType(EntityType.valueOf(typeStr.toUpperCase()));
        } catch (IllegalArgumentException e) {
            mob.setEntityType(EntityType.ZOMBIE);
        }

        // Rarity
        String rarityStr = section.getString("rarity", "common");
        mob.setRarity(MobRarity.fromId(rarityStr));

        // Drops
        ConfigurationSection dropsSection = section.getConfigurationSection("drops");
        if (dropsSection != null) {
            for (String currencyType : dropsSection.getKeys(false)) {
                double amount = dropsSection.getDouble(currencyType);
                mob.addDrop(currencyType, amount);
            }
        }

        return mob;
    }

    /**
     * Reload mobs
     */
    public void reload() {
        load();
        Logger.debug("MobManager reloaded");
    }

    /**
     * Get mob by ID
     */
    public DungeonMob getMob(String id) {
        return mobs.get(id);
    }

    /**
     * Get all mobs
     */
    public Collection<DungeonMob> getAllMobs() {
        return mobs.values();
    }

    /**
     * Register a mob
     */
    public void registerMob(DungeonMob mob) {
        mobs.put(mob.getId(), mob);
        Logger.debug("Registered mob: " + mob.getId());
    }

    /**
     * Spawn a mob
     */
    public MobInstance spawnMob(String mobId, Location location, ZoneSession session) {
        DungeonMob mobType = getMob(mobId);
        if (mobType == null) {
            Logger.warn("Mob type not found: " + mobId);
            return null;
        }

        // Spawn entity
        LivingEntity entity = (LivingEntity) location.getWorld().spawnEntity(location, mobType.getEntityType());

        // Configure entity
        entity.setCustomName(mobType.getDisplayName());
        entity.setCustomNameVisible(true);
        entity.setMaxHealth(mobType.getMaxHealth());
        entity.setHealth(mobType.getMaxHealth());
        entity.setRemoveWhenFarAway(false);

        // Disable AI for dungeon mobs (they stay in place)
        entity.setAI(false);
        entity.setGravity(true); // Keep gravity so they fall if spawned in air
        entity.setInvulnerable(false); // Can still take damage

        // Create mob instance
        MobInstance mobInstance = new MobInstance(entity.getUniqueId(), mobType, entity, session);
        activeMobs.put(entity.getUniqueId(), mobInstance);

        // Add to session
        if (session != null) {
            session.addMob(mobInstance);
        }

        // Apply model if available
        if (mobType.getModelId() != null && plugin.getModelManager() != null) {
            plugin.getModelManager().applyModel(entity, mobType.getModelId());
        }

        Logger.debug("Spawned mob: " + mobId + " at " + location + " (AI disabled)");
        return mobInstance;
    }

    /**
     * Spawn mobs for a stage
     */
    public void spawnStageMobs(ZoneSession session, ZoneStage stage) {
        List<String> mobIds = stage.getMobIds();
        int mobCount = stage.getMobCount();
        Location spawnLocation = stage.getSpawnLocation();

        if (spawnLocation == null) {
            spawnLocation = session.getZone().getSpawnLocation();
        }

        if (spawnLocation == null) {
            Logger.warn("No spawn location for stage " + stage.getStageNumber());
            return;
        }

        // Get spawn area dimensions from config (rectangular area)
        double spawnAreaX = plugin.getConfig().getDouble("zones.mob-spawn-area.x", 10.0);
        double spawnAreaZ = plugin.getConfig().getDouble("zones.mob-spawn-area.z", 10.0);
        double spawnAreaY = plugin.getConfig().getDouble("zones.mob-spawn-area.y", 0.0);

        Random random = new Random();

        // Spawn mobs in rectangular area
        for (int i = 0; i < mobCount; i++) {
            String mobId = mobIds.get(random.nextInt(mobIds.size()));

            // Randomize location within rectangular bounds
            // Center the spawn area around the spawn location
            double offsetX = (random.nextDouble() - 0.5) * spawnAreaX; // -5 to +5 if spawnAreaX = 10
            double offsetY = random.nextDouble() * spawnAreaY; // 0 to Y if spawnAreaY > 0
            double offsetZ = (random.nextDouble() - 0.5) * spawnAreaZ; // -5 to +5 if spawnAreaZ = 10

            Location randomLoc = spawnLocation.clone().add(offsetX, offsetY, offsetZ);

            // Ensure Y is valid (find ground if needed)
            randomLoc.setY(findGroundLevel(randomLoc));

            spawnMob(mobId, randomLoc, session);
        }

        Logger.debug("Spawned " + mobCount + " mobs in rectangular area " +
                     spawnAreaX + "x" + spawnAreaZ + " for stage " + stage.getStageNumber());
    }

    /**
     * Find ground level at location (simple raycast down)
     */
    private double findGroundLevel(Location loc) {
        int startY = loc.getBlockY();
        int maxDown = 10; // Look up to 10 blocks down

        // Look down for solid block
        for (int y = startY; y > startY - maxDown && y > 0; y--) {
            Location checkLoc = new Location(loc.getWorld(), loc.getX(), y, loc.getZ());
            if (checkLoc.getBlock().getType().isSolid()) {
                return y + 1.0; // Spawn 1 block above solid ground
            }
        }

        // If no ground found, use original Y
        return loc.getY();
    }

    /**
     * Get mob instance
     */
    public MobInstance getMobInstance(UUID entityId) {
        return activeMobs.get(entityId);
    }

    /**
     * Remove mob instance
     */
    public void removeMobInstance(UUID entityId) {
        MobInstance mob = activeMobs.remove(entityId);
        if (mob != null && mob.getSession() != null) {
            mob.getSession().removeMob(entityId);
        }
    }

    /**
     * Handle mob death
     */
    public void handleMobDeath(MobInstance mobInstance, UUID killerId) {
        // Give drops
        if (killerId != null) {
            giveDrops(killerId, mobInstance.getMobType());
        }

        // Remove from tracking
        removeMobInstance(mobInstance.getEntityId());

        // Check if stage is complete
        ZoneSession session = mobInstance.getSession();
        if (session != null && session.getActiveMobs().isEmpty()) {
            plugin.getZoneManager().completeStage(session);
        }

        Logger.debug("Mob died: " + mobInstance.getMobType().getId());
    }

    /**
     * Give drops to player
     * Includes rarity multipliers and rebirth multipliers for souls/essence
     */
    private void giveDrops(UUID playerId, DungeonMob mob) {
        EdPlayer edPlayer = plugin.getStorageManager().getPlayer(playerId);
        if (edPlayer == null) return;

        Map<String, Double> drops = mob.getDrops();
        MobRarity rarity = mob.getRarity();
        double rarityMultiplier = rarity.getDropMultiplier();

        for (Map.Entry<String, Double> drop : drops.entrySet()) {
            String currencyType = drop.getKey();
            double amount = drop.getValue();

            // Apply rarity multiplier
            amount *= rarityMultiplier;

            // Apply booster
            if (plugin.getBoosterManager() != null) {
                amount *= plugin.getBoosterManager().getCurrencyMultiplier(playerId);
            }

            // Apply rebirth multipliers for specific currencies
            if (plugin.getRebirthManager() != null) {
                if (currencyType.equals(CurrencyType.MONEY.getId())) {
                    amount *= plugin.getRebirthManager().getMoneyMultiplier(edPlayer);
                } else if (currencyType.equals(CurrencyType.SOULS.getId())) {
                    amount *= plugin.getRebirthManager().getSoulsMultiplier(edPlayer);
                } else if (currencyType.equals(CurrencyType.ESSENCE.getId())) {
                    amount *= plugin.getRebirthManager().getEssenceMultiplier(edPlayer);
                }
            }

            // Apply companion multiplier for money (Phase 3)
            if (currencyType.equals(CurrencyType.MONEY.getId())) {
                amount *= edPlayer.getCompanionMoneyMultiplier();
            }

            // Give currency
            if (plugin.getCurrencyManager() != null) {
                plugin.getCurrencyManager().addCurrency(playerId, currencyType, amount);
            }
        }

        // Always drop souls and essence (even if not in drops config)
        dropSoulsAndEssence(playerId, edPlayer, rarityMultiplier);
    }

    /**
     * Drop souls and essence based on config
     */
    private void dropSoulsAndEssence(UUID playerId, EdPlayer edPlayer, double rarityMultiplier) {
        FileConfiguration config = plugin.getConfig();

        // Souls
        double soulsDropChance = config.getDouble("currency.currencies.souls.drop-chance", 1.0);
        double soulsBaseAmount = config.getDouble("currency.currencies.souls.base-amount", 1.0);

        if (Math.random() <= soulsDropChance) {
            double soulsAmount = soulsBaseAmount * rarityMultiplier;

            // Apply rebirth multiplier
            if (plugin.getRebirthManager() != null) {
                soulsAmount *= plugin.getRebirthManager().getSoulsMultiplier(edPlayer);
            }

            // Apply booster
            if (plugin.getBoosterManager() != null) {
                soulsAmount *= plugin.getBoosterManager().getCurrencyMultiplier(playerId);
            }

            plugin.getCurrencyManager().addCurrency(playerId, CurrencyType.SOULS.getId(), soulsAmount);
        }

        // Essence
        double essenceDropChance = config.getDouble("currency.currencies.essence.drop-chance", 0.5);
        double essenceBaseAmount = config.getDouble("currency.currencies.essence.base-amount", 1.0);

        if (Math.random() <= essenceDropChance) {
            double essenceAmount = essenceBaseAmount * rarityMultiplier;

            // Apply rebirth multiplier
            if (plugin.getRebirthManager() != null) {
                essenceAmount *= plugin.getRebirthManager().getEssenceMultiplier(edPlayer);
            }

            // Apply booster
            if (plugin.getBoosterManager() != null) {
                essenceAmount *= plugin.getBoosterManager().getCurrencyMultiplier(playerId);
            }

            plugin.getCurrencyManager().addCurrency(playerId, CurrencyType.ESSENCE.getId(), essenceAmount);
        }
    }

    /**
     * Shutdown manager
     */
    public void shutdown() {
        // Remove all active mobs
        for (MobInstance mob : new ArrayList<>(activeMobs.values())) {
            if (mob.getEntity() != null && mob.getEntity().isValid()) {
                mob.getEntity().remove();
            }
        }

        activeMobs.clear();
        Logger.debug("MobManager shutdown");
    }
}
