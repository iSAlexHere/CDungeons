package net.celestialmc.dungeons.display;

import io.papermc.paper.scoreboard.numbers.NumberFormat;
import net.celestialmc.dungeons.CelestialDungeons;
import net.celestialmc.dungeons.data.PlayerData;
import net.celestialmc.dungeons.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Score;
import org.bukkit.scoreboard.Scoreboard;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Per-player sidebar. Each line is a fixed score entry whose display name is replaced, and only
 * lines whose text actually changed are re-sent, so there is no flicker and little traffic.
 */
public final class ScoreboardManager {

    private static final int MAX_LINES = 15;

    private static final class Board {
        final Scoreboard scoreboard;
        final Objective objective;
        final String[] last = new String[MAX_LINES];
        String lastTitle = "";
        int lines;

        Board(Scoreboard scoreboard, Objective objective) {
            this.scoreboard = scoreboard;
            this.objective = objective;
        }
    }

    private final CelestialDungeons plugin;
    private final Map<UUID, Board> boards = new HashMap<>();
    private BukkitTask task;

    public ScoreboardManager(CelestialDungeons plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        if (task != null) task.cancel();
        task = null;
        if (!plugin.getConfig().getBoolean("scoreboard.enabled", true)) {
            for (UUID uuid : List.copyOf(boards.keySet())) {
                Player player = Bukkit.getPlayer(uuid);
                if (player != null) remove(player);
            }
            boards.clear();
            return;
        }
        long interval = Math.max(5, plugin.getConfig().getLong("scoreboard.update-ticks", 20));
        task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            for (Player player : Bukkit.getOnlinePlayers()) update(player);
        }, interval, interval);
    }

    private void update(Player player) {
        PlayerData data = plugin.data().get(player);
        if (data == null) return;
        boolean show = !plugin.getConfig().getBoolean("scoreboard.only-in-dungeon", false) || plugin.dungeons().session(player) != null;
        Board board = boards.get(player.getUniqueId());
        if (!show) {
            if (board != null) remove(player);
            return;
        }
        if (board == null) {
            Scoreboard scoreboard = Bukkit.getScoreboardManager().getNewScoreboard();
            Objective objective = scoreboard.registerNewObjective("cdungeons", Criteria.DUMMY, Text.mm(""));
            objective.setDisplaySlot(DisplaySlot.SIDEBAR);
            board = new Board(scoreboard, objective);
            boards.put(player.getUniqueId(), board);
        }
        // Another plugin may have swapped the scoreboard; take it back.
        if (player.getScoreboard() != board.scoreboard) player.setScoreboard(board.scoreboard);

        String title = plugin.placeholders().apply(plugin.getConfig().getString("scoreboard.title", "<bold>DUNGEONS"), player, data);
        if (!title.equals(board.lastTitle)) {
            board.objective.displayName(Text.mm(title));
            board.lastTitle = title;
        }
        List<String> lines = plugin.getConfig().getStringList("scoreboard.lines");
        int count = Math.min(MAX_LINES, lines.size());
        for (int i = 0; i < count; i++) {
            String text = plugin.placeholders().apply(lines.get(i), player, data);
            if (text.equals(board.last[i]) && i < board.lines) continue;
            Score score = board.objective.getScore("line" + i);
            score.setScore(count - i);
            score.customName(Text.mm(text));
            score.numberFormat(NumberFormat.blank());
            board.last[i] = text;
        }
        for (int i = count; i < board.lines; i++) {
            board.scoreboard.resetScores("line" + i);
            board.last[i] = null;
        }
        if (count != board.lines) {
            // Line count changed: scores (= vertical order) must be rewritten for every line.
            for (int i = 0; i < count; i++) board.objective.getScore("line" + i).setScore(count - i);
            board.lines = count;
        }
    }

    public void remove(Player player) {
        Board board = boards.remove(player.getUniqueId());
        if (board != null && player.isOnline() && player.getScoreboard() == board.scoreboard) {
            player.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
        }
    }

    public void shutdown() {
        if (task != null) task.cancel();
        for (Player player : Bukkit.getOnlinePlayers()) remove(player);
        boards.clear();
    }
}
