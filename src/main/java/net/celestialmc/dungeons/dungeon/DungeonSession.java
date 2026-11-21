package net.celestialmc.dungeons.dungeon;

import net.celestialmc.dungeons.mob.ActiveMob;
import net.kyori.adventure.bossbar.BossBar;
import org.bukkit.entity.Player;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * State of one player inside a zone: their own mobs (the per-player index), their boss and the
 * queue of pending respawns.
 */
public final class DungeonSession {

    private final Player player;
    private Dungeon dungeon;
    private final List<ActiveMob> mobs = new ArrayList<>();
    /** Server-tick timestamps at which a new mob may be spawned, oldest first. */
    private final Deque<Long> respawns = new ArrayDeque<>();
    private ActiveMob boss;
    private BossBar bossBar;
    private long nextAttackTick;

    DungeonSession(Player player, Dungeon dungeon) {
        this.player = player;
        this.dungeon = dungeon;
    }

    public Player player() {
        return player;
    }

    public Dungeon dungeon() {
        return dungeon;
    }

    void setDungeon(Dungeon dungeon) {
        this.dungeon = dungeon;
    }

    /** Regular mobs owned by this player (the boss is separate). Do not modify. */
    public List<ActiveMob> mobs() {
        return mobs;
    }

    /** @return the player's active boss or null */
    public ActiveMob boss() {
        return boss;
    }

    void setBoss(ActiveMob boss) {
        this.boss = boss;
    }

    BossBar bossBar() {
        return bossBar;
    }

    void setBossBar(BossBar bossBar) {
        this.bossBar = bossBar;
    }

    long nextAttackTick() {
        return nextAttackTick;
    }

    void setNextAttackTick(long tick) {
        this.nextAttackTick = tick;
    }

    Deque<Long> respawns() {
        return respawns;
    }

    /** Every living target (mobs + boss) in a fresh list that is safe to iterate while mobs die. */
    public List<ActiveMob> targets() {
        List<ActiveMob> targets = new ArrayList<>(mobs.size() + 1);
        targets.addAll(mobs);
        if (boss != null) targets.add(boss);
        return targets;
    }
}
