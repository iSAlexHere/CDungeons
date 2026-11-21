package net.celestialmc.dungeons.display;

import net.celestialmc.dungeons.CelestialDungeons;
import net.celestialmc.dungeons.data.PlayerData;
import net.celestialmc.dungeons.dungeon.Dungeon;
import net.celestialmc.dungeons.dungeon.DungeonSession;
import net.celestialmc.dungeons.hook.PapiHook;
import net.celestialmc.dungeons.leaderboard.TopEntry;
import net.celestialmc.dungeons.util.NumberFormatter;
import net.celestialmc.dungeons.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * One resolver for every value the plugin can display. Configs use {@code {key}}; the
 * PlaceholderAPI expansion exposes the very same keys as {@code %cdungeons_key%}.
 */
public final class Placeholders {

    private static final Pattern TOKEN = Pattern.compile("\\{([a-z0-9_]+)}");

    private final CelestialDungeons plugin;

    public Placeholders(CelestialDungeons plugin) {
        this.plugin = plugin;
    }

    /**
     * Replaces {key} tokens (unknown ones are left untouched for the caller) and then, if
     * PlaceholderAPI is installed and a player is given, %papi% placeholders.
     *
     * @param player the viewer, may be null
     * @param data   the profile the values are read from, may be null
     */
    public String apply(String text, Player player, PlayerData data) {
        if (text == null || text.isEmpty()) return "";
        if (text.indexOf('{') != -1) {
            Matcher matcher = TOKEN.matcher(text);
            StringBuilder out = new StringBuilder(text.length() + 16);
            while (matcher.find()) {
                String value = value(matcher.group(1), data, player);
                matcher.appendReplacement(out, Matcher.quoteReplacement(value == null ? matcher.group() : value));
            }
            matcher.appendTail(out);
            text = out.toString();
        }
        if (player != null && text.indexOf('%') != -1) text = PapiHook.apply(player, text);
        return text;
    }

    /** @return the value for a key, or null if the key is unknown */
    public String value(String key, PlayerData data, Player player) {
        if (key.startsWith("top_")) return top(key.substring(4));
        if (data == null) return null;
        switch (key) {
            case "player":
                return data.name();
            case "level":
                return String.valueOf(data.level());
            case "max_level":
                return String.valueOf(plugin.levels().maxLevel());
            case "xp":
                return NumberFormatter.format(data.xp());
            case "xp_raw":
                return String.valueOf(Math.floor(data.xp()));
            case "xp_required":
                return NumberFormatter.format(plugin.levels().required(data.level()));
            case "xp_required_raw":
                return String.valueOf(Math.ceil(plugin.levels().required(data.level())));
            case "xp_percent":
                return String.valueOf((int) Math.floor(xpProgress(data) * 100));
            case "xp_bar":
                return Text.bar(xpProgress(data), 20, "<green>", "<dark_gray>", "|");
            case "rebirths":
                return String.valueOf(data.rebirths());
            case "rebirth_points":
                return NumberFormatter.format(data.rebirthPoints());
            case "rebirth_points_raw":
                return String.valueOf(data.rebirthPoints());
            case "rebirth_required_level":
                return String.valueOf(plugin.rebirths().requiredLevel(data));
            case "rebirth_cost":
                return plugin.currencies().display(plugin.rebirths().costCurrency(), plugin.rebirths().cost(data));
            case "rebirth_next_points":
                return NumberFormatter.format(plugin.rebirths().points(data));
            case "rebirth_ready":
                return plugin.messages().raw(plugin.rebirths().canRebirth(data) ? "words.yes" : "words.no");
            case "kills":
                return NumberFormatter.format(data.kills());
            case "kills_raw":
                return String.valueOf(data.kills());
            case "boss_kills":
                return NumberFormatter.format(data.bossKills());
            case "boss_kills_raw":
                return String.valueOf(data.bossKills());
            case "autorebirth":
                return plugin.messages().raw(data.autoRebirth() ? "words.enabled" : "words.disabled");
            case "autofight":
                return plugin.messages().raw(plugin.autofight().isEnabled(data.uuid()) ? "words.enabled" : "words.disabled");
            case "damage":
                return NumberFormatter.format(plugin.getConfig().getDouble("combat.base-damage", 5.0)
                        * plugin.multipliers().get(owner(data, player), data, "damage"));
            case "zone", "zone_name", "zone_kills", "boss_progress", "boss_required", "mobs_alive":
                return zone(key, data);
            default:
                break;
        }
        if (key.startsWith("balance_")) {
            String rest = key.substring(8);
            if (rest.endsWith("_raw")) {
                String id = rest.substring(0, rest.length() - 4);
                return plugin.currencies().exists(id) ? String.valueOf(data.balance(id)) : null;
            }
            if (rest.endsWith("_display")) {
                String id = rest.substring(0, rest.length() - 8);
                return plugin.currencies().exists(id) ? plugin.currencies().display(id, data.balance(id)) : null;
            }
            return plugin.currencies().exists(rest) ? NumberFormatter.format(data.balance(rest)) : null;
        }
        if (key.startsWith("rebirth_multiplier_")) {
            return NumberFormatter.format(plugin.rebirths().multiplier(data, key.substring(19)));
        }
        if (key.startsWith("rebirth_next_multiplier_")) {
            return NumberFormatter.format(plugin.rebirths().multiplierAt(data.rebirths() + 1, key.substring(24)));
        }
        if (key.startsWith("multiplier_")) {
            return NumberFormatter.format(plugin.multipliers().get(owner(data, player), data, key.substring(11)));
        }
        if (key.startsWith("booster_")) {
            return NumberFormatter.format(plugin.boosters().multiplier(data, key.substring(8)));
        }
        if (key.startsWith("enchant_")) {
            return plugin.enchants().get(key.substring(8)) == null ? null : String.valueOf(data.enchantLevel(key.substring(8)));
        }
        if (key.startsWith("position_")) {
            int position = plugin.leaderboards().position(key.substring(9), data.uuid());
            return position == 0 ? plugin.messages().raw("words.unranked") : String.valueOf(position);
        }
        return null;
    }

    /** Permission/provider multipliers need the online player the profile belongs to. */
    private Player owner(PlayerData data, Player viewer) {
        if (viewer != null && viewer.getUniqueId().equals(data.uuid())) return viewer;
        return Bukkit.getPlayer(data.uuid());
    }

    private double xpProgress(PlayerData data) {
        if (data.level() >= plugin.levels().maxLevel()) return 1;
        return Math.max(0, Math.min(1, data.xp() / plugin.levels().required(data.level())));
    }

    private String zone(String key, PlayerData data) {
        Player owner = Bukkit.getPlayer(data.uuid());
        DungeonSession session = owner == null ? null : plugin.dungeons().session(owner);
        Dungeon dungeon = session == null ? null : session.dungeon();
        return switch (key) {
            case "zone" -> dungeon == null ? "none" : dungeon.id();
            case "zone_name" -> dungeon == null ? plugin.messages().raw("words.no-zone") : dungeon.displayName();
            case "zone_kills" -> dungeon == null ? "0" : NumberFormatter.format(data.zoneKills(dungeon.id()));
            case "boss_progress" -> dungeon == null ? "0" : String.valueOf(data.bossProgress(dungeon.id()));
            case "boss_required" -> dungeon == null || dungeon.boss() == null ? "0" : String.valueOf(dungeon.boss().everyKills());
            default -> session == null ? "0" : String.valueOf(session.mobs().size());
        };
    }

    /** top_&lt;type&gt;_&lt;position&gt;_name | _value | _value_raw (type may itself contain underscores). */
    private String top(String rest) {
        String field;
        if (rest.endsWith("_value_raw")) field = "_value_raw";
        else if (rest.endsWith("_value")) field = "_value";
        else if (rest.endsWith("_name")) field = "_name";
        else return null;
        String body = rest.substring(0, rest.length() - field.length());
        int split = body.lastIndexOf('_');
        if (split <= 0) return null;
        int position;
        try {
            position = Integer.parseInt(body.substring(split + 1));
        } catch (NumberFormatException e) {
            return null;
        }
        String type = body.substring(0, split);
        if (!plugin.leaderboards().isType(type)) return null;
        TopEntry entry = plugin.leaderboards().entry(type, position);
        return switch (field) {
            case "_name" -> entry == null ? plugin.messages().raw("words.empty-rank") : entry.name();
            case "_value" -> entry == null ? "0" : NumberFormatter.format(entry.value());
            default -> entry == null ? "0" : String.valueOf(entry.value());
        };
    }
}
