package net.celestialmc.dungeons.gui;

import net.celestialmc.dungeons.CelestialDungeons;
import net.celestialmc.dungeons.booster.Booster;
import net.celestialmc.dungeons.data.PlayerData;
import net.celestialmc.dungeons.util.NumberFormatter;
import net.celestialmc.dungeons.util.Text;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.util.List;

/** Lists the player's active personal boosters followed by the global ones. */
public final class BoostersMenu extends Menu {

    public BoostersMenu(CelestialDungeons plugin, Player viewer, PlayerData data, YamlConfiguration config) {
        super(plugin, viewer, data, config);
    }

    @Override
    protected void draw() {
        List<Integer> slots = slotList(config, "booster-slots");
        int index = 0;
        index = list(data.boosters(), "personal", slots, index);
        index = list(plugin.boosters().global(), "global", slots, index);
        ConfigurationSection empty = config.getConfigurationSection("templates.empty");
        if (index == 0 && empty != null) {
            for (int slot : slots(empty)) set(slot, item(empty, null), null);
        }
    }

    private int list(List<Booster> boosters, String templateName, List<Integer> slots, int index) {
        ConfigurationSection template = config.getConfigurationSection("templates." + templateName);
        if (template == null) return index;
        for (Booster booster : boosters) {
            if (index >= slots.size()) break;
            if (booster.expired()) continue;
            set(slots.get(index++), item(template, null,
                    "multiplier", NumberFormatter.format(booster.multiplier()),
                    "target", plugin.boosters().targetName(booster.target()),
                    "time", Text.duration(booster.remaining()),
                    "source", booster.source()), event -> render());
        }
        return index;
    }
}
