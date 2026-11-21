package net.celestialmc.dungeons.mob;

import net.celestialmc.dungeons.util.Cfg;
import net.celestialmc.dungeons.util.LocationRef;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.EquipmentSlot;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Immutable definition of a mob (or boss) from dungeons.yml.
 *
 * @param rewards    currency id -> base amount, before multipliers
 * @param everyKills bosses only: zone kills needed for the boss to spawn
 * @param timeLimit  bosses only: seconds before the boss despawns (0 = no limit)
 * @param spawn      bosses only: fixed spawn point, null = a random mob spawn
 */
public record MobType(String id, EntityType entityType, String name, double health, double damage, double xp, int weight,
                      Map<String, Double> rewards, Map<EquipmentSlot, Material> equipment, double scale, boolean glowing,
                      int slimeSize, boolean boss, int everyKills, int timeLimit, LocationRef spawn) {

    /** @throws IllegalArgumentException with a human readable reason when the section is unusable */
    public static MobType load(String id, ConfigurationSection section, boolean boss) {
        String typeName = section.getString("type", "ZOMBIE").toUpperCase(Locale.ROOT);
        EntityType type;
        try {
            type = EntityType.valueOf(typeName);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("unknown entity type '" + typeName + "'");
        }
        if (!type.isAlive() || !type.isSpawnable() || type == EntityType.PLAYER || type == EntityType.ARMOR_STAND) {
            throw new IllegalArgumentException("entity type '" + typeName + "' is not a living, spawnable mob");
        }
        Map<String, Double> rewards = new LinkedHashMap<>();
        ConfigurationSection rewardSection = section.getConfigurationSection("rewards");
        if (rewardSection != null) {
            for (String currency : rewardSection.getKeys(false)) {
                double amount = Cfg.num(rewardSection, currency, 0);
                if (amount > 0) rewards.put(currency.toLowerCase(Locale.ROOT), amount);
            }
        }
        Map<EquipmentSlot, Material> equipment = new EnumMap<>(EquipmentSlot.class);
        ConfigurationSection equipmentSection = section.getConfigurationSection("equipment");
        if (equipmentSection != null) {
            for (String key : equipmentSection.getKeys(false)) {
                EquipmentSlot slot = switch (key.toLowerCase(Locale.ROOT)) {
                    case "hand", "mainhand" -> EquipmentSlot.HAND;
                    case "offhand" -> EquipmentSlot.OFF_HAND;
                    case "helmet", "head" -> EquipmentSlot.HEAD;
                    case "chestplate", "chest" -> EquipmentSlot.CHEST;
                    case "leggings", "legs" -> EquipmentSlot.LEGS;
                    case "boots", "feet" -> EquipmentSlot.FEET;
                    default -> null;
                };
                Material material = Material.matchMaterial(equipmentSection.getString(key, ""));
                if (slot != null && material != null && material.isItem()) equipment.put(slot, material);
            }
        }
        return new MobType(id, type, section.getString("name", id), Math.max(1, Cfg.num(section, "health", 20)),
                Math.max(0, Cfg.num(section, "damage", 0)), Math.max(0, Cfg.num(section, "xp", 0)),
                Math.max(1, section.getInt("weight", 1)), Map.copyOf(rewards), equipment,
                Math.max(0.1, Math.min(8, section.getDouble("scale", 1.0))), section.getBoolean("glowing", boss),
                Math.max(1, Math.min(10, section.getInt("size", 2))), boss,
                Math.max(1, section.getInt("every-kills", 100)), Math.max(0, section.getInt("time-limit", 60)),
                LocationRef.parse(section.getString("spawn")));
    }
}
