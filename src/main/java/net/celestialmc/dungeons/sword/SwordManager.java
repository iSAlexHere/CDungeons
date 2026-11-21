package net.celestialmc.dungeons.sword;

import net.celestialmc.dungeons.CelestialDungeons;
import net.celestialmc.dungeons.data.PlayerData;
import net.celestialmc.dungeons.enchant.Enchant;
import net.celestialmc.dungeons.util.NumberFormatter;
import net.celestialmc.dungeons.util.Text;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * The soulbound dungeon sword. The item itself stores nothing but its owner's UUID (PDC); enchant
 * levels live in the player's profile, and the lore is just a rendering of that profile. Losing or
 * duplicating the item therefore never loses or duplicates progress.
 */
public final class SwordManager {

    private final CelestialDungeons plugin;
    private final NamespacedKey ownerKey;
    private final NamespacedKey attackSpeedKey;

    public SwordManager(CelestialDungeons plugin) {
        this.plugin = plugin;
        this.ownerKey = new NamespacedKey(plugin, "sword_owner");
        this.attackSpeedKey = new NamespacedKey(plugin, "sword_attack_speed");
    }

    public boolean isSword(ItemStack item) {
        return item != null && !item.isEmpty() && item.getPersistentDataContainer().has(ownerKey, PersistentDataType.STRING);
    }

    private boolean isOwnedBy(ItemStack item, UUID uuid) {
        return isSword(item) && uuid.toString().equals(item.getPersistentDataContainer().get(ownerKey, PersistentDataType.STRING));
    }

    /** Builds the sword from scratch for the player's current stats. */
    public ItemStack create(Player player, PlayerData data) {
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("sword");
        Material material = Material.matchMaterial(section == null ? "DIAMOND_SWORD" : section.getString("material", "DIAMOND_SWORD"));
        if (material == null || !material.isItem() || material.isAir()) material = Material.DIAMOND_SWORD;
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        render(meta, player, data, section);
        meta.setUnbreakable(true);
        meta.getPersistentDataContainer().set(ownerKey, PersistentDataType.STRING, player.getUniqueId().toString());
        // Removes the vanilla attack cooldown so spam-clicking and autofight feel responsive.
        meta.addAttributeModifier(Attribute.ATTACK_SPEED, new AttributeModifier(attackSpeedKey, 100,
                AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND));
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_UNBREAKABLE, ItemFlag.HIDE_ENCHANTS);
        int customModelData = section == null ? 0 : section.getInt("custom-model-data", 0);
        if (customModelData > 0) setModelData(meta, customModelData);
        if (section == null || section.getBoolean("glow", true)) meta.setEnchantmentGlintOverride(true);
        item.setItemMeta(meta);
        return item;
    }

    @SuppressWarnings("deprecation") // still the simplest resource-pack compatible way to set a numeric model id
    public static void setModelData(ItemMeta meta, int customModelData) {
        meta.setCustomModelData(customModelData);
    }

    private void render(ItemMeta meta, Player player, PlayerData data, ConfigurationSection section) {
        String name = section == null ? "<aqua>{player}'s Blade" : section.getString("name", "<aqua>{player}'s Blade");
        String enchantLine = section == null ? " <dark_gray>▪ {name} <white>{level}" : section.getString("enchant-line", " <dark_gray>▪ {name} <white>{level}");
        String noEnchants = section == null ? " <dark_gray>None" : section.getString("no-enchants-line", " <dark_gray>None");
        List<String> template = section == null ? List.of("{enchants}") : section.getStringList("lore");

        meta.displayName(Text.item(plugin.placeholders().apply(name, player, data)));
        List<Component> lore = new ArrayList<>();
        for (String line : template) {
            if (line.contains("{enchants}")) {
                boolean any = false;
                for (Enchant enchant : plugin.enchants().all()) {
                    int level = data.enchantLevel(enchant.id());
                    if (level <= 0) continue;
                    any = true;
                    lore.add(Text.item(Text.replace(enchantLine, "name", enchant.displayName(), "level", NumberFormatter.commas(level),
                            "max", NumberFormatter.commas(enchant.maxLevel()))));
                }
                if (!any && !noEnchants.isEmpty()) lore.add(Text.item(noEnchants));
            } else {
                lore.add(Text.item(plugin.placeholders().apply(line, player, data)));
            }
        }
        meta.lore(lore);
    }

    /**
     * Makes sure the player holds exactly one sword of their own: removes foreign or duplicate
     * swords and gives a fresh one if none is found.
     */
    public void ensure(Player player) {
        PlayerData data = plugin.data().get(player);
        if (data == null) return;
        PlayerInventory inventory = player.getInventory();
        boolean found = false;
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            ItemStack item = inventory.getItem(slot);
            if (!isSword(item)) continue;
            if (found || !isOwnedBy(item, player.getUniqueId())) {
                inventory.setItem(slot, null);
            } else {
                found = true;
                inventory.setItem(slot, create(player, data));
            }
        }
        if (isSword(player.getItemOnCursor())) player.setItemOnCursor(null);
        if (found) return;

        ItemStack sword = create(player, data);
        int preferred = Math.max(0, Math.min(8, plugin.getConfig().getInt("sword.slot", 0)));
        ItemStack occupying = inventory.getItem(preferred);
        if (occupying == null || occupying.isEmpty()) {
            inventory.setItem(preferred, sword);
        } else {
            int empty = inventory.firstEmpty();
            if (empty != -1) {
                // Move whatever was in the sword slot out of the way.
                inventory.setItem(empty, occupying);
                inventory.setItem(preferred, sword);
            } else {
                // Full inventory: the sword takes its slot and the displaced item is dropped at the player's feet.
                inventory.setItem(preferred, sword);
                player.getWorld().dropItemNaturally(player.getLocation(), occupying);
            }
        }
    }

    /** Re-renders the lore after enchants or stats changed. No-op if the player has no sword yet. */
    public void update(Player player) {
        PlayerData data = plugin.data().get(player);
        if (data == null) return;
        PlayerInventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            ItemStack item = inventory.getItem(slot);
            if (isOwnedBy(item, player.getUniqueId())) {
                inventory.setItem(slot, create(player, data));
                return;
            }
        }
    }
}
