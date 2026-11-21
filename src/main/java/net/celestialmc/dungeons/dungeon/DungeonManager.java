package net.celestialmc.dungeons.dungeon;

import net.celestialmc.dungeons.CelestialDungeons;
import net.celestialmc.dungeons.api.event.DungeonBossSpawnEvent;
import net.celestialmc.dungeons.api.event.DungeonEnterEvent;
import net.celestialmc.dungeons.api.event.DungeonLeaveEvent;
import net.celestialmc.dungeons.data.PlayerData;
import net.celestialmc.dungeons.mob.ActiveMob;
import net.celestialmc.dungeons.mob.MobType;
import net.celestialmc.dungeons.util.Cfg;
import net.celestialmc.dungeons.util.LocationRef;
import net.celestialmc.dungeons.util.NumberFormatter;
import net.celestialmc.dungeons.util.Text;
import net.kyori.adventure.bossbar.BossBar;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BiFunction;
import java.util.logging.Level;

/**
 * Zones (dungeons.yml), player sessions and the zone tick that drives respawns, bosses and mob
 * attacks. One repeating task serves every session; each session only touches its own mob list.
 */
public final class DungeonManager {

    /** The zone tick runs every this many server ticks. */
    private static final int TICK_INTERVAL = 10;

    private final CelestialDungeons plugin;
    private final File file;
    private final Map<UUID, DungeonSession> sessions = new HashMap<>();
    /** Players with a teleport into a zone in flight, to ignore double clicks. */
    private final Set<UUID> entering = new HashSet<>();
    private YamlConfiguration config = new YamlConfiguration();
    private Map<String, Dungeon> dungeons = new LinkedHashMap<>();
    private long tick;
    /** How players are moved into a zone. Replaceable so tests can run on servers without async teleports. */
    private BiFunction<Player, Location, CompletableFuture<Boolean>> teleporter = Player::teleportAsync;

    public DungeonManager(CelestialDungeons plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "dungeons.yml");
        load();
        Bukkit.getScheduler().runTaskTimer(plugin, this::tick, TICK_INTERVAL, TICK_INTERVAL);
    }

    /** Test seam: overrides the teleport used by {@link #enter}. */
    public void setTeleporter(BiFunction<Player, Location, CompletableFuture<Boolean>> teleporter) {
        this.teleporter = teleporter;
    }

    // ---- loading --------------------------------------------------------------------------------

    public void load() {
        config = YamlConfiguration.loadConfiguration(file);
        List<Dungeon> loaded = new ArrayList<>();
        ConfigurationSection zones = config.getConfigurationSection("zones");
        if (zones != null) {
            for (String key : zones.getKeys(false)) {
                ConfigurationSection section = zones.getConfigurationSection(key);
                if (section == null) continue;
                try {
                    loaded.add(parse(key.toLowerCase(Locale.ROOT), section));
                } catch (RuntimeException e) {
                    plugin.getLogger().warning("dungeons.yml: zone '" + key + "' could not be loaded: " + e.getMessage());
                }
            }
        }
        loaded.sort(Comparator.comparingInt(Dungeon::order).thenComparing(Dungeon::id));
        Map<String, Dungeon> map = new LinkedHashMap<>();
        for (Dungeon dungeon : loaded) map.put(dungeon.id(), dungeon);
        this.dungeons = map;

        // Keep active sessions alive across a reload by pointing them at the fresh zone objects.
        for (DungeonSession session : new ArrayList<>(sessions.values())) {
            Dungeon replacement = map.get(session.dungeon().id());
            if (replacement == null || !replacement.isReady()) {
                leave(session.player(), DungeonLeaveEvent.Reason.RELOAD, true);
                plugin.messages().send(session.player(), "dungeon.closed");
            } else {
                session.setDungeon(replacement);
            }
        }
    }

    private Dungeon parse(String id, ConfigurationSection section) {
        List<MobType> mobs = new ArrayList<>();
        ConfigurationSection mobSection = section.getConfigurationSection("mobs");
        if (mobSection != null) {
            for (String mobId : mobSection.getKeys(false)) {
                ConfigurationSection mob = mobSection.getConfigurationSection(mobId);
                if (mob == null) continue;
                try {
                    mobs.add(MobType.load(mobId, mob, false));
                } catch (IllegalArgumentException e) {
                    plugin.getLogger().warning("dungeons.yml: mob '" + mobId + "' in zone '" + id + "' skipped: " + e.getMessage());
                }
            }
        }
        MobType boss = null;
        ConfigurationSection bossSection = section.getConfigurationSection("boss");
        if (bossSection != null && bossSection.getBoolean("enabled", true)) {
            try {
                boss = MobType.load("boss", bossSection, true);
            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("dungeons.yml: boss of zone '" + id + "' skipped: " + e.getMessage());
            }
        }
        List<LocationRef> mobSpawns = new ArrayList<>();
        for (String raw : section.getStringList("mob-spawns")) {
            LocationRef ref = LocationRef.parse(raw);
            if (ref != null) mobSpawns.add(ref);
        }
        Material icon = Material.matchMaterial(section.getString("icon", "STONE"));
        if (icon == null || !icon.isItem()) icon = Material.STONE;
        return new Dungeon(id, section.getString("display-name", id), icon, section.getInt("order", 0),
                section.getInt("required-level", 1), section.getInt("required-rebirths", 0),
                section.getString("unlock-cost.currency", "money").toLowerCase(Locale.ROOT),
                Math.max(0, Cfg.num(section, "unlock-cost.amount", 0)), Math.max(0, section.getDouble("radius", 0)),
                Math.max(0, section.getInt("max-mobs", 0)), LocationRef.parse(section.getString("spawn")), mobSpawns, mobs, boss);
    }

    public Dungeon get(String id) {
        return id == null ? null : dungeons.get(id.toLowerCase(Locale.ROOT));
    }

    /** Zones sorted by their "order". */
    public Collection<Dungeon> all() {
        return dungeons.values();
    }

    public DungeonSession session(Player player) {
        return sessions.get(player.getUniqueId());
    }

    public int sessionCount() {
        return sessions.size();
    }

    public boolean isUnlocked(PlayerData data, Dungeon dungeon) {
        return data.unlockedZones().contains(dungeon.id());
    }

    public boolean meetsRequirements(PlayerData data, Dungeon dungeon) {
        return data.level() >= dungeon.requiredLevel() && data.rebirths() >= dungeon.requiredRebirths();
    }

    // ---- entering / leaving ---------------------------------------------------------------------

    /**
     * Checks requirements, charges the unlock cost the first time, and teleports the player in.
     *
     * @return true if the player is entering (the teleport itself completes asynchronously)
     */
    public boolean enter(Player player, Dungeon dungeon) {
        PlayerData data = plugin.data().get(player);
        if (data == null || entering.contains(player.getUniqueId())) return false;
        Location spawn = dungeon.spawnLocation();
        if (spawn == null || dungeon.mobs().isEmpty()) {
            plugin.messages().send(player, "dungeon.not-ready", "zone", dungeon.displayName());
            return false;
        }
        boolean unlocked = isUnlocked(data, dungeon);
        boolean bypass = player.hasPermission("dungeons.bypass.requirements");
        boolean charge = false;
        if (!unlocked && !bypass) {
            if (!meetsRequirements(data, dungeon)) {
                plugin.messages().send(player, "dungeon.locked", "zone", dungeon.displayName(),
                        "level", String.valueOf(dungeon.requiredLevel()), "rebirths", String.valueOf(dungeon.requiredRebirths()));
                Text.sound(player, plugin.getConfig().getString("sounds.error"));
                return false;
            }
            if (dungeon.costAmount() > 0 && data.balance(dungeon.costCurrency()) < dungeon.costAmount()) {
                plugin.messages().send(player, "dungeon.cannot-afford", "zone", dungeon.displayName(),
                        "cost", plugin.currencies().display(dungeon.costCurrency(), dungeon.costAmount()));
                Text.sound(player, plugin.getConfig().getString("sounds.error"));
                return false;
            }
            charge = dungeon.costAmount() > 0;
        }
        DungeonEnterEvent event = new DungeonEnterEvent(player, dungeon);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) return false;

        if (!unlocked) {
            if (charge && !data.take(dungeon.costCurrency(), dungeon.costAmount())) return false;
            data.unlockZone(dungeon.id());
            if (charge) {
                plugin.messages().send(player, "dungeon.unlocked", "zone", dungeon.displayName(),
                        "cost", plugin.currencies().display(dungeon.costCurrency(), dungeon.costAmount()));
            }
        }

        leave(player, DungeonLeaveEvent.Reason.SWITCH, false);
        entering.add(player.getUniqueId());
        String zoneId = dungeon.id();
        teleporter.apply(player, spawn).whenComplete((success, error) -> {
            entering.remove(player.getUniqueId());
            if (error != null || !Boolean.TRUE.equals(success) || !player.isOnline()) {
                if (player.isOnline()) plugin.messages().send(player, "dungeon.teleport-failed");
                return;
            }
            // The zone may have been reloaded while the chunk was loading: resolve it again by id.
            Dungeon current = get(zoneId);
            PlayerData live = plugin.data().get(player);
            if (current == null || live == null || sessions.containsKey(player.getUniqueId())) return;
            start(player, live, current);
        });
        return true;
    }

    private void start(Player player, PlayerData data, Dungeon dungeon) {
        DungeonSession session = new DungeonSession(player, dungeon);
        sessions.put(player.getUniqueId(), session);
        data.setLastZone(dungeon.id());
        plugin.swords().ensure(player);
        // Stagger the first wave a little so the mobs pop in one after another.
        int cap = mobCap(dungeon);
        for (int i = 0; i < cap; i++) session.respawns().add(tick + (long) i * 4);
        plugin.messages().send(player, "dungeon.entered", "zone", dungeon.displayName());
        Text.sound(player, plugin.getConfig().getString("sounds.enter"));
    }

    /** Ends the player's session (if any) and removes all of their mobs. */
    public void leave(Player player, DungeonLeaveEvent.Reason reason, boolean toLobby) {
        DungeonSession session = sessions.remove(player.getUniqueId());
        if (session == null) return;
        for (ActiveMob mob : session.mobs()) plugin.mobs().remove(mob, false);
        session.mobs().clear();
        session.respawns().clear();
        if (session.boss() != null) plugin.mobs().remove(session.boss(), false);
        clearBoss(session);
        Bukkit.getPluginManager().callEvent(new DungeonLeaveEvent(player, session.dungeon(), reason));
        if (toLobby && player.isOnline()) {
            LocationRef lobby = LocationRef.parse(plugin.getConfig().getString("lobby"));
            Location location = lobby == null ? null : lobby.toLocation();
            if (location != null) player.teleportAsync(location);
        }
    }

    public void shutdown() {
        for (DungeonSession session : new ArrayList<>(sessions.values())) {
            leave(session.player(), DungeonLeaveEvent.Reason.PLUGIN, false);
        }
    }

    // ---- mobs -----------------------------------------------------------------------------------

    private int mobCap(Dungeon dungeon) {
        return dungeon.maxMobs() > 0 ? dungeon.maxMobs() : Math.max(1, plugin.getConfig().getInt("mobs.max-per-player", 8));
    }

    private long respawnDelay() {
        return Math.max(1, plugin.getConfig().getLong("mobs.respawn-delay-ticks", 30));
    }

    /** Removes a mob from its session; regular mobs get a respawn queued. */
    public void removeMob(DungeonSession session, ActiveMob mob, boolean animate) {
        plugin.mobs().remove(mob, animate);
        if (session.boss() == mob) {
            clearBoss(session);
        } else if (session.mobs().remove(mob)) {
            session.respawns().add(tick + respawnDelay());
        }
    }

    private void clearBoss(DungeonSession session) {
        session.setBoss(null);
        if (session.bossBar() != null) {
            session.player().hideBossBar(session.bossBar());
            session.setBossBar(null);
        }
    }

    /** A random point to spawn a mob at, or null if no loaded location is available right now. */
    private Location pickSpawn(Dungeon dungeon) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        Location location;
        if (dungeon.mobSpawns().isEmpty()) {
            // Zone without mob spawns yet: use a ring around the zone spawn so it is playable out of the box.
            location = dungeon.spawnLocation();
            if (location == null) return null;
            double angle = random.nextDouble(Math.PI * 2);
            double distance = 3 + random.nextDouble(4);
            location.add(Math.cos(angle) * distance, 0, Math.sin(angle) * distance);
        } else {
            location = dungeon.mobSpawns().get(random.nextInt(dungeon.mobSpawns().size())).toLocation();
            if (location == null) return null;
            double spread = plugin.getConfig().getDouble("mobs.spawn-spread", 1.5);
            if (spread > 0) location.add(random.nextDouble(-spread, spread), 0, random.nextDouble(-spread, spread));
        }
        if (!location.getWorld().isChunkLoaded(location.getBlockX() >> 4, location.getBlockZ() >> 4)) return null;
        location.setYaw(random.nextFloat() * 360f - 180f);
        location.setPitch(0);
        return location;
    }

    private boolean spawnMob(DungeonSession session) {
        MobType type = session.dungeon().randomMob();
        Location location = pickSpawn(session.dungeon());
        if (type == null || location == null) return false;
        ActiveMob mob = plugin.mobs().spawn(session.player(), type, location);
        if (mob == null) return false;
        session.mobs().add(mob);
        return true;
    }

    /** Called for every regular kill: advances the boss counter and spawns the boss when it is due. */
    public void countKill(DungeonSession session, PlayerData data) {
        Dungeon dungeon = session.dungeon();
        MobType boss = dungeon.boss();
        if (boss == null || session.boss() != null) return;
        int progress = data.bossProgress(dungeon.id()) + 1;
        data.setBossProgress(dungeon.id(), progress);
        if (progress < boss.everyKills()) return;

        DungeonBossSpawnEvent event = new DungeonBossSpawnEvent(session.player(), dungeon, boss);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) return;
        Location location = boss.spawn() != null ? boss.spawn().toLocation() : null;
        if (location == null || !location.getWorld().isChunkLoaded(location.getBlockX() >> 4, location.getBlockZ() >> 4)) {
            location = pickSpawn(dungeon);
        }
        if (location == null) return; // retried on the next kill, the counter stays full
        ActiveMob mob = plugin.mobs().spawn(session.player(), boss, location);
        if (mob == null) return;
        data.setBossProgress(dungeon.id(), 0);
        session.setBoss(mob);
        BossBar bar = BossBar.bossBar(Text.mm(boss.name()), 1f, BossBar.Color.RED, BossBar.Overlay.PROGRESS);
        session.setBossBar(bar);
        session.player().showBossBar(bar);
        updateBossBar(session);
        plugin.messages().send(session.player(), "boss.spawned", "boss", boss.name(), "zone", dungeon.displayName(),
                "time", Text.duration(boss.timeLimit() * 1000L));
        Text.sound(session.player(), plugin.getConfig().getString("sounds.boss-spawn"));
    }

    public void updateBossBar(DungeonSession session) {
        ActiveMob boss = session.boss();
        BossBar bar = session.bossBar();
        if (boss == null || bar == null) return;
        bar.progress((float) Math.max(0, Math.min(1, boss.health() / boss.maxHealth())));
        bar.name(plugin.messages().get("boss.bar", "boss", boss.type().name(),
                "health", NumberFormatter.format(Math.ceil(boss.health())), "max", NumberFormatter.format(boss.maxHealth()),
                "time", boss.expiresAt() > 0 ? Text.duration(boss.expiresAt() - System.currentTimeMillis()) : "∞"));
    }

    // ---- tick -----------------------------------------------------------------------------------

    private void tick() {
        tick += TICK_INTERVAL;
        if (sessions.isEmpty()) return;
        double attackRange = plugin.getConfig().getDouble("mobs.attack-range", 3.0);
        double attackRangeSquared = attackRange * attackRange;
        long attackInterval = Math.max(1, plugin.getConfig().getLong("mobs.attack-interval-ticks", 20));
        boolean lookAtPlayer = plugin.getConfig().getBoolean("mobs.look-at-player", true);

        for (DungeonSession session : new ArrayList<>(sessions.values())) {
            try {
                tickSession(session, attackRangeSquared, attackInterval, lookAtPlayer);
            } catch (RuntimeException e) {
                plugin.getLogger().log(Level.WARNING, "Error ticking the dungeon session of " + session.player().getName(), e);
            }
        }
    }

    private void tickSession(DungeonSession session, double attackRangeSquared, long attackInterval, boolean lookAtPlayer) {
        Player player = session.player();
        Dungeon dungeon = session.dungeon();
        if (!player.isOnline()) {
            leave(player, DungeonLeaveEvent.Reason.QUIT, false);
            return;
        }
        LocationRef spawn = dungeon.spawn();
        Location at = player.getLocation();
        if (spawn == null || !at.getWorld().getName().equals(spawn.world())
                || (dungeon.radius() > 0 && spawn.distanceSquared(at) > dungeon.radius() * dungeon.radius())) {
            leave(player, DungeonLeaveEvent.Reason.LEFT_AREA, false);
            plugin.messages().send(player, "dungeon.left-area", "zone", dungeon.displayName());
            return;
        }
        if (player.isDead()) return;
        PlayerData data = plugin.data().get(player);
        if (data == null) return;

        // 1. Drop mobs whose entity vanished (chunk unload, /kill, another plugin) and requeue them.
        for (Iterator<ActiveMob> iterator = session.mobs().iterator(); iterator.hasNext(); ) {
            ActiveMob mob = iterator.next();
            if (!mob.entity().isValid()) {
                iterator.remove();
                plugin.mobs().forget(mob);
                session.respawns().add(tick + respawnDelay());
            }
        }

        // 2. Boss: vanished, timed out, or refresh its timer.
        ActiveMob boss = session.boss();
        if (boss != null) {
            if (!boss.entity().isValid()) {
                plugin.mobs().forget(boss);
                clearBoss(session);
            } else if (boss.expiresAt() > 0 && System.currentTimeMillis() >= boss.expiresAt()) {
                removeMob(session, boss, false);
                plugin.messages().send(player, "boss.escaped", "boss", boss.type().name());
                Text.sound(player, plugin.getConfig().getString("sounds.error"));
            } else {
                plugin.mobs().updateName(boss);
                updateBossBar(session);
            }
        }

        // 3. Respawns that are due, up to the per-player cap.
        int cap = mobCap(dungeon);
        while (!session.respawns().isEmpty() && session.respawns().peek() <= tick) {
            session.respawns().poll();
            if (session.mobs().size() >= cap) continue; // cap was lowered: discard the surplus
            if (!spawnMob(session)) {
                // Spawn point not loaded or spawn denied: retry in a second instead of spinning.
                session.respawns().addFirst(tick + 20);
                break;
            }
        }

        // 4. Mob behaviour. There is no vanilla AI, so facing and attacking are done here.
        // Attacks are budgeted per player (not per mob): at most "max-attackers" mobs in range hit
        // once per attack interval, so standing in a crowd of 8 is dangerous but not instant death.
        boolean mayAttack = tick >= session.nextAttackTick();
        int attackers = Math.max(0, plugin.getConfig().getInt("mobs.max-attackers", 1));
        int attacks = 0;
        for (ActiveMob mob : session.targets()) {
            if (mob.isDead()) continue;
            Location mobLocation = mob.entity().getLocation();
            double distanceSquared = mobLocation.distanceSquared(at);
            if (lookAtPlayer && distanceSquared < 256 && distanceSquared > 0.01) {
                mobLocation.setDirection(at.toVector().subtract(mobLocation.toVector()));
                mob.entity().setRotation(mobLocation.getYaw(), mobLocation.getPitch());
            }
            if (mayAttack && attacks < attackers && mob.type().damage() > 0 && distanceSquared <= attackRangeSquared) {
                attacks++;
                mob.entity().swingMainHand();
                player.damage(mob.type().damage());
                if (player.isDead()) break;
            }
        }
        if (attacks > 0) session.setNextAttackTick(tick + attackInterval);

        // 5. Passive enchants (Speed...).
        plugin.enchants().tick(player, data);
    }

    // ---- in-game editing (saved to dungeons.yml) ------------------------------------------------

    private boolean saveAndReload() {
        try {
            config.save(file);
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not save dungeons.yml", e);
            return false;
        }
        load();
        return true;
    }

    /** Creates a zone with one placeholder mob and a boss, using the location as its spawn. */
    public boolean create(String id, Location spawn) {
        if (get(id) != null || !id.matches("[a-z0-9_]{1,32}")) return false;
        int order = dungeons.values().stream().mapToInt(Dungeon::order).max().orElse(0) + 1;
        ConfigurationSection zone = config.createSection("zones." + id);
        zone.set("display-name", "<white>" + Character.toUpperCase(id.charAt(0)) + id.substring(1).replace('_', ' '));
        zone.set("icon", "STONE");
        zone.set("order", order);
        zone.set("required-level", 1);
        zone.set("required-rebirths", 0);
        zone.set("unlock-cost.currency", "money");
        zone.set("unlock-cost.amount", 0);
        zone.set("radius", 0);
        zone.set("spawn", LocationRef.of(spawn).serialize());
        zone.set("mob-spawns", new ArrayList<String>());
        zone.set("mobs.zombie.type", "ZOMBIE");
        zone.set("mobs.zombie.name", "<green>Zombie");
        zone.set("mobs.zombie.health", 20);
        zone.set("mobs.zombie.damage", 1);
        zone.set("mobs.zombie.weight", 1);
        zone.set("mobs.zombie.xp", 5);
        zone.set("mobs.zombie.rewards.money", 5);
        zone.set("boss.type", "ZOMBIE");
        zone.set("boss.name", "<dark_red><bold>Zone Boss");
        zone.set("boss.health", 2000);
        zone.set("boss.damage", 3);
        zone.set("boss.every-kills", 100);
        zone.set("boss.time-limit", 60);
        zone.set("boss.scale", 1.8);
        zone.set("boss.xp", 250);
        zone.set("boss.rewards.money", 500);
        return saveAndReload();
    }

    public boolean setSpawn(String id, Location location) {
        if (!config.isConfigurationSection("zones." + id)) return false;
        config.set("zones." + id + ".spawn", LocationRef.of(location).serialize());
        return saveAndReload();
    }

    /** @return the new number of mob spawns, or -1 on failure */
    public int addMobSpawn(String id, Location location) {
        if (!config.isConfigurationSection("zones." + id)) return -1;
        List<String> spawns = new ArrayList<>(config.getStringList("zones." + id + ".mob-spawns"));
        spawns.add(LocationRef.of(location).serialize());
        config.set("zones." + id + ".mob-spawns", spawns);
        return saveAndReload() ? spawns.size() : -1;
    }

    /** Removes the mob spawn closest to the location (within 5 blocks). */
    public boolean removeMobSpawn(String id, Location location) {
        if (!config.isConfigurationSection("zones." + id)) return false;
        List<String> spawns = new ArrayList<>(config.getStringList("zones." + id + ".mob-spawns"));
        int best = -1;
        double bestDistance = 25.0;
        for (int i = 0; i < spawns.size(); i++) {
            LocationRef ref = LocationRef.parse(spawns.get(i));
            if (ref == null || !ref.world().equals(location.getWorld().getName())) continue;
            double distance = ref.distanceSquared(location);
            if (distance <= bestDistance) {
                bestDistance = distance;
                best = i;
            }
        }
        if (best == -1) return false;
        spawns.remove(best);
        config.set("zones." + id + ".mob-spawns", spawns);
        return saveAndReload();
    }

    /** Sets the boss spawn point and optionally its entity type. */
    public boolean setBoss(String id, Location location, EntityType type) {
        if (!config.isConfigurationSection("zones." + id)) return false;
        String path = "zones." + id + ".boss.";
        config.set(path + "spawn", LocationRef.of(location).serialize());
        if (type != null) config.set(path + "type", type.name());
        if (!config.isSet(path + "type")) config.set(path + "type", "ZOMBIE");
        if (!config.isSet(path + "name")) config.set(path + "name", "<dark_red><bold>Zone Boss");
        if (!config.isSet(path + "health")) config.set(path + "health", 2000);
        if (!config.isSet(path + "every-kills")) config.set(path + "every-kills", 100);
        if (!config.isSet(path + "time-limit")) config.set(path + "time-limit", 60);
        return saveAndReload();
    }
}
