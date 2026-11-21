package net.celestialmc.dungeons.dungeon;

import net.celestialmc.dungeons.mob.MobType;
import net.celestialmc.dungeons.util.LocationRef;
import org.bukkit.Location;
import org.bukkit.Material;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * A zone loaded from dungeons.yml. Instances are immutable and replaced wholesale on reload;
 * active sessions are re-pointed to the new instance by id.
 */
public final class Dungeon {

    private final String id;
    private final String displayName;
    private final Material icon;
    private final int order;
    private final int requiredLevel;
    private final int requiredRebirths;
    private final String costCurrency;
    private final double costAmount;
    private final double radius;
    private final int maxMobs;
    private final LocationRef spawn;
    private final List<LocationRef> mobSpawns;
    private final List<MobType> mobs;
    private final MobType boss;
    private final int totalWeight;

    public Dungeon(String id, String displayName, Material icon, int order, int requiredLevel, int requiredRebirths,
                   String costCurrency, double costAmount, double radius, int maxMobs, LocationRef spawn,
                   List<LocationRef> mobSpawns, List<MobType> mobs, MobType boss) {
        this.id = id;
        this.displayName = displayName;
        this.icon = icon;
        this.order = order;
        this.requiredLevel = requiredLevel;
        this.requiredRebirths = requiredRebirths;
        this.costCurrency = costCurrency;
        this.costAmount = costAmount;
        this.radius = radius;
        this.maxMobs = maxMobs;
        this.spawn = spawn;
        this.mobSpawns = List.copyOf(mobSpawns);
        this.mobs = List.copyOf(mobs);
        this.boss = boss;
        this.totalWeight = mobs.stream().mapToInt(MobType::weight).sum();
    }

    public String id() {
        return id;
    }

    /** MiniMessage display name. */
    public String displayName() {
        return displayName;
    }

    public Material icon() {
        return icon;
    }

    public int order() {
        return order;
    }

    public int requiredLevel() {
        return requiredLevel;
    }

    public int requiredRebirths() {
        return requiredRebirths;
    }

    public String costCurrency() {
        return costCurrency;
    }

    public double costAmount() {
        return costAmount;
    }

    /** Players further than this from the spawn leave the zone automatically. 0 disables the check. */
    public double radius() {
        return radius;
    }

    /** Per-player mob cap for this zone, or 0 to use the global default. */
    public int maxMobs() {
        return maxMobs;
    }

    public LocationRef spawn() {
        return spawn;
    }

    /** @return the spawn location, or null if it is not set or its world is not loaded */
    public Location spawnLocation() {
        return spawn == null ? null : spawn.toLocation();
    }

    public List<LocationRef> mobSpawns() {
        return mobSpawns;
    }

    public List<MobType> mobs() {
        return mobs;
    }

    /** @return the boss definition or null if the zone has none */
    public MobType boss() {
        return boss;
    }

    public boolean isReady() {
        return spawnLocation() != null && !mobs.isEmpty();
    }

    /** Weighted random pick. */
    public MobType randomMob() {
        if (mobs.isEmpty()) return null;
        int roll = ThreadLocalRandom.current().nextInt(Math.max(1, totalWeight));
        for (MobType type : mobs) {
            roll -= type.weight();
            if (roll < 0) return type;
        }
        return mobs.get(mobs.size() - 1);
    }
}
