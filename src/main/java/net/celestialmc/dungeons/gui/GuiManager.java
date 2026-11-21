package net.celestialmc.dungeons.gui;

import net.celestialmc.dungeons.CelestialDungeons;
import net.celestialmc.dungeons.data.PlayerData;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;

import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Loads guis/*.yml, opens menus and routes inventory events to them. */
public final class GuiManager implements Listener {

    /** Files shipped in the jar. Any other .yml in guis/ becomes a static menu openable with "open:<name>". */
    public static final List<String> DEFAULTS = List.of("main", "zones", "enchants", "rebirth", "boosters", "stats", "top");

    private final CelestialDungeons plugin;
    private final Map<String, YamlConfiguration> configs = new HashMap<>();

    public GuiManager(CelestialDungeons plugin) {
        this.plugin = plugin;
        load();
    }

    public void load() {
        closeAll();
        configs.clear();
        File folder = new File(plugin.getDataFolder(), "guis");
        File[] files = folder.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files == null) return;
        for (File file : files) {
            String name = file.getName().substring(0, file.getName().length() - 4).toLowerCase(Locale.ROOT);
            configs.put(name, YamlConfiguration.loadConfiguration(file));
        }
    }

    /** Closes every open plugin menu (reload/disable) so no stale layout or handler stays clickable. */
    public void closeAll() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (menu(player.getOpenInventory()) != null) player.closeInventory();
        }
    }

    /** @return the plugin menu shown in the view's top inventory, or null */
    private static Menu menu(InventoryView view) {
        Inventory top = view == null ? null : view.getTopInventory();
        return top != null && top.getHolder() instanceof Menu menu ? menu : null;
    }

    public boolean exists(String name) {
        return configs.containsKey(name.toLowerCase(Locale.ROOT));
    }

    /** Opens a menu showing the viewer's own data. */
    public void open(Player viewer, String name) {
        PlayerData data = plugin.data().get(viewer);
        if (data != null) open(viewer, name, data);
    }

    /** Opens a menu whose placeholders are read from another profile (/stats &lt;player&gt;). */
    public void open(Player viewer, String name, PlayerData data) {
        String key = name.toLowerCase(Locale.ROOT);
        YamlConfiguration config = configs.get(key);
        if (config == null) {
            plugin.getLogger().warning("GUI '" + name + "' does not exist (missing guis/" + key + ".yml)");
            return;
        }
        Menu menu = switch (key) {
            case "zones" -> new ZonesMenu(plugin, viewer, data, config);
            case "enchants" -> new EnchantsMenu(plugin, viewer, data, config);
            case "boosters" -> new BoostersMenu(plugin, viewer, data, config);
            case "top" -> new TopMenu(plugin, viewer, data, config, plugin.getConfig().getString("leaderboards.default-type", "kills"));
            default -> new StaticMenu(plugin, viewer, data, config);
        };
        menu.open();
    }

    public void openTop(Player viewer, String type) {
        PlayerData data = plugin.data().get(viewer);
        YamlConfiguration config = configs.get("top");
        String key = type.toLowerCase(Locale.ROOT);
        if (data == null || config == null || !plugin.leaderboards().isType(key)) return;
        new TopMenu(plugin, viewer, data, config, key).open();
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onClick(InventoryClickEvent event) {
        Menu menu = menu(event.getView());
        if (menu == null) return;
        // Cancel everything, including clicks in the player's own inventory (shift-click, collect-to-cursor).
        event.setCancelled(true);
        if (event.getClickedInventory() == event.getView().getTopInventory() && event.getWhoClicked() instanceof Player) {
            menu.click(event);
        }
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onDrag(InventoryDragEvent event) {
        if (menu(event.getView()) != null) event.setCancelled(true);
    }
}
