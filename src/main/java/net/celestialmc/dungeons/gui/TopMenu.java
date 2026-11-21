package net.celestialmc.dungeons.gui;

import net.celestialmc.dungeons.CelestialDungeons;
import net.celestialmc.dungeons.currency.Currency;
import net.celestialmc.dungeons.data.PlayerData;
import net.celestialmc.dungeons.leaderboard.TopEntry;
import net.celestialmc.dungeons.util.NumberFormatter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;

/** Leaderboard viewer. Reads only the cached boards, never the database. */
public final class TopMenu extends Menu {

    private final String type;

    public TopMenu(CelestialDungeons plugin, Player viewer, PlayerData data, YamlConfiguration config, String type) {
        super(plugin, viewer, data, config);
        this.type = type;
    }

    /** Display name of a leaderboard type: the currency name or the "top.type-*" message. */
    public static String typeName(CelestialDungeons plugin, String type) {
        Currency currency = plugin.currencies().get(type);
        return currency != null ? currency.displayName() : plugin.messages().raw("top.type-" + type);
    }

    @Override
    protected String[] context() {
        return new String[]{"type", typeName(plugin, type), "type_id", type,
                "position", plugin.placeholders().value("position_" + type, data, viewer)};
    }

    @Override
    protected void draw() {
        List<Integer> slots = slotList(config, "entry-slots");
        List<TopEntry> entries = plugin.leaderboards().top(type);
        ConfigurationSection entryTemplate = config.getConfigurationSection("templates.entry");
        ConfigurationSection emptyTemplate = config.getConfigurationSection("templates.empty");
        for (int i = 0; i < slots.size(); i++) {
            String position = String.valueOf(i + 1);
            if (i < entries.size() && entryTemplate != null) {
                TopEntry entry = entries.get(i);
                ItemStack item = item(entryTemplate, null, "position", position, "name", entry.name(),
                        "value", NumberFormatter.format(entry.value()), "type", typeName(plugin, type));
                skull(item, entry.uuid());
                set(slots.get(i), item, null);
            } else if (emptyTemplate != null) {
                set(slots.get(i), item(emptyTemplate, null, "position", position, "type", typeName(plugin, type)), null);
            }
        }
    }
}
