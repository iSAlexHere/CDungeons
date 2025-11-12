package es.celestial.celestialdungeons.manager;

import es.celestial.celestialdungeons.CelestialDungeons;
import es.celestial.celestialdungeons.storage.data.EdPlayer;
import es.celestial.celestialdungeons.util.Logger;
import es.celestial.celestialdungeons.util.MessageUtil;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Manager for action bar messages
 */
public class ActionbarManager {

    private final CelestialDungeons plugin;
    private final Map<UUID, Long> lastCombatTime;
    private final Map<UUID, String> lastActionBar;

    public ActionbarManager(CelestialDungeons plugin) {
        this.plugin = plugin;
        this.lastCombatTime = new HashMap<>();
        this.lastActionBar = new HashMap<>();
        startUpdateTask();
    }

    /**
     * Load action bar data
     */
    public void load() {
        Logger.debug("ActionbarManager loaded");
    }

    /**
     * Reload action bar data
     */
    public void reload() {
        Logger.debug("ActionbarManager reloaded");
    }

    /**
     * Send action bar message to player
     */
    public void sendActionBar(Player player, String message) {
        player.spigot().sendMessage(ChatMessageType.ACTION_BAR,
            new TextComponent(MessageUtil.colorize(message)));
    }

    /**
     * Send combat info to action bar
     */
    public void sendCombatInfo(Player player, String mobName, double health) {
        String message = "&cIn Combat &7- &e" + mobName + " &7(&c" + (int) health + " HP&7)";
        sendActionBar(player, message);
    }

    /**
     * Send zone info to action bar
     */
    public void sendZoneInfo(Player player, String zoneName, int stage) {
        String message = "&eZone: &f" + zoneName + " &8| &eStage: &f" + stage;
        sendActionBar(player, message);
    }

    /**
     * Send cooldown info to action bar
     */
    public void sendCooldown(Player player, int seconds) {
        String message = "&cCooldown: &e" + seconds + "s";
        sendActionBar(player, message);
    }

    /**
     * Clear action bar
     */
    public void clearActionBar(Player player) {
        sendActionBar(player, "");
    }

    /**
     * Mark player as in combat
     */
    public void markCombat(Player player) {
        lastCombatTime.put(player.getUniqueId(), System.currentTimeMillis());
    }

    /**
     * Check if player is in combat (within last 5 seconds)
     */
    public boolean isInCombat(Player player) {
        Long lastTime = lastCombatTime.get(player.getUniqueId());
        if (lastTime == null) return false;
        return (System.currentTimeMillis() - lastTime) < 5000; // 5 seconds
    }

    /**
     * Update player action bar with relevant info
     */
    public void updatePlayerActionBar(Player player) {
        EdPlayer edPlayer = plugin.getStorageManager().getPlayer(player.getUniqueId());
        if (edPlayer == null) return;

        // Don't update if player is in combat (combat messages have priority)
        if (isInCombat(player)) return;

        StringBuilder message = new StringBuilder();

        // Show sword level and exp
        int swordLevel = edPlayer.getSwordLevel();
        double swordExp = edPlayer.getSwordExp();
        double requiredExp = plugin.getToolExpManager().getRequiredExp(swordLevel);
        int progressPercent = (int) ((swordExp / requiredExp) * 100);

        message.append("&6⚔ Lv.").append(swordLevel)
               .append(" &7[").append(progressPercent).append("%]");

        // Show rebirths if player has any
        if (edPlayer.getRebirths() > 0) {
            message.append(" &8| &d✦").append(edPlayer.getRebirths());
        }

        // Show zone if in one
        if (edPlayer.isInZone()) {
            message.append(" &8| &eZone: &f").append(edPlayer.getCurrentZoneId())
                   .append(" &7(Stage ").append(edPlayer.getCurrentStage()).append(")");
        }

        // Show money
        double money = edPlayer.getCurrency("money");
        message.append(" &8| &6$").append(String.format("%.0f", money));

        String finalMessage = message.toString();

        // Only send if different from last message (to reduce spam)
        String lastMsg = lastActionBar.get(player.getUniqueId());
        if (!finalMessage.equals(lastMsg)) {
            sendActionBar(player, finalMessage);
            lastActionBar.put(player.getUniqueId(), finalMessage);
        }
    }

    /**
     * Start periodic action bar update task
     */
    private void startUpdateTask() {
        Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                updatePlayerActionBar(player);
            }
        }, 20L, 20L); // Every second

        Logger.debug("ActionBar update task started");
    }
}
