package net.celestialmc.dungeons.gui;

import net.celestialmc.dungeons.CelestialDungeons;
import net.celestialmc.dungeons.api.event.DungeonLeaveEvent;
import net.celestialmc.dungeons.data.PlayerData;
import net.celestialmc.dungeons.sword.SwordManager;
import net.celestialmc.dungeons.util.Text;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Base of every GUI. A menu is its own {@link InventoryHolder}, so the click listener recognises
 * plugin inventories by type instead of by title. Layout comes from a YML file in guis/:
 * title, size, filler, static "items" (with actions) and, for dynamic menus, slot lists and
 * item templates.
 */
public abstract class Menu implements InventoryHolder {

    protected final CelestialDungeons plugin;
    protected final Player viewer;
    /** Profile the placeholders are read from; usually the viewer's own. */
    protected final PlayerData data;
    protected final YamlConfiguration config;
    private final Map<Integer, Consumer<InventoryClickEvent>> handlers = new HashMap<>();
    private Inventory inventory;

    protected Menu(CelestialDungeons plugin, Player viewer, PlayerData data, YamlConfiguration config) {
        this.plugin = plugin;
        this.viewer = viewer;
        this.data = data;
        this.config = config;
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }

    /** Extra replacements applied to the title and to static items (e.g. {type} in the top menu). */
    protected String[] context() {
        return new String[0];
    }

    /** Dynamic content; static items and the filler are handled by the base class. */
    protected void draw() {
    }

    public void open() {
        int size = Math.max(9, Math.min(54, config.getInt("size", 27) / 9 * 9));
        Component title = Text.mm(text(config.getString("title", "Menu"), context()));
        inventory = Bukkit.createInventory(this, size, title);
        render();
        viewer.openInventory(inventory);
    }

    /** Redraws everything in place (after a purchase, toggle...). */
    public void render() {
        inventory.clear();
        handlers.clear();
        ConfigurationSection items = config.getConfigurationSection("items");
        if (items != null) {
            for (String key : items.getKeys(false)) {
                ConfigurationSection section = items.getConfigurationSection(key);
                if (section == null) continue;
                ItemStack item = item(section, null, context());
                List<String> actions = actions(section);
                for (int slot : slots(section)) {
                    set(slot, item, actions.isEmpty() ? null : event -> actions.forEach(this::runAction));
                }
            }
        }
        draw();
        ConfigurationSection filler = config.getConfigurationSection("filler");
        if (filler != null && filler.getBoolean("enabled", true)) {
            ItemStack item = item(filler, null);
            for (int slot = 0; slot < inventory.getSize(); slot++) {
                ItemStack existing = inventory.getItem(slot);
                if (existing == null || existing.isEmpty()) inventory.setItem(slot, item);
            }
        }
    }

    protected void set(int slot, ItemStack item, Consumer<InventoryClickEvent> handler) {
        if (slot < 0 || slot >= inventory.getSize()) return;
        inventory.setItem(slot, item);
        if (handler != null) handlers.put(slot, handler);
        else handlers.remove(slot);
    }

    void click(InventoryClickEvent event) {
        Consumer<InventoryClickEvent> handler = handlers.get(event.getSlot());
        if (handler != null) handler.accept(event);
    }

    // ---- config helpers -------------------------------------------------------------------------

    /** Explicit {key} replacements first, then the shared placeholder resolver (and PlaceholderAPI). */
    protected String text(String raw, String... keyValues) {
        return plugin.placeholders().apply(Text.replace(raw, keyValues), viewer, data);
    }

    /** Reads "slot: 4", "slots: [1, 2, 3]" or ranges like "slots: ['0-8', 17]". */
    protected static List<Integer> slots(ConfigurationSection section) {
        return section.contains("slots") ? slotList(section, "slots") : section.contains("slot") ? slotList(section, "slot") : List.of();
    }

    protected static List<Integer> slotList(ConfigurationSection section, String path) {
        List<Integer> result = new ArrayList<>();
        Object raw = section.get(path);
        List<?> entries = raw instanceof List<?> list ? list : raw == null ? List.of() : List.of(raw);
        for (Object entry : entries) {
            String value = String.valueOf(entry).trim();
            try {
                int dash = value.indexOf('-', 1);
                if (dash > 0) {
                    int from = Integer.parseInt(value.substring(0, dash).trim());
                    int to = Integer.parseInt(value.substring(dash + 1).trim());
                    for (int slot = from; slot <= to && result.size() < 54; slot++) result.add(slot);
                } else {
                    result.add(Integer.parseInt(value));
                }
            } catch (NumberFormatException ignored) {
                // bad entry in the gui file: skip it
            }
        }
        return result;
    }

    private static List<String> actions(ConfigurationSection section) {
        if (section.isList("actions")) return section.getStringList("actions");
        String single = section.getString("action");
        return single == null || single.isBlank() ? List.of() : List.of(single);
    }

    /**
     * Builds an item from a config section: material, amount, name, lore, custom-model-data, glow,
     * skull-owner. Lore lines may expand to several lines when a replacement contains "\n".
     *
     * @param fallback material used when the section has no "material" (zone icon, enchant icon...)
     */
    protected ItemStack item(ConfigurationSection section, Material fallback, String... keyValues) {
        Material material = section.contains("material") ? Material.matchMaterial(text(section.getString("material", ""), keyValues)) : fallback;
        if (material == null || !material.isItem() || material.isAir()) material = fallback != null ? fallback : Material.STONE;
        ItemStack item = new ItemStack(material, Math.max(1, Math.min(material.getMaxStackSize(), section.getInt("amount", 1))));
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;
        if (section.contains("name")) meta.displayName(Text.item(text(section.getString("name", ""), keyValues)));
        if (section.contains("lore")) {
            List<Component> lore = new ArrayList<>();
            for (String line : section.getStringList("lore")) {
                String resolved = text(line, keyValues);
                // A line that consisted only of a now-empty placeholder (e.g. {description}) is dropped.
                if (resolved.isEmpty() && !line.isEmpty()) continue;
                for (String part : resolved.split("\n")) lore.add(Text.item(part));
            }
            meta.lore(lore);
        }
        int customModelData = section.getInt("custom-model-data", 0);
        if (customModelData > 0) SwordManager.setModelData(meta, customModelData);
        if (section.getBoolean("glow", false)) meta.setEnchantmentGlintOverride(true);
        meta.addItemFlags(ItemFlag.values());
        if (meta instanceof SkullMeta skull && section.getBoolean("skull-owner", false)) {
            skull.setOwningPlayer(Bukkit.getOfflinePlayer(data.uuid()));
        }
        item.setItemMeta(meta);
        return item;
    }

    /** Sets a player head's skin by UUID (used by the leaderboard entries). */
    protected static void skull(ItemStack item, UUID owner) {
        if (item.getItemMeta() instanceof SkullMeta skull) {
            skull.setOwningPlayer(Bukkit.getOfflinePlayer(owner));
            item.setItemMeta(skull);
        }
    }

    // ---- actions --------------------------------------------------------------------------------

    /**
     * Actions usable in any gui file: close, refresh, open:&lt;menu&gt;, top:&lt;type&gt;, player:&lt;command&gt;,
     * console:&lt;command&gt;, rebirth, toggle-autorebirth, toggle-autofight, leave.
     */
    protected void runAction(String action) {
        String name = action.trim();
        String argument = "";
        int colon = name.indexOf(':');
        if (colon != -1) {
            argument = name.substring(colon + 1).trim();
            name = name.substring(0, colon).trim();
        }
        switch (name.toLowerCase(java.util.Locale.ROOT)) {
            case "close" -> viewer.closeInventory();
            case "refresh" -> render();
            case "open" -> plugin.guis().open(viewer, argument);
            case "top" -> plugin.guis().openTop(viewer, argument);
            case "player" -> {
                viewer.closeInventory();
                viewer.performCommand(Text.replace(argument, "player", viewer.getName()));
            }
            case "console" -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), Text.replace(argument, "player", viewer.getName()));
            case "rebirth" -> {
                plugin.rebirths().rebirth(viewer, false);
                if (viewer.getOpenInventory().getTopInventory() == getInventory()) render();
            }
            case "toggle-autorebirth" -> {
                PlayerData own = plugin.data().get(viewer);
                if (own == null) return;
                if (!viewer.hasPermission("dungeons.autorebirth")) {
                    plugin.messages().send(viewer, "general.no-permission");
                    return;
                }
                own.setAutoRebirth(!own.autoRebirth());
                plugin.messages().send(viewer, own.autoRebirth() ? "rebirth.auto-enabled" : "rebirth.auto-disabled");
                render();
            }
            case "toggle-autofight" -> {
                viewer.performCommand("autofight");
                render();
            }
            case "leave" -> {
                viewer.closeInventory();
                plugin.dungeons().leave(viewer, DungeonLeaveEvent.Reason.COMMAND, true);
            }
            default -> plugin.getLogger().warning("Unknown gui action '" + action + "'");
        }
    }
}
