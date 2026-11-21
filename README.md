# CelestialDungeons

Core plugin for **Dungeons** servers (the EnchantedMC / FadeCloud genre): every player fights
their own private mobs in tiered zones with a soulbound sword, upgrades custom enchants, levels
up, rebirths and stacks boosters. Pets, armor sets, perks and totems are intentionally **not**
included: the core exposes a public API and events for addons to hook into.

| | |
|---|---|
| Server | Paper **1.21.11** (Paper API only: no NMS, no ProtocolLib) |
| Java | 21 |
| Hard dependencies | none |
| Soft dependencies | PlaceholderAPI |
| Storage | SQLite (default) or MySQL/MariaDB through a shaded, relocated HikariCP |

## Contents

- [Installation](#installation)
- [Create a zone step by step](#create-a-zone-step-by-step)
- [Commands](#commands)
- [Permissions](#permissions)
- [Placeholders](#placeholders)
- [Configuration files](#configuration-files)
- [Addon API](#addon-api)
- [Design decisions](#design-decisions)
- [Building and testing](#building-and-testing)

## Installation

1. Build with `mvn clean package` and copy `target/CelestialDungeons-1.0.0.jar` to `plugins/`
   (not the `original-…` jar, which lacks HikariCP).
2. Start the server once. `config.yml`, `messages.yml`, `dungeons.yml`, `enchants.yml` and
   `guis/*.yml` are generated in `plugins/CelestialDungeons/`.
3. Five example zones ship ready to play but **without locations**, because the plugin cannot
   know your world. Stand where players should arrive in each one and run:

   ```
   /dcadmin setspawn crypt
   /dcadmin setspawn grotto
   /dcadmin setspawn fortress
   /dcadmin setspawn citadel
   /dcadmin setspawn sanctum
   ```

   That is enough to play: with no mob spawn points, mobs appear in a ring around the zone spawn.
4. Optional: `/dcadmin setlobby` where `/dungeon leave` should send players.
5. Join, type `/dungeon crypt` (or `/dungeons` for the menu) and hit something.

Requirements for the worlds you use: difficulty must not be **peaceful** (hostile mob types are
removed by the server there). For MySQL, edit `storage` in `config.yml` and restart.

## Create a zone step by step

1. Stand at the arrival point and run `/dcadmin create ruins`. A zone with a placeholder zombie
   and a boss is written to `dungeons.yml`, using your position as the spawn.
2. Walk to each place mobs should appear and run `/dcadmin addmobspawn ruins`. Add as many as you
   like; each mob picks a random point (plus `mobs.spawn-spread`). Made a mistake? Stand near the
   point and run `/dcadmin removemobspawn ruins` (removes the nearest one within 5 blocks).
3. Optional: stand where the boss should appear and run `/dcadmin setboss ruins [entity]`,
   e.g. `/dcadmin setboss ruins ravager`. Without it the boss uses a random mob spawn.
4. Open `dungeons.yml` and edit the zone: name, icon, `order`, requirements, mobs and boss.

   ```yaml
   zones:
     ruins:
       display-name: "<yellow>Sunken Ruins"
       icon: CHISELED_SANDSTONE
       order: 6
       required-level: 90
       required-rebirths: 1
       unlock-cost: { currency: money, amount: 50B }
       radius: 60                 # auto-leave beyond 60 blocks from the spawn (0 = off)
       max-mobs: 10               # per-player cap for this zone (optional)
       spawn: "world,120.5,64,-30.5,90,0"
       mob-spawns: ["world,125.5,64,-30.5,0,0", "world,115.5,64,-26.5,0,0"]
       mobs:
         husk:
           type: HUSK
           name: "<yellow>Ruin Husk"
           health: 90M            # custom double health, any size
           damage: 12             # damage dealt to the player (0 = passive target)
           weight: 70
           xp: 600K
           rewards: { money: 2.2M, souls: 5K }
           equipment: { hand: GOLDEN_SWORD, helmet: GOLDEN_HELMET }
       boss:
         type: RAVAGER
         name: "<gold><bold>Ruin Colossus"
         health: 20B
         damage: 20
         every-kills: 250         # zone kills needed to summon the player's boss
         time-limit: 180          # seconds before it escapes
         scale: 1.4
         xp: 100M
         rewards: { money: 1.5B, souls: 4M, gems: 500 }
   ```
5. Run `/dcadmin reload`. Players already inside zones keep their session and mobs.
6. `/dcadmin zone list` shows every zone and whether it is ready.

## Commands

### Players

| Command | Description |
|---|---|
| `/dungeons` | Main menu |
| `/dungeon` | Zone selector menu |
| `/dungeon <zone>` | Travel to a zone (unlocks it the first time if requirements are met) |
| `/dungeon leave` | Leave the current zone (to the lobby, if set) |
| `/enchants` | Enchant menu: left click +1, right click +10, shift click = max affordable |
| `/rebirth` | Rebirth menu |
| `/rebirth confirm` | Rebirth immediately |
| `/rebirth auto` | Toggle auto-rebirth (needs `dungeons.autorebirth`) |
| `/autofight` | Toggle automatic attacks on your nearest mob |
| `/boosters` | Active personal and global boosters |
| `/stats [player]` | Your stats, or another player's (online or offline) |
| `/dtop [type]` | Leaderboards: `kills`, `level`, `rebirths` or any currency id |

Aliases: `/zone`, `/zones`, `/enchant`, `/upgrades`, `/prestige`, `/af`, `/booster`, `/dungeontop`.

### Admin (`/dcadmin`, alias `/dungeonsadmin`)

| Command | Description |
|---|---|
| `/dcadmin reload` | Reload every config file without touching sessions or profiles |
| `/dcadmin info` | Zones, active sessions, live mobs, storage type |
| `/dcadmin give\|take\|set <player> <currency> <amount>` | Edit a balance. Amounts accept suffixes (`1.5M`) |
| `/dcadmin setlevel <player> <level>` | |
| `/dcadmin setrebirth <player> <rebirths>` | |
| `/dcadmin setenchant <player> <enchant> <level>` | |
| `/dcadmin booster give <player\|global> <target> <multiplier> <duration>` | Target: a currency id, `xp`, `damage` or `all`. Duration: `90`, `30m`, `1h30m`, `2d` |
| `/dcadmin booster clear <player\|global>` | |
| `/dcadmin create <zone>` | New zone at your position |
| `/dcadmin setspawn <zone>` | |
| `/dcadmin addmobspawn <zone>` / `removemobspawn <zone>` | |
| `/dcadmin setboss <zone> [entity]` | Boss spawn at your position, optional entity type |
| `/dcadmin zone list` | (`/dcadmin zone <action> <zone>` also works for all zone actions) |
| `/dcadmin setlobby` | |

All player-targeting admin commands work on **offline** players too (anyone who has joined
before), from the console as well, so they are safe to use in crate/vote/store rewards.
Every command has tab completion.

## Permissions

| Permission | Default | Description |
|---|---|---|
| `dungeons.player` | everyone | Parent of all `dungeons.command.*` below |
| `dungeons.command.menu` / `.dungeon` / `.enchants` / `.rebirth` / `.boosters` / `.stats` / `.top` | everyone | The matching command |
| `dungeons.stats.others` | everyone | `/stats <player>` |
| `dungeons.autofight` | op | `/autofight` |
| `dungeons.autofight.speed.<ticks>` | – | Ticks between automatic hits (lowest wins, default 20, floor `autofight.min-interval-ticks`) |
| `dungeons.autofight.range.<blocks>` | – | Autofight reach (highest wins, default 5, cap `autofight.max-range`) |
| `dungeons.autorebirth` | op | Toggle auto-rebirth |
| `dungeons.multiplier.<type>.<n>` | – | Permanent multiplier, highest wins. `<type>` = `money`, `souls`, `gems`, `xp`, `damage` or any currency. `dungeons.multiplier.money.2` = x2, `dungeons.multiplier.xp.1.5` = x1.5 |
| `dungeons.bypass.requirements` | nobody | Enter any zone ignoring level/rebirth/cost |
| `dungeons.admin` | op | Everything in `/dcadmin` (parent of the nodes below) |
| `dungeons.admin.reload` / `.economy` / `.progress` / `.booster` / `.zones` | op | Subsets of `/dcadmin` |

Numeric nodes are re-read every 10 seconds per player.

## Placeholders

The same keys work in three places:

- **inside the plugin's own configs** (scoreboard, sword lore, GUIs) as `{key}`
- **PlaceholderAPI** as `%cdungeons_key%` (plain text, no colors)
- PlaceholderAPI placeholders of other plugins (`%vault_rank%`…) are also resolved inside the
  scoreboard, sword lore and GUIs when PlaceholderAPI is installed.

`<currency>` is `money`, `souls`, `gems` or any currency you add. `<type>` is `damage`, `xp` or a currency.

| Key | Value |
|---|---|
| `player` | Player name |
| `level`, `max_level` | Dungeon level / configured maximum |
| `xp`, `xp_raw` | Current xp, formatted / raw |
| `xp_required`, `xp_required_raw` | XP needed for the next level |
| `xp_percent`, `xp_bar` | Progress to the next level (0-100 / bar; the bar is MiniMessage, configs only) |
| `rebirths`, `rebirth_points`, `rebirth_points_raw` | |
| `rebirth_required_level`, `rebirth_cost`, `rebirth_next_points`, `rebirth_ready` | Requirements of the next rebirth |
| `rebirth_multiplier_<type>`, `rebirth_next_multiplier_<type>` | Rebirth multiplier now / after the next rebirth |
| `kills`, `kills_raw`, `boss_kills`, `boss_kills_raw` | |
| `balance_<currency>` | Short format (`1.23M`) |
| `balance_<currency>_raw` | Full number |
| `balance_<currency>_display` | With the currency's own format (`$1.23M`) |
| `multiplier_<type>` | Final multiplier from every source combined |
| `booster_<type>` | Booster-only multiplier (personal x global) |
| `enchant_<id>` | Level of an enchant |
| `damage` | Damage of one hit with the current multipliers |
| `zone`, `zone_name` | Current zone id (`none`) / display name |
| `zone_kills`, `mobs_alive` | Kills in the current zone / own mobs alive |
| `boss_progress`, `boss_required` | Kills towards the zone boss / kills needed |
| `autofight`, `autorebirth` | Enabled / Disabled |
| `position_<board>` | Player's rank on a leaderboard (`-` if outside the cached top) |
| `top_<board>_<n>_name` | Name at position n (`top_money_1_name`) |
| `top_<board>_<n>_value`, `top_<board>_<n>_value_raw` | Value at position n |

Boards: `kills`, `level`, `rebirths` and every currency id. `top_*` placeholders need no player,
so they work in holograms.

## Configuration files

| File | Contents |
|---|---|
| `config.yml` | Storage, number suffixes, currencies, mob behaviour, combat, sword, levels, rebirth, boosters, multiplier mode, autofight, action bar, scoreboard, leaderboards, sounds |
| `messages.yml` | Every player-facing message (MiniMessage). `""` disables a message |
| `dungeons.yml` | Zones, mobs and bosses |
| `enchants.yml` | Enchants: type, max level, currency, cost/chance/value formulas |
| `guis/*.yml` | `main`, `zones`, `enchants`, `rebirth`, `boosters`, `stats`, `top`. Any extra file becomes a static menu you can open with the `open:<file>` action |

Formulas (`+ - * / % ^`, parentheses, `min max floor ceil round sqrt abs log log10 pow`) are used
for enchant cost/chance/value (`level`, `base`, `growth`), the xp curve (`level`) and everything
in `rebirth` (`rebirths`). Any number in a config can use a suffix: `2.5M`, `40B`, `1.2Qa`.

**Adding a currency**: add a block under `currencies` in `config.yml` and `/dcadmin reload`. It
immediately works in mob rewards, enchant costs, boosters, `/dcadmin give`, `/dtop <id>`,
permissions (`dungeons.multiplier.<id>.<n>`) and placeholders.

**Key Finder** ships with an empty `commands` list (the core cannot know your crates plugin), so it
does nothing until you add your give-key command in `enchants.yml`.

### Default balance

Each example zone has roughly 20x the health and 14x the money of the previous one. Sharpness is
exponential (`1.053 ^ level - 1`) with a `1.07 ^ level` cost, tuned so that a player who just paid
for a zone needs about 5-10 hits per mob there. Unlock costs: free, 15K, 750K, 40M, 2.5B; level
requirements 1, 10, 25, 45, 70; first rebirth at level 80. These numbers come from the formulas,
not from long play sessions: treat them as a sensible starting point and tune to taste.

## Addon API

Add the plugin jar as a `provided` dependency and declare it in your addon's `plugin.yml`:

```yaml
depend: [CelestialDungeons]
```

`DungeonsAPI` is registered in Bukkit's `ServicesManager`; `DungeonsAPI.get()` is a shortcut.
All API calls must be made on the main thread, and UUID-based methods work on online players.

### What you get

- **`DungeonsAPI`**: read/modify currencies, level, xp, rebirths, rebirth points and enchant levels;
  current zone and the player's own mobs; enter/leave a zone; deal damage on a player's behalf;
  final multipliers; boosters; register `MultiplierProvider`s and custom enchants.
- **`MultiplierProvider`**: one method, `getMultiplier(player, type)`, plugged into the single
  multiplier calculation used for every hit and every reward.
- **`Enchant`**: subclass it to add enchants. They appear in the menu and on the sword, are bought
  with the normal upgrade flow, and can be rebalanced from `enchants.yml` by adding a section with
  the same id.
- **Events** (package `net.celestialmc.dungeons.api.event`):

| Event | Cancellable | Editable |
|---|---|---|
| `DungeonMobDamageEvent` | yes | damage (`getCause()`: MELEE, AUTOFIGHT, ENCHANT, CUSTOM) |
| `DungeonMobKillEvent` | no | rewards map (currency -> amount) and xp |
| `DungeonBossSpawnEvent` | yes | – |
| `DungeonBossKillEvent` | no | same as mob kill (it extends `DungeonMobKillEvent`, so mob-kill listeners get bosses too) |
| `PlayerLevelUpEvent` | no | – |
| `PlayerRebirthEvent` | yes | rebirth points |
| `EnchantUpgradeEvent` | yes | total cost |
| `EnchantProcEvent` | yes | value |
| `DungeonEnterEvent` | yes | – |
| `DungeonLeaveEvent` | no | – (`getReason()`) |

### Example addon

A pets addon that multiplies money, boosts damage against bosses, gives bonus souls on boss kills
and adds a custom "Vampire" enchant:

```java
package com.example.pets;

import net.celestialmc.dungeons.api.DungeonsAPI;
import net.celestialmc.dungeons.api.event.DungeonBossKillEvent;
import net.celestialmc.dungeons.api.event.DungeonMobDamageEvent;
import net.celestialmc.dungeons.enchant.Enchant;
import net.celestialmc.dungeons.enchant.EnchantContext;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class PetsAddon extends JavaPlugin implements Listener {

    /** Your own cache: equipped pet level per player. Never hit a database from a provider. */
    private final Map<UUID, Integer> petLevels = new ConcurrentHashMap<>();

    @Override
    public void onEnable() {
        DungeonsAPI api = DungeonsAPI.get();

        // 1. Join the unified multiplier calculation: +2% money per pet level.
        api.registerMultiplierProvider(this, (player, type) ->
                type.equals("money") ? 1.0 + 0.02 * petLevels.getOrDefault(player.getUniqueId(), 0) : 1.0);

        // 2. A custom enchant, bought and displayed like the built-in ones.
        api.registerEnchant(this, new VampireEnchant());

        getServer().getPluginManager().registerEvents(this, this);
    }

    /** 3. Modify damage: pets deal +50% to bosses. */
    @EventHandler(ignoreCancelled = true)
    public void onDamage(DungeonMobDamageEvent event) {
        if (event.getMob().isBoss() && petLevels.containsKey(event.getPlayer().getUniqueId())) {
            event.setDamage(event.getDamage() * 1.5);
        }
    }

    /** 4. Edit rewards: double souls from bosses and pay a bonus through the API. */
    @EventHandler
    public void onBossKill(DungeonBossKillEvent event) {
        event.setReward("souls", event.getReward("souls") * 2);
        Player player = event.getPlayer();
        DungeonsAPI.get().addBalance(player.getUniqueId(), "gems", 5);
    }

    /** Heals the player on kill. value = half hearts healed. */
    private static final class VampireEnchant extends Enchant {

        VampireEnchant() {
            super("vampire");
            setDisplayName("<dark_red>Vampire");
            setDescription(List.of("<gray>Chance to heal when you kill a mob."));
            setIcon(Material.REDSTONE);
            setMaxLevel(50);
            setCurrency("souls");
            setCost(200, 1.08, "base * growth ^ level");
            setChance("min(50, 5 + level)");
            setValue("1 + level / 10");
        }

        @Override
        public Trigger trigger() {
            return Trigger.KILL;
        }

        @Override
        public void proc(EnchantContext context) {
            Player player = context.player();
            player.heal(context.value());
        }
    }
}
```

Providers and enchants registered by an addon are removed automatically when it disables.

## Design decisions

The brief left these open; this is what was chosen and why.

**Gameplay**

- **Zones are sessions, not regions.** A player is "in" a zone after `/dungeon <zone>` (or the
  menu) and leaves by command, changing world, disconnecting or, if `radius` is set, walking away.
  No WorldGuard needed, and one arena can be shared by every player.
- **Unlocks are permanent** until a rebirth resets them. The level/rebirth requirement and cost
  are checked once; entering an unlocked zone is always free.
- **Mobs are static.** "No vanilla AI" is done with `setAI(false)`: mobs do not walk. The plugin
  turns them to face the player and, for mobs with `damage > 0`, hits the player in melee range.
  At most `mobs.max-attackers` (default 1) mob hits per attack interval, and each kill heals
  `combat.heal-on-kill` (default 1), so an active or autofighting player out-heals a crowd while
  an idle one is still in danger. Set a mob's `damage` to 0 for a passive target.
- **Dying in a zone** respawns the player at the zone spawn with their session and mobs intact.
- **Rejoining** puts the player back into the zone they logged out in (`dungeon.rejoin-last-zone`).
- **The sword stores nothing.** Only the owner's UUID is on the item (PDC); enchant levels live in
  the profile and the lore is a rendering of it. Deleting or duplicating the item can never lose
  or duplicate progress. A foreign or duplicate sword is removed the next time the sword is checked.
- **Sword movement**: by default it can be rearranged inside the player's own inventory but not
  dropped, put in any container, moved to the offhand, crafting grid or armor slots, placed in
  item frames or lost on death. `sword.lock-slot: true` pins it completely.
- **Hits need the sword in hand** (`combat.require-sword`), and manual hits are rate limited
  (`combat.min-hit-interval-ms`, default 20/s). The sword removes the vanilla attack cooldown.
- **Speed** gives movement speed inside zones. **Sharpness, Greed, Soul Harvest and Wisdom** are
  one enchant type (`STAT`) with different targets, so you can add "Gem Greed" in config alone.
- **Execute** ignores bosses by default (`affects-bosses`).
- **Boosters** with the same target and multiplier extend each other; different ones stack
  additively or only the strongest counts (`boosters.stackable`). Personal boosters pause while
  offline by default; global ones run on wall-clock time.
- **Multipliers** from different sources multiply together by default (`multipliers.mode`).
- **Rebirth points** are a stored stat with no built-in shop: they exist for your perks addon
  (`getRebirthPoints` / `takeRebirthPoints`).
- **Leaderboards** show the top 100 per board, refreshed every 5 minutes; a player outside the
  cached top has no position.

**Technical**

- **One database thread.** All SQL runs on a single FIFO thread. A quit-save is therefore always
  written before the load of the same player's next login, which closes the usual relog dupe /
  rollback window without locks. Profiles are snapshotted on the main thread and written in one
  transaction.
- **Login**: the profile is loaded in `AsyncPlayerPreLoginEvent`. If it cannot be loaded the login
  is refused rather than letting someone play without data. If a second login for the same account
  raced the first session's save, it is refused once ("please reconnect") instead of using stale data.
- **Offline edits** (`/dcadmin` on offline players) are queued per player and applied one at a
  time, so several reward commands in a row cannot overwrite each other.
- **Per-player indexes.** Each session holds its own mob list; lookups by entity are a hash get.
  Nothing ever scans world entities. One repeating task (every 10 ticks) serves all sessions,
  autofight iterates only players who enabled it.
- **Reload** replaces zone/enchant definitions and re-points live sessions at the new objects.
  Profiles, sessions and mobs are untouched; open menus are closed.
- **Death animation** is the vanilla one; the mob's name is cleared first because vanilla logs
  every named entity death to the console.
- **Commands are declared in `plugin.yml`** (classic Bukkit commands), per the brief.
- **Not supported**: Folia (the Bukkit scheduler is used) and sharing one MySQL database between
  several servers at the same time (there is no cross-server locking or sync).
- `mob.MobEntityFactory` and `DungeonManager#setTeleporter` exist so the logic can be tested on
  MockBukkit, which lacks some entity calls. The plugin always uses the Paper implementations.

## Building and testing

```bash
mvn clean package
```

Produces `target/CelestialDungeons-1.0.0.jar` and runs 41 tests:

- `UtilTest`: formulas, number formatting/parsing, durations, locations.
- `PluginIntegrationTest`: enables the real plugin on [MockBukkit](https://github.com/MockBukkit/MockBukkit)
  with the default configs and a temporary SQLite file, and covers profiles and relogs, admin
  commands (online and offline), enchant purchases, multipliers, boosters, levels, rebirth, zones,
  kills and rewards, bosses, autofight, reload, zone editing, menus, placeholders, leaderboards
  and the API.

`live-test/bot.js` is the [mineflayer](https://github.com/PrismarineJS/mineflayer) script used to
smoke-test against a real Paper 1.21.11 server with two clients (per-player visibility, combat,
autofight, menus, relog). It expects an offline-mode server on port 25599 and the path of a FIFO
feeding the server console as its argument.
