package es.celestial.celestialdungeons.model;

import org.bukkit.Location;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents a dungeon zone
 */
public class Zone {

    private final String id;
    private String displayName;
    private String description;
    private Location spawnLocation;
    private int maxPlayers;
    private List<ZoneStage> stages;
    private boolean enabled;

    public Zone(String id) {
        this.id = id;
        this.displayName = id;
        this.description = "";
        this.maxPlayers = 10;
        this.stages = new ArrayList<>();
        this.enabled = true;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Location getSpawnLocation() {
        return spawnLocation;
    }

    public void setSpawnLocation(Location spawnLocation) {
        this.spawnLocation = spawnLocation;
    }

    public int getMaxPlayers() {
        return maxPlayers;
    }

    public void setMaxPlayers(int maxPlayers) {
        this.maxPlayers = maxPlayers;
    }

    public List<ZoneStage> getStages() {
        return stages;
    }

    public void setStages(List<ZoneStage> stages) {
        this.stages = stages;
    }

    public void addStage(ZoneStage stage) {
        this.stages.add(stage);
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    /**
     * Zone stage class
     */
    public static class ZoneStage {
        private final int stageNumber;
        private List<String> mobIds;
        private int mobCount;
        private Location spawnLocation;

        public ZoneStage(int stageNumber) {
            this.stageNumber = stageNumber;
            this.mobIds = new ArrayList<>();
            this.mobCount = 1;
        }

        public int getStageNumber() {
            return stageNumber;
        }

        public List<String> getMobIds() {
            return mobIds;
        }

        public void setMobIds(List<String> mobIds) {
            this.mobIds = mobIds;
        }

        public int getMobCount() {
            return mobCount;
        }

        public void setMobCount(int mobCount) {
            this.mobCount = mobCount;
        }

        public Location getSpawnLocation() {
            return spawnLocation;
        }

        public void setSpawnLocation(Location spawnLocation) {
            this.spawnLocation = spawnLocation;
        }
    }
}
