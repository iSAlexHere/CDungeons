package net.celestialmc.dungeons.display;

import net.celestialmc.dungeons.CelestialDungeons;
import net.celestialmc.dungeons.util.NumberFormatter;
import net.celestialmc.dungeons.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Groups rewards into a single action bar line ("+$1.2K  +14 ☠  +80 XP") instead of one chat
 * message per kill. Gains keep adding up while the player keeps killing and reset after a pause.
 */
public final class RewardDisplay {

    private static final class Tally {
        final Map<String, Double> amounts = new LinkedHashMap<>();
        long lastGain;
        boolean changed;
    }

    private final CelestialDungeons plugin;
    private final Map<UUID, Tally> tallies = new HashMap<>();
    private final Map<UUID, Long> hintCooldown = new HashMap<>();

    public RewardDisplay(CelestialDungeons plugin) {
        this.plugin = plugin;
        Bukkit.getScheduler().runTaskTimer(plugin, this::flush, 5L, 5L);
    }

    /** @param key a currency id or "xp" */
    public void add(Player player, String key, double amount) {
        if (amount <= 0 || !plugin.getConfig().getBoolean("action-bar.enabled", true)) return;
        Tally tally = tallies.computeIfAbsent(player.getUniqueId(), id -> new Tally());
        tally.amounts.merge(key, amount, Double::sum);
        tally.lastGain = System.currentTimeMillis();
        tally.changed = true;
    }

    /** Short action bar notice, rate limited so repeated failed hits do not flicker. */
    public void hint(Player player, String messageKey) {
        long now = System.currentTimeMillis();
        Long last = hintCooldown.get(player.getUniqueId());
        if (last != null && now - last < 2000) return;
        hintCooldown.put(player.getUniqueId(), now);
        String text = plugin.messages().raw(messageKey);
        if (!text.isEmpty()) player.sendActionBar(Text.mm(text));
    }

    public void clear(UUID uuid) {
        tallies.remove(uuid);
        hintCooldown.remove(uuid);
    }

    private void flush() {
        if (tallies.isEmpty()) return;
        long now = System.currentTimeMillis();
        long resetAfter = plugin.getConfig().getLong("action-bar.combine-window-ms", 2500);
        String separator = plugin.getConfig().getString("action-bar.separator", " <dark_gray>| ");
        String xpFormat = plugin.getConfig().getString("action-bar.xp-format", "<aqua>+{amount} XP");
        for (Iterator<Map.Entry<UUID, Tally>> iterator = tallies.entrySet().iterator(); iterator.hasNext(); ) {
            Map.Entry<UUID, Tally> entry = iterator.next();
            Tally tally = entry.getValue();
            if (now - tally.lastGain > resetAfter) {
                iterator.remove();
                continue;
            }
            if (!tally.changed) continue;
            tally.changed = false;
            Player player = Bukkit.getPlayer(entry.getKey());
            if (player == null) {
                iterator.remove();
                continue;
            }
            StringBuilder line = new StringBuilder();
            for (Map.Entry<String, Double> amount : tally.amounts.entrySet()) {
                if (line.length() > 0) line.append(separator);
                if (amount.getKey().equals("xp")) {
                    line.append(xpFormat.replace("{amount}", NumberFormatter.format(amount.getValue())));
                } else {
                    line.append("<white>+</white>").append(plugin.currencies().display(amount.getKey(), amount.getValue()));
                }
            }
            player.sendActionBar(Text.mm(line.toString()));
        }
    }
}
