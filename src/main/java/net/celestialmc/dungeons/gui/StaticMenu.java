package net.celestialmc.dungeons.gui;

import net.celestialmc.dungeons.CelestialDungeons;
import net.celestialmc.dungeons.data.PlayerData;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

/**
 * A menu made only of configured items with placeholders and actions. The main, rebirth and stats
 * menus are static menus, and so is any extra file an admin drops into guis/.
 */
public final class StaticMenu extends Menu {

    public StaticMenu(CelestialDungeons plugin, Player viewer, PlayerData data, YamlConfiguration config) {
        super(plugin, viewer, data, config);
    }
}
