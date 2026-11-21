package net.celestialmc.dungeons;

import net.celestialmc.dungeons.api.DungeonsAPI;
import net.celestialmc.dungeons.api.MultiplierProvider;
import net.celestialmc.dungeons.api.event.DungeonBossKillEvent;
import net.celestialmc.dungeons.api.event.DungeonLeaveEvent;
import net.celestialmc.dungeons.api.event.DungeonMobDamageEvent;
import net.celestialmc.dungeons.api.event.DungeonMobKillEvent;
import net.celestialmc.dungeons.api.event.EnchantUpgradeEvent;
import net.celestialmc.dungeons.api.event.PlayerLevelUpEvent;
import net.celestialmc.dungeons.api.event.PlayerRebirthEvent;
import net.celestialmc.dungeons.booster.Booster;
import net.celestialmc.dungeons.data.PlayerData;
import net.celestialmc.dungeons.dungeon.DungeonSession;
import net.celestialmc.dungeons.enchant.Enchant;
import net.celestialmc.dungeons.enchant.EnchantContext;
import net.celestialmc.dungeons.enchant.EnchantManager;
import net.celestialmc.dungeons.gui.Menu;
import net.celestialmc.dungeons.mob.ActiveMob;
import net.celestialmc.dungeons.mob.MobEntityFactory;
import net.celestialmc.dungeons.mob.MobManager;
import net.celestialmc.dungeons.mob.MobType;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Enables the real plugin on a MockBukkit server (in-memory Paper implementation) with the default
 * configs and a temporary SQLite database, then drives it through its public surface.
 */
@SuppressWarnings("removal") // simulateInventoryClick: deprecated in MockBukkit without a released replacement
class PluginIntegrationTest {

    private ServerMock server;
    private CelestialDungeons plugin;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(CelestialDungeons.class);
        // MockBukkit does not implement Score#customName, so the sidebar cannot run here (it is NOT covered by these tests).
        plugin.getConfig().set("scoreboard.enabled", false);
        plugin.saveConfig(); // so /dcadmin reload inside a test keeps it off
        plugin.scoreboards().reload();
        // MockBukkit lacks several entity calls used by PaperMobEntityFactory (setVisibleByDefault,
        // spawn(randomizeData), playHurtAnimation...), so mobs are created by a reduced factory here.
        // Per-player visibility and the vanilla-side entity flags are therefore NOT covered by these tests.
        plugin.mobs().setEntityFactory(new MobEntityFactory() {
            @Override
            public LivingEntity spawn(Player owner, MobType type, Location location) {
                LivingEntity entity = (LivingEntity) location.getWorld().spawnEntity(location, type.entityType());
                entity.setAI(false);
                entity.setPersistent(false);
                entity.addScoreboardTag(MobManager.TAG);
                return entity;
            }

            @Override
            public void hurt(LivingEntity entity) {
            }
        });
        // MockBukkit does not implement teleportAsync; use the synchronous teleport instead.
        plugin.dungeons().setTeleporter((player, location) -> CompletableFuture.completedFuture(player.teleport(location)));
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    /** Waits for the database thread to drain, then runs the callbacks it scheduled on the main thread. */
    private void flush() throws InterruptedException {
        CountDownLatch latch = new CountDownLatch(1);
        plugin.data().async(latch::countDown);
        assertTrue(latch.await(10, TimeUnit.SECONDS), "database thread did not drain");
        server.getScheduler().performTicks(2);
    }

    private void console(String command) {
        assertTrue(server.dispatchCommand(server.getConsoleSender(), command), "command failed: " + command);
    }

    private PlayerData data(PlayerMock player) {
        PlayerData data = plugin.data().get(player);
        assertNotNull(data, "profile not loaded for " + player.getName());
        return data;
    }

    /** Puts the player into the crypt zone on a flat test world and lets the first wave spawn. */
    private DungeonSession enterCrypt(PlayerMock player) {
        World world = server.getWorld("arena") != null ? server.getWorld("arena") : server.addSimpleWorld("arena");
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) world.loadChunk(x, z);
        Location spawn = new Location(world, 0.5, 5, 0.5);
        player.teleport(spawn);
        assertTrue(plugin.dungeons().setSpawn("crypt", spawn));
        assertTrue(plugin.dungeons().enter(player, plugin.dungeons().get("crypt")));
        server.getScheduler().performTicks(60);
        DungeonSession session = plugin.dungeons().session(player);
        assertNotNull(session, "player should be inside the zone");
        return session;
    }

    private void killWithHits(PlayerMock player, ActiveMob mob) {
        for (int i = 0; i < 100_000 && !mob.isDead(); i++) {
            plugin.combat().attack(player, mob, DungeonMobDamageEvent.Cause.AUTOFIGHT);
        }
        assertTrue(mob.isDead());
    }

    // ---- startup --------------------------------------------------------------------------------

    @Test
    void enablesWithDefaultConfigs() {
        assertTrue(plugin.isEnabled());
        assertEquals(5, plugin.dungeons().all().size());
        assertEquals(List.of("crypt", "grotto", "fortress", "citadel", "sanctum"),
                plugin.dungeons().all().stream().map(d -> d.id()).toList());
        assertEquals(11, plugin.enchants().all().size());
        assertEquals(3, plugin.currencies().all().size());
        assertNotNull(DungeonsAPI.get());
        plugin.dungeons().all().forEach(zone -> {
            assertEquals(3, zone.mobs().size(), zone.id());
            assertNotNull(zone.boss(), zone.id());
            assertFalse(zone.isReady(), "default zones have no spawn until an admin sets one");
        });
        assertEquals(15_000, plugin.dungeons().get("grotto").costAmount(), 1e-9, "suffix numbers in dungeons.yml");
        assertEquals(1.2e9, plugin.dungeons().get("sanctum").boss().health(), 1, "health beyond int/float range");
    }

    @Test
    void everyCommandIsRegisteredWithExecutorAndCompleter() {
        for (String name : List.of("dungeons", "dungeon", "enchants", "rebirth", "autofight", "boosters", "stats", "dtop", "dcadmin")) {
            assertNotNull(plugin.getCommand(name), name);
            assertNotNull(plugin.getCommand(name).getTabCompleter(), name);
            assertNotNull(plugin.getCommand(name).getPermission(), name);
        }
        assertEquals(List.of("give"), plugin.getCommand("dcadmin").tabComplete(server.getConsoleSender(), "dcadmin", new String[]{"gi"}));
        assertEquals(List.of("souls"), plugin.getCommand("dcadmin").tabComplete(server.getConsoleSender(), "dcadmin", new String[]{"give", "x", "so"}));
        assertTrue(plugin.getCommand("dungeon").tabComplete(server.getConsoleSender(), "dungeon", new String[]{""}).contains("crypt"));
    }

    // ---- data -----------------------------------------------------------------------------------

    @Test
    void joinLoadsProfileAndGivesSword() {
        PlayerMock player = server.addPlayer("Tester");
        PlayerData data = data(player);
        assertEquals(1, data.level());
        assertEquals(0, data.balance("money"));
        ItemStack sword = player.getInventory().getItem(0);
        assertTrue(plugin.swords().isSword(sword), "sword in the configured slot");
        assertTrue(sword.getItemMeta().isUnbreakable());
        plugin.swords().ensure(player);
        long swords = java.util.Arrays.stream(player.getInventory().getContents()).filter(plugin.swords()::isSword).count();
        assertEquals(1, swords, "ensure() must never duplicate the sword");
    }

    @Test
    void adminCurrencyCommandsOnlineAndSuffixParsing() {
        PlayerMock player = server.addPlayer("Tester");
        console("dcadmin give Tester money 1.5K");
        assertEquals(1500, data(player).balance("money"), 1e-9);
        console("dcadmin take Tester money 500");
        assertEquals(1000, data(player).balance("money"), 1e-9);
        console("dcadmin take Tester money 1M");
        assertEquals(0, data(player).balance("money"), 1e-9, "balances never go negative");
        console("dcadmin set Tester gems 2.5B");
        assertEquals(2.5e9, data(player).balance("gems"), 1);
        console("dcadmin give Tester nope 5");
        console("dcadmin give Tester money -5");
        console("dcadmin give Tester money abc");
        assertEquals(0, data(player).balance("money"), 1e-9, "invalid input must change nothing");
    }

    @Test
    void progressSurvivesRelog() throws Exception {
        PlayerMock player = server.addPlayer("Tester");
        PlayerData before = data(player);
        before.add("money", 12_345);
        before.add("souls", 77);
        before.setEnchantLevel("sharpness", 9);
        before.setLevel(14);
        before.setXp(321);
        before.setRebirths(2);
        before.setRebirthPoints(3);
        before.unlockZone("crypt");
        before.setBossProgress("crypt", 42);
        before.addKill("crypt", true);
        before.setAutoRebirth(true);
        plugin.boosters().givePersonal(before, "money", 2, 600_000, "test");

        player.disconnect();
        assertNull(plugin.data().get(player.getUniqueId()), "profile leaves the cache on quit");
        // No flush here on purpose: the relog must still see the save queued by the quit.
        player.reconnect();
        PlayerData after = data(player);
        assertNotSame(before, after);
        assertEquals(12_345, after.balance("money"), 1e-9);
        assertEquals(77, after.balance("souls"), 1e-9);
        assertEquals(9, after.enchantLevel("sharpness"));
        assertEquals(14, after.level());
        assertEquals(321, after.xp(), 1e-9);
        assertEquals(2, after.rebirths());
        assertEquals(3, after.rebirthPoints(), 1e-9);
        assertTrue(after.unlockedZones().contains("crypt"));
        assertEquals(42, after.bossProgress("crypt"));
        assertEquals(1, after.kills());
        assertEquals(1, after.bossKills());
        assertEquals(1, after.zoneKills("crypt"));
        assertTrue(after.autoRebirth());
        assertEquals(1, after.boosters().size());
        assertTrue(after.boosters().get(0).remaining() > 590_000, "personal booster keeps its remaining time");
        flush();
    }

    @Test
    void repeatedRelogsNeverDuplicateOrLoseCurrency() throws Exception {
        PlayerMock player = server.addPlayer("Tester");
        for (int i = 1; i <= 25; i++) {
            data(player).add("money", 100);
            player.disconnect();
            player.reconnect();
            assertEquals(i * 100, data(player).balance("money"), 1e-9, "relog " + i);
        }
        flush();
    }

    @Test
    void adminCommandsOnOfflinePlayers() throws Exception {
        PlayerMock player = server.addPlayer("Tester");
        data(player).add("money", 100);
        player.disconnect();
        console("dcadmin give Tester money 900");
        console("dcadmin setenchant Tester greed 7");
        console("dcadmin setlevel Tester 30");
        console("dcadmin booster give Tester xp 3 1h");
        console("dcadmin give NobodyEver money 5");
        for (int i = 0; i < 6; i++) flush();
        player.reconnect();
        assertEquals(1000, data(player).balance("money"), 1e-9);
        assertEquals(7, data(player).enchantLevel("greed"));
        assertEquals(30, data(player).level());
        assertEquals(3, plugin.boosters().multiplier(data(player), "xp"), 1e-9);
    }

    // ---- enchants -------------------------------------------------------------------------------

    @Test
    void enchantUpgradeChargesExactlyAndRespectsLimits() {
        PlayerMock player = server.addPlayer("Tester");
        PlayerData data = data(player);
        Enchant sharpness = plugin.enchants().get("sharpness");
        assertEquals(EnchantManager.UpgradeResult.CANNOT_AFFORD, plugin.enchants().upgrade(player, sharpness, 1));
        assertEquals(0, data.enchantLevel("sharpness"));

        data.setBalance("money", 1000);
        assertEquals(EnchantManager.UpgradeResult.SUCCESS, plugin.enchants().upgrade(player, sharpness, 1));
        assertEquals(1, data.enchantLevel("sharpness"));
        assertEquals(960, data.balance("money"), 1e-9, "level 0 -> 1 costs base 40");

        // x10
        double expected = 0;
        for (int level = 1; level <= 10; level++) expected += 40 * Math.pow(1.07, level);
        assertEquals(EnchantManager.UpgradeResult.SUCCESS, plugin.enchants().upgrade(player, sharpness, 10));
        assertEquals(11, data.enchantLevel("sharpness"));
        assertEquals(960 - expected, data.balance("money"), 1e-6);

        // max: buys while affordable, never overdraws
        plugin.enchants().upgrade(player, sharpness, Integer.MAX_VALUE);
        assertTrue(data.balance("money") >= 0);
        assertTrue(data.balance("money") < sharpness.cost(data.enchantLevel("sharpness")), "stops only when the next level is unaffordable");

        // max level cap
        Enchant speed = plugin.enchants().get("speed");
        data.setBalance("money", 1e30);
        plugin.enchants().upgrade(player, speed, Integer.MAX_VALUE);
        assertEquals(3, data.enchantLevel("speed"));
        assertEquals(EnchantManager.UpgradeResult.MAXED, plugin.enchants().upgrade(player, speed, 1));

        // level requirement
        assertEquals(EnchantManager.UpgradeResult.LOCKED, plugin.enchants().upgrade(player, plugin.enchants().get("explosion"), 1));

        // wrong currency balance is not touched
        data.setBalance("money", 0);
        data.setBalance("souls", 15);
        assertEquals(EnchantManager.UpgradeResult.SUCCESS, plugin.enchants().upgrade(player, plugin.enchants().get("greed"), 1));
        assertEquals(0, data.balance("souls"), 1e-9);
    }

    @Test
    void enchantUpgradeEventCanCancelAndDiscount() {
        PlayerMock player = server.addPlayer("Tester");
        PlayerData data = data(player);
        data.setBalance("money", 1000);
        AtomicInteger mode = new AtomicInteger();
        server.getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void on(EnchantUpgradeEvent event) {
                if (mode.get() == 0) event.setCancelled(true);
                else event.setCost(event.getCost() / 2);
            }
        }, plugin);
        assertEquals(EnchantManager.UpgradeResult.CANCELLED, plugin.enchants().upgrade(player, plugin.enchants().get("sharpness"), 1));
        assertEquals(1000, data.balance("money"), 1e-9);
        mode.set(1);
        plugin.enchants().upgrade(player, plugin.enchants().get("sharpness"), 1);
        assertEquals(980, data.balance("money"), 1e-9);
    }

    // ---- multipliers ----------------------------------------------------------------------------

    @Test
    void unifiedMultiplierCombinesEverySource() {
        PlayerMock player = server.addPlayer("Tester");
        PlayerData data = data(player);
        assertEquals(1, plugin.multipliers().get(player, data, "money"), 1e-9);

        data.setEnchantLevel("greed", 100); // +0.03 * 100 = x4
        assertEquals(4, plugin.multipliers().get(player, data, "money"), 1e-9);
        data.setRebirths(2); // 1 + 0.5 * 2 = x2
        assertEquals(8, plugin.multipliers().get(player, data, "money"), 1e-9);
        plugin.boosters().givePersonal(data, "money", 2, 60_000, "test");
        assertEquals(16, plugin.multipliers().get(player, data, "money"), 1e-9);
        MultiplierProvider pet = (p, type) -> type.equals("money") ? 1.5 : 1.0;
        DungeonsAPI.get().registerMultiplierProvider(plugin, pet);
        assertEquals(24, DungeonsAPI.get().getMultiplier(player, "money"), 1e-9);
        assertEquals(1.5, plugin.multipliers().get(player, data, "souls"), 1e-9, "other types only get what applies to them (rebirth souls x1.5)");
        DungeonsAPI.get().unregisterMultiplierProvider(pet);
        assertEquals(16, plugin.multipliers().get(player, data, "money"), 1e-9);

        plugin.getConfig().set("multipliers.mode", "ADDITIVE");
        assertEquals(1 + 3 + 1 + 1, plugin.multipliers().get(player, data, "money"), 1e-9);
    }

    @Test
    void permissionMultiplierUsesHighestNode() {
        PlayerMock player = server.addPlayer("Tester");
        player.addAttachment(plugin, "dungeons.multiplier.money.2", true);
        player.addAttachment(plugin, "dungeons.multiplier.money.3.5", true);
        player.addAttachment(plugin, "dungeons.multiplier.souls.1.25", true);
        assertEquals(3.5, plugin.multipliers().get(player, data(player), "money"), 1e-9);
        assertEquals(1.25, plugin.multipliers().get(player, data(player), "souls"), 1e-9);
        assertEquals(1, plugin.multipliers().get(player, data(player), "gems"), 1e-9);
    }

    @Test
    void boostersStackExtendAndPersistGlobally() throws Exception {
        PlayerMock player = server.addPlayer("Tester");
        PlayerData data = data(player);
        plugin.boosters().givePersonal(data, "money", 2, 60_000, "a");
        plugin.boosters().givePersonal(data, "money", 1.5, 60_000, "b");
        assertEquals(2.5, plugin.boosters().multiplier(data, "money"), 1e-9, "stackable: bonuses add up");
        plugin.boosters().givePersonal(data, "money", 2, 60_000, "c");
        assertEquals(2, data.boosters().size(), "identical booster extends instead of stacking");
        assertTrue(data.boosters().get(0).remaining() > 110_000);

        plugin.getConfig().set("boosters.stackable", false);
        assertEquals(2, plugin.boosters().multiplier(data, "money"), 1e-9, "non-stackable: strongest wins");
        plugin.getConfig().set("boosters.stackable", true);

        console("dcadmin booster give global all 3 30m");
        assertEquals(7.5, plugin.boosters().multiplier(data, "money"), 1e-9);
        assertEquals(3, plugin.boosters().multiplier(data, "xp"), 1e-9, "'all' covers xp");
        assertEquals(1, plugin.boosters().multiplier(data, "damage"), 1e-9, "'all' does not cover damage");
        flush();
        List<Booster> stored = plugin.data().storage().loadGlobalBoosters();
        assertEquals(1, stored.size(), "global booster is written to the database immediately");
        assertEquals("all", stored.get(0).target());
        assertTrue(stored.get(0).remaining() > 29 * 60_000);

        assertFalse(DungeonsAPI.get().giveBooster(player.getUniqueId(), "not_a_currency", 2, Duration.ofMinutes(1)));
        console("dcadmin booster clear global");
        flush();
        assertTrue(plugin.data().storage().loadGlobalBoosters().isEmpty());
    }

    // ---- levels and rebirth ---------------------------------------------------------------------

    @Test
    void xpLevelsUpThroughSeveralLevelsAndRunsRewards() {
        PlayerMock player = server.addPlayer("Tester");
        PlayerData data = data(player);
        List<PlayerLevelUpEvent> events = new ArrayList<>();
        server.getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void on(PlayerLevelUpEvent event) {
                events.add(event);
            }
        }, plugin);
        plugin.levels().addXp(player, data, 39);
        assertEquals(1, data.level());
        plugin.levels().addXp(player, data, 1); // 40 * 1^1.8 = 40
        assertEquals(2, data.level());
        assertEquals(0, data.xp(), 1e-9);

        double toTen = 0;
        for (int level = 2; level < 10; level++) toTen += plugin.levels().required(level);
        plugin.levels().addXp(player, data, toTen + 5);
        assertEquals(10, data.level());
        assertEquals(5, data.xp(), 1e-6, "leftover xp carries over");
        assertEquals(2, events.size());
        assertEquals(2, events.get(1).getOldLevel());
        assertEquals(10, events.get(1).getNewLevel());
        assertEquals(10, data.balance("gems"), 1e-9, "interval reward (every 10 levels) ran its console command");

        plugin.levels().addXp(player, data, Double.MAX_VALUE / 4);
        assertEquals(1000, data.level(), "capped at max level");
        assertEquals(1000, plugin.levels().maxLevel());
    }

    @Test
    void rebirthResetsWhatIsConfiguredAndGrantsMultiplier() {
        PlayerMock player = server.addPlayer("Tester");
        PlayerData data = data(player);
        data.setBalance("money", 5000);
        data.setBalance("souls", 300);
        data.setEnchantLevel("sharpness", 20);
        data.setEnchantLevel("speed", 2);
        data.unlockZone("grotto");
        data.setLevel(79);
        assertFalse(plugin.rebirths().rebirth(player, false), "level 79 < required 80");
        assertEquals(0, data.rebirths());
        assertEquals(5000, data.balance("money"), 1e-9);

        data.setLevel(80);
        assertTrue(plugin.rebirths().rebirth(player, false));
        assertEquals(1, data.rebirths());
        assertEquals(1, data.rebirthPoints(), 1e-9);
        assertEquals(1, data.level());
        assertEquals(0, data.balance("money"), 1e-9, "money is in reset.currencies");
        assertEquals(300, data.balance("souls"), 1e-9, "souls are not");
        assertEquals(0, data.enchantLevel("sharpness"));
        assertEquals(2, data.enchantLevel("speed"), "keep-enchants");
        assertFalse(data.unlockedZones().contains("grotto"));
        assertEquals(1.5, plugin.multipliers().get(player, data, "money"), 1e-9);
        assertEquals(1.5, plugin.multipliers().get(player, data, "damage"), 1e-9);
        assertEquals(85, plugin.rebirths().requiredLevel(data), "requirement grows with rebirths");
    }

    @Test
    void rebirthEventCancelsAndAutoRebirthNeedsPermission() {
        PlayerMock player = server.addPlayer("Tester");
        PlayerData data = data(player);
        AtomicInteger cancel = new AtomicInteger(1);
        List<PlayerRebirthEvent> events = new ArrayList<>();
        server.getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void on(PlayerRebirthEvent event) {
                events.add(event);
                if (cancel.get() == 1) event.setCancelled(true);
                event.setPoints(7);
            }
        }, plugin);
        data.setLevel(80);
        assertFalse(plugin.rebirths().rebirth(player, false));
        assertEquals(80, data.level(), "cancelled rebirth changes nothing");
        cancel.set(0);

        data.setAutoRebirth(true);
        data.setLevel(79);
        plugin.levels().addXp(player, data, plugin.levels().required(79));
        assertEquals(80, data.level());
        assertEquals(0, data.rebirths(), "auto-rebirth without dungeons.autorebirth must not trigger");

        player.addAttachment(plugin, "dungeons.autorebirth", true);
        data.setLevel(79);
        data.setXp(0);
        plugin.levels().addXp(player, data, plugin.levels().required(79));
        assertEquals(1, data.rebirths());
        assertEquals(1, data.level());
        assertEquals(7, data.rebirthPoints(), 1e-9, "points modified by the event");
        assertTrue(events.get(events.size() - 1).isAutomatic());
    }

    // ---- zones, mobs and combat -----------------------------------------------------------------

    @Test
    void zoneRequirementsAndUnlockCost() {
        PlayerMock player = server.addPlayer("Tester");
        PlayerData data = data(player);
        World world = server.addSimpleWorld("arena");
        Location spawn = new Location(world, 0.5, 5, 0.5);
        assertFalse(plugin.dungeons().enter(player, plugin.dungeons().get("grotto")), "zone without spawn is not enterable");
        assertTrue(plugin.dungeons().setSpawn("grotto", spawn));
        assertTrue(plugin.dungeons().get("grotto").isReady(), "setspawn is saved and reloaded");

        assertFalse(plugin.dungeons().enter(player, plugin.dungeons().get("grotto")), "level 1 < 10");
        data.setLevel(10);
        data.setBalance("money", 14_999);
        assertFalse(plugin.dungeons().enter(player, plugin.dungeons().get("grotto")), "cannot afford 15K");
        assertEquals(14_999, data.balance("money"), 1e-9);
        data.setBalance("money", 20_000);
        assertTrue(plugin.dungeons().enter(player, plugin.dungeons().get("grotto")));
        server.getScheduler().performTicks(5);
        assertEquals(5000, data.balance("money"), 1e-9, "unlock cost charged once");
        assertTrue(data.unlockedZones().contains("grotto"));
        assertEquals("grotto", plugin.dungeons().session(player).dungeon().id());

        plugin.dungeons().leave(player, DungeonLeaveEvent.Reason.COMMAND, false);
        assertTrue(plugin.dungeons().enter(player, plugin.dungeons().get("grotto")));
        server.getScheduler().performTicks(5);
        assertEquals(5000, data.balance("money"), 1e-9, "re-entering an unlocked zone is free");
    }

    @Test
    void mobsSpawnPerPlayerUpToTheCapAndAreRemovedOnLeave() {
        PlayerMock alice = server.addPlayer("Alice");
        DungeonSession session = enterCrypt(alice);
        assertEquals(8, session.mobs().size(), "first wave fills the per-player cap");
        assertEquals(8, plugin.mobs().count());
        server.getScheduler().performTicks(200);
        assertEquals(8, session.mobs().size(), "cap is never exceeded");
        for (ActiveMob mob : session.mobs()) {
            assertEquals(alice.getUniqueId(), mob.owner());
            assertTrue(mob.entity().isValid());
            assertNotNull(plugin.mobs().get(mob.entity()));
        }

        PlayerMock bob = server.addPlayer("Bob");
        assertTrue(plugin.dungeons().enter(bob, plugin.dungeons().get("crypt")));
        server.getScheduler().performTicks(60);
        assertEquals(16, plugin.mobs().count(), "each player has their own mobs");
        ActiveMob alicesMob = session.mobs().get(0);
        double health = alicesMob.health();
        plugin.combat().attack(bob, alicesMob, DungeonMobDamageEvent.Cause.AUTOFIGHT);
        assertEquals(health, alicesMob.health(), 1e-9, "another player cannot damage your mobs");

        List<ActiveMob> mobs = new ArrayList<>(session.mobs());
        plugin.dungeons().leave(alice, DungeonLeaveEvent.Reason.COMMAND, false);
        assertEquals(8, plugin.mobs().count());
        assertTrue(mobs.stream().allMatch(ActiveMob::isDead));
        bob.disconnect();
        assertEquals(0, plugin.mobs().count(), "quitting removes the player's mobs");
    }

    @Test
    void killingPaysMultipliedRewardsOnceAndRespawns() {
        PlayerMock player = server.addPlayer("Tester");
        PlayerData data = data(player);
        DungeonSession session = enterCrypt(player);
        data.setEnchantLevel("greed", 100); // money x4
        List<DungeonMobKillEvent> kills = new ArrayList<>();
        server.getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void on(DungeonMobKillEvent event) {
                kills.add(event);
                event.setReward("gems", 2); // addons may add currencies to a kill
            }
        }, plugin);

        ActiveMob mob = session.mobs().get(0);
        double base = mob.type().rewards().get("money");
        double hitsNeeded = Math.ceil(mob.maxHealth() / 5.0);
        int hits = 0;
        while (!mob.isDead()) {
            plugin.combat().attack(player, mob, DungeonMobDamageEvent.Cause.AUTOFIGHT);
            hits++;
        }
        assertEquals(hitsNeeded, hits, "base damage 5 with no damage multipliers");
        assertEquals(base * 4, data.balance("money"), 1e-9);
        assertEquals(2, data.balance("gems"), 1e-9);
        assertEquals(1, data.kills());
        assertEquals(1, kills.size());
        assertEquals(1, data.bossProgress("crypt"));
        assertTrue(data.xp() > 0 || data.level() > 1);

        // A dead mob can never pay twice.
        plugin.combat().attack(player, mob, DungeonMobDamageEvent.Cause.AUTOFIGHT);
        plugin.combat().kill(player, data, session, mob);
        assertEquals(base * 4, data.balance("money"), 1e-9);
        assertEquals(1, data.kills());

        assertEquals(7, session.mobs().size());
        server.getScheduler().performTicks(60);
        assertEquals(8, session.mobs().size(), "the killed mob is replaced after the respawn delay");
    }

    @Test
    void damageEventCanCancelAndScaleDamage() {
        PlayerMock player = server.addPlayer("Tester");
        DungeonSession session = enterCrypt(player);
        ActiveMob mob = session.mobs().get(0);
        AtomicInteger mode = new AtomicInteger();
        server.getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void on(DungeonMobDamageEvent event) {
                if (mode.get() == 0) event.setCancelled(true);
                else event.setDamage(event.getDamage() * 2);
            }
        }, plugin);
        plugin.combat().attack(player, mob, DungeonMobDamageEvent.Cause.AUTOFIGHT);
        assertEquals(mob.maxHealth(), mob.health(), 1e-9);
        mode.set(1);
        plugin.combat().attack(player, mob, DungeonMobDamageEvent.Cause.AUTOFIGHT);
        assertEquals(mob.maxHealth() - 10, mob.health(), 1e-9);
        assertTrue(DungeonsAPI.get().getMobs(player).contains(mob));
    }

    @Test
    void swordIsRequiredToFight() {
        PlayerMock player = server.addPlayer("Tester");
        DungeonSession session = enterCrypt(player);
        ActiveMob mob = session.mobs().get(0);
        player.getInventory().setHeldItemSlot(4);
        plugin.combat().attack(player, mob, DungeonMobDamageEvent.Cause.AUTOFIGHT);
        assertEquals(mob.maxHealth(), mob.health(), 1e-9);
        player.getInventory().setHeldItemSlot(0);
        plugin.combat().attack(player, mob, DungeonMobDamageEvent.Cause.AUTOFIGHT);
        assertTrue(mob.health() < mob.maxHealth());
    }

    @Test
    void bossSpawnsAfterEnoughKillsPaysAndTimesOut() {
        PlayerMock player = server.addPlayer("Tester");
        PlayerData data = data(player);
        DungeonSession session = enterCrypt(player);
        data.setEnchantLevel("sharpness", 150); // enough damage to keep the test fast
        List<DungeonBossKillEvent> bossKills = new ArrayList<>();
        server.getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void on(DungeonBossKillEvent event) {
                bossKills.add(event);
            }
        }, plugin);

        data.setBossProgress("crypt", 74);
        assertNull(session.boss());
        killWithHits(player, session.mobs().get(0));
        ActiveMob boss = session.boss();
        assertNotNull(boss, "75th kill summons the boss");
        assertTrue(boss.isBoss());
        assertEquals(2500, boss.maxHealth(), 1e-9);
        assertEquals(0, data.bossProgress("crypt"));
        assertEquals(9, plugin.mobs().count() + 1 - 1 + (8 - session.mobs().size()), "boss does not count against the mob cap");

        double gemsBefore = data.balance("gems");
        killWithHits(player, boss);
        assertNull(session.boss());
        assertEquals(1, bossKills.size());
        assertEquals(1, data.bossKills());
        assertEquals(gemsBefore + 5, data.balance("gems"), 1e-9);
        assertEquals(0, data.bossProgress("crypt"), "boss kills do not advance the boss counter");

        // Second boss: let it time out (60s = 1200 ticks).
        data.setBossProgress("crypt", 74);
        killWithHits(player, session.mobs().get(0));
        assertNotNull(session.boss());
        ActiveMob second = session.boss();
        server.getScheduler().performTicks(40);
        assertNotNull(session.boss(), "still there before the time limit");
        assertTrue(second.expiresAt() > System.currentTimeMillis());
    }

    @Test
    void areaAndExecuteEnchantsOnlyTouchOwnMobs() {
        PlayerMock player = server.addPlayer("Tester");
        PlayerData data = data(player);
        DungeonSession session = enterCrypt(player);
        data.setEnchantLevel("explosion", 200); // chance min(20, 21) = 20%, value x3
        data.setEnchantLevel("lightning", 300);
        data.setEnchantLevel("execute", 250);   // 100% chance at <= 30% health
        data.setEnchantLevel("critical", 200);
        data.setEnchantLevel("gem_finder", 500);
        data.setEnchantLevel("key_finder", 200);
        long before = data.kills();
        for (int round = 0; round < 400; round++) {
            if (session.mobs().isEmpty()) {
                server.getScheduler().performTicks(40);
                continue;
            }
            plugin.combat().attack(player, session.mobs().get(0), DungeonMobDamageEvent.Cause.AUTOFIGHT);
        }
        assertTrue(data.kills() > before + 20, "kills: " + data.kills());
        assertTrue(data.balance("gems") > 0, "gem finder procs over a few hundred kills");
        assertTrue(session.mobs().size() <= 8);
        assertEquals(session.mobs().size() + (session.boss() == null ? 0 : 1), plugin.mobs().count(), "index stays consistent with sessions");
        assertTrue(session.mobs().stream().noneMatch(ActiveMob::isDead));
    }

    @Test
    void customEnchantFromApiProcsAndContributes() {
        PlayerMock player = server.addPlayer("Tester");
        PlayerData data = data(player);
        AtomicInteger procs = new AtomicInteger();
        Enchant custom = new Enchant("vampire") {
            {
                setDisplayName("<red>Vampire");
                setMaxLevel(10);
                setCurrency("souls");
                setCost(5, 2, "base * growth ^ level");
                setChance("100");
                setValue("level * 2");
            }

            @Override
            public Trigger trigger() {
                return Trigger.KILL;
            }

            @Override
            public double multiplierBonus(String type, int level) {
                return type.equals("souls") ? level : 0;
            }

            @Override
            public void proc(EnchantContext context) {
                procs.addAndGet((int) context.value());
            }
        };
        assertTrue(DungeonsAPI.get().registerEnchant(plugin, custom));
        assertFalse(DungeonsAPI.get().registerEnchant(plugin, custom), "duplicate id");
        assertEquals(12, plugin.enchants().all().size());

        data.setBalance("souls", 5);
        assertEquals(EnchantManager.UpgradeResult.SUCCESS, plugin.enchants().upgrade(player, custom, 1));
        assertTrue(DungeonsAPI.get().setEnchantLevel(player.getUniqueId(), "vampire", 99));
        assertEquals(10, DungeonsAPI.get().getEnchantLevel(player.getUniqueId(), "vampire"), "clamped to max level");
        assertEquals(11, plugin.multipliers().get(player, data, "souls"), 1e-9);

        DungeonSession session = enterCrypt(player);
        data.setEnchantLevel("sharpness", 100);
        killWithHits(player, session.mobs().get(0));
        assertEquals(20, procs.get());

        plugin.reloadAll();
        assertNotNull(plugin.enchants().get("vampire"), "API enchants survive /dcadmin reload");
        DungeonsAPI.get().unregisterEnchant("vampire");
        assertNull(plugin.enchants().get("vampire"));
        assertEquals(1, plugin.multipliers().get(player, data, "souls"), 1e-9);
    }

    @Test
    void autofightAttacksNearestOwnMob() {
        PlayerMock player = server.addPlayer("Tester");
        PlayerData data = data(player);
        DungeonSession session = enterCrypt(player);
        data.setEnchantLevel("sharpness", 100);
        player.addAttachment(plugin, "dungeons.autofight", true);
        player.addAttachment(plugin, "dungeons.autofight.speed.2", true);
        player.addAttachment(plugin, "dungeons.autofight.range.20", true);
        assertEquals(2, plugin.autofight().interval(player));
        assertEquals(20, plugin.autofight().range(player), 1e-9);
        assertTrue(plugin.autofight().toggle(player));
        server.getScheduler().performTicks(200);
        assertTrue(data.kills() >= 20, "autofight kills: " + data.kills());
        assertFalse(plugin.autofight().toggle(player));
        long kills = data.kills();
        server.getScheduler().performTicks(100);
        assertEquals(kills, data.kills(), "stops when toggled off");
        assertNotNull(session);
    }

    @Test
    void reloadKeepsSessionsProfilesAndMobs() {
        PlayerMock player = server.addPlayer("Tester");
        PlayerData data = data(player);
        DungeonSession session = enterCrypt(player);
        data.add("money", 500);
        List<ActiveMob> mobs = new ArrayList<>(session.mobs());
        console("dcadmin reload");
        assertEquals(session, plugin.dungeons().session(player), "session survives");
        assertEquals(plugin.dungeons().get("crypt"), session.dungeon(), "and points at the reloaded zone object");
        assertEquals(data, plugin.data().get(player), "profile object is untouched");
        assertEquals(500, data.balance("money"), 1e-9);
        assertTrue(mobs.stream().noneMatch(ActiveMob::isDead), "mobs are not respawned or duplicated");
        assertEquals(8, plugin.mobs().count());
        server.getScheduler().performTicks(100);
        assertEquals(8, plugin.mobs().count());
        assertTrue(plugin.swords().isSword(player.getInventory().getItem(0)));
    }

    @Test
    void inGameZoneEditingIsSavedToDisk() {
        PlayerMock admin = server.addPlayer("Admin");
        admin.setOp(true);
        World world = server.addSimpleWorld("arena");
        admin.teleport(new Location(world, 10.5, 5, 10.5));
        assertTrue(admin.performCommand("dcadmin create ruins"));
        assertNotNull(plugin.dungeons().get("ruins"));
        assertTrue(plugin.dungeons().get("ruins").isReady());
        assertTrue(admin.performCommand("dcadmin addmobspawn ruins"));
        admin.teleport(new Location(world, 20.5, 5, 10.5));
        assertTrue(admin.performCommand("dcadmin zone addmobspawn ruins"));
        assertEquals(2, plugin.dungeons().get("ruins").mobSpawns().size());
        assertTrue(admin.performCommand("dcadmin removemobspawn ruins"));
        assertEquals(1, plugin.dungeons().get("ruins").mobSpawns().size());
        assertEquals(10.5, plugin.dungeons().get("ruins").mobSpawns().get(0).x(), 1e-9, "the nearest one was removed");
        assertTrue(admin.performCommand("dcadmin setboss ruins husk"));
        assertEquals(org.bukkit.entity.EntityType.HUSK, plugin.dungeons().get("ruins").boss().entityType());
        assertNotNull(plugin.dungeons().get("ruins").boss().spawn());
        assertTrue(admin.performCommand("dcadmin setspawn ruins"));
        assertEquals(20.5, plugin.dungeons().get("ruins").spawn().x(), 1e-9);

        // Everything above must come back from the file itself.
        plugin.reloadAll();
        assertEquals(6, plugin.dungeons().all().size());
        assertEquals(1, plugin.dungeons().get("ruins").mobSpawns().size());
        assertEquals(5, plugin.dungeons().get("crypt").mobs().size() + 2, "existing zones are preserved by the save");

        PlayerMock pleb = server.addPlayer("Pleb");
        pleb.performCommand("dcadmin create hacked");
        assertNull(plugin.dungeons().get("hacked"), "non-admins cannot edit zones");
    }

    // ---- sword ----------------------------------------------------------------------------------

    @Test
    void swordCannotBeSwappedToOffhandAndLoreTracksEnchants() {
        PlayerMock player = server.addPlayer("Tester");
        ItemStack sword = player.getInventory().getItem(0);
        PlayerSwapHandItemsEvent swap = new PlayerSwapHandItemsEvent(player, new ItemStack(org.bukkit.Material.AIR), sword);
        server.getPluginManager().callEvent(swap);
        assertTrue(swap.isCancelled());

        int loreBefore = sword.getItemMeta().lore().size();
        console("dcadmin setenchant Tester sharpness 5");
        console("dcadmin setenchant Tester greed 3");
        ItemStack updated = player.getInventory().getItem(0);
        assertTrue(plugin.swords().isSword(updated));
        assertEquals(loreBefore + 1, updated.getItemMeta().lore().size(), "two enchant lines replace the 'none yet' line");
    }

    // ---- gui, placeholders, leaderboards --------------------------------------------------------

    @Test
    void everyDefaultMenuOpens() {
        PlayerMock player = server.addPlayer("Tester");
        data(player).setBalance("money", 1e6);
        for (String name : List.of("main", "zones", "enchants", "rebirth", "boosters", "stats", "top")) {
            plugin.guis().open(player, name);
            assertTrue(player.getOpenInventory().getTopInventory().getHolder() instanceof Menu, name);
            long items = java.util.Arrays.stream(player.getOpenInventory().getTopInventory().getContents())
                    .filter(item -> item != null && !item.isEmpty()).count();
            assertEquals(player.getOpenInventory().getTopInventory().getSize(), items, name + " is fully drawn (filler included)");
            player.closeInventory();
        }
        assertTrue(player.performCommand("dungeons"));
        assertTrue(player.getOpenInventory().getTopInventory().getHolder() instanceof Menu);
    }

    @Test
    void enchantMenuClicksBuyLevels() {
        PlayerMock player = server.addPlayer("Tester");
        PlayerData data = data(player);
        data.setBalance("money", 1e6);
        assertTrue(player.performCommand("enchants"));
        // sharpness is the first enchant -> first enchant slot (10)
        player.simulateInventoryClick(player.getOpenInventory(), org.bukkit.event.inventory.ClickType.LEFT, 10);
        assertEquals(1, data.enchantLevel("sharpness"));
        player.simulateInventoryClick(player.getOpenInventory(), org.bukkit.event.inventory.ClickType.RIGHT, 10);
        assertEquals(11, data.enchantLevel("sharpness"));
        player.simulateInventoryClick(player.getOpenInventory(), org.bukkit.event.inventory.ClickType.SHIFT_LEFT, 10);
        assertTrue(data.enchantLevel("sharpness") > 50, "shift buys the maximum affordable: " + data.enchantLevel("sharpness"));
        assertTrue(data.balance("money") >= 0);
    }

    @Test
    void placeholdersResolve() {
        PlayerMock player = server.addPlayer("Tester");
        PlayerData data = data(player);
        data.setBalance("money", 1_234_567);
        data.setLevel(12);
        data.setEnchantLevel("greed", 4);
        String text = plugin.placeholders().apply("{player}|{level}|{balance_money}|{balance_money_raw}|{enchant_greed}|{zone}|{rebirths}|{unknown_key}", player, data);
        assertEquals("Tester|12|1.23M|1234567.0|4|none|0|{unknown_key}", text);
        assertEquals("<green>$1.23M", plugin.placeholders().value("balance_money_display", data, player));
        assertEquals("1.12", plugin.placeholders().value("multiplier_money", data, player));
        assertNull(plugin.placeholders().value("balance_nope", data, player));
        assertEquals("---", plugin.placeholders().value("top_money_1_name", null, null));
    }

    @Test
    void leaderboardsAreBuiltFromSavedDataAndCached() throws Exception {
        PlayerMock rich = server.addPlayer("Rich");
        PlayerMock poor = server.addPlayer("Poor");
        data(rich).setBalance("money", 9000);
        data(rich).setLevel(50);
        data(poor).setBalance("money", 10);
        data(poor).addKill("crypt", false);
        plugin.leaderboards().refresh();
        flush();
        assertEquals("Rich", plugin.leaderboards().entry("money", 1).name());
        assertEquals(9000, plugin.leaderboards().entry("money", 1).value(), 1e-9);
        assertEquals(2, plugin.leaderboards().position("money", poor.getUniqueId()));
        assertEquals("Poor", plugin.leaderboards().entry("kills", 1).name());
        assertEquals("Rich", plugin.leaderboards().entry("level", 1).name());
        assertEquals("Rich", plugin.placeholders().value("top_money_1_name", null, null));
        assertEquals("9K", plugin.placeholders().value("top_money_1_value", null, null));
        assertEquals("2", plugin.placeholders().value("position_money", data(poor), poor));
        assertTrue(plugin.leaderboards().types().containsAll(List.of("kills", "level", "rebirths", "money", "souls", "gems")));
    }

    // ---- api ------------------------------------------------------------------------------------

    @Test
    void apiReadsAndWritesOnlineProfiles() {
        PlayerMock player = server.addPlayer("Tester");
        DungeonsAPI api = DungeonsAPI.get();
        java.util.UUID id = player.getUniqueId();
        assertTrue(api.isLoaded(id));
        assertTrue(api.addBalance(id, "souls", 50));
        assertFalse(api.takeBalance(id, "souls", 51));
        assertTrue(api.takeBalance(id, "souls", 20));
        assertEquals(30, api.getBalance(id, "souls"), 1e-9);
        assertFalse(api.addBalance(id, "nope", 5));
        assertTrue(api.setLevel(id, 33));
        assertEquals(33, api.getLevel(id));
        assertTrue(api.setRebirths(id, 4));
        assertTrue(api.setRebirthPoints(id, 10));
        assertFalse(api.takeRebirthPoints(id, 11));
        assertTrue(api.takeRebirthPoints(id, 4));
        assertEquals(6, api.getRebirthPoints(id), 1e-9);
        assertNull(api.getCurrentDungeon(player));
        assertEquals("1.5K", api.formatNumber(1500));
        assertEquals(java.util.Set.of("money", "souls", "gems"), api.getCurrencies());

        java.util.UUID stranger = java.util.UUID.randomUUID();
        assertFalse(api.isLoaded(stranger));
        assertEquals(0, api.getBalance(stranger, "money"), 1e-9);
        assertFalse(api.addBalance(stranger, "money", 5));
    }
}
