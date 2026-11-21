package net.celestialmc.dungeons.gui;

import net.celestialmc.dungeons.CelestialDungeons;
import net.celestialmc.dungeons.data.PlayerData;
import net.celestialmc.dungeons.dungeon.Dungeon;
import net.celestialmc.dungeons.dungeon.DungeonSession;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.util.List;

/** Zone selector. Each zone uses the template of its state: current, unlocked, available or locked. */
public final class ZonesMenu extends Menu {

    public ZonesMenu(CelestialDungeons plugin, Player viewer, PlayerData data, YamlConfiguration config) {
        super(plugin, viewer, data, config);
    }

    @Override
    protected void draw() {
        List<Integer> slots = slotList(config, "zone-slots");
        DungeonSession session = plugin.dungeons().session(viewer);
        int index = 0;
        for (Dungeon dungeon : plugin.dungeons().all()) {
            if (index >= slots.size()) break;
            String state;
            if (session != null && session.dungeon().id().equals(dungeon.id())) state = "current";
            else if (plugin.dungeons().isUnlocked(data, dungeon)) state = "unlocked";
            else if (plugin.dungeons().meetsRequirements(data, dungeon)) state = "available";
            else state = "locked";
            ConfigurationSection template = config.getConfigurationSection("templates." + state);
            if (template == null) template = config.getConfigurationSection("templates.unlocked");
            if (template == null) continue;
            set(slots.get(index++), item(template, dungeon.icon(),
                    "zone", dungeon.displayName(),
                    "zone_id", dungeon.id(),
                    "required_level", String.valueOf(dungeon.requiredLevel()),
                    "required_rebirths", String.valueOf(dungeon.requiredRebirths()),
                    "cost", dungeon.costAmount() <= 0 ? plugin.messages().raw("words.free")
                            : plugin.currencies().display(dungeon.costCurrency(), dungeon.costAmount()),
                    "mob_count", String.valueOf(dungeon.mobs().size()),
                    "boss", dungeon.boss() == null ? plugin.messages().raw("words.none") : dungeon.boss().name(),
                    "zone_total_kills", net.celestialmc.dungeons.util.NumberFormatter.format(data.zoneKills(dungeon.id()))),
                    event -> {
                        viewer.closeInventory();
                        plugin.dungeons().enter(viewer, dungeon);
                    });
        }
    }
}
