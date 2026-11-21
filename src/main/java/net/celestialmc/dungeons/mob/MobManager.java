package net.celestialmc.dungeons.mob;

import net.celestialmc.dungeons.CelestialDungeons;
import net.celestialmc.dungeons.util.NumberFormatter;
import net.celestialmc.dungeons.util.Text;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Spawns and indexes dungeon mobs. Lookups are a single hash get by entity UUID, so no code path
 * ever needs to scan the entities of a world.
 */
public final class MobManager {

    /** Scoreboard tag on every dungeon mob; lets listeners recognise them even after they left the index. */
    public static final String TAG = "celestialdungeons_mob";

    private final CelestialDungeons plugin;
    private final Map<UUID, ActiveMob> byEntity = new HashMap<>();
    private MobEntityFactory factory;

    public MobManager(CelestialDungeons plugin) {
        this.plugin = plugin;
        this.factory = new PaperMobEntityFactory(plugin);
    }

    public ActiveMob get(Entity entity) {
        return byEntity.get(entity.getUniqueId());
    }

    public int count() {
        return byEntity.size();
    }

    /** Test seam: replaces the entity factory. */
    public void setEntityFactory(MobEntityFactory factory) {
        this.factory = factory;
    }

    /** @return the spawned mob, or null if the entity could not be spawned (cancelled, peaceful world...) */
    public ActiveMob spawn(Player owner, MobType type, Location location) {
        LivingEntity entity = factory.spawn(owner, type, location);
        if (entity == null) return null;
        ActiveMob mob = new ActiveMob(entity, type, owner.getUniqueId());
        byEntity.put(entity.getUniqueId(), mob);
        updateName(mob);
        return mob;
    }

    /** Hurt animation for a mob that survived a hit. */
    public void hurt(ActiveMob mob) {
        factory.hurt(mob.entity());
    }

    /** Refreshes the health bar shown in the mob's name. */
    public void updateName(ActiveMob mob) {
        String format = plugin.getConfig().getString(mob.isBoss() ? "mobs.boss-name-format" : "mobs.name-format",
                "{name} <red>{health}<gray>/<red>{max}");
        double percent = mob.maxHealth() <= 0 ? 0 : mob.health() / mob.maxHealth();
        String time = mob.expiresAt() > 0 ? Text.duration(mob.expiresAt() - System.currentTimeMillis()) : "";
        mob.entity().customName(Text.mm(Text.replace(format,
                "name", mob.type().name(),
                "health", NumberFormatter.format(Math.ceil(mob.health())),
                "max", NumberFormatter.format(mob.maxHealth()),
                "percent", String.valueOf((int) Math.ceil(percent * 100)),
                "bar", Text.bar(percent, 10, "<red>", "<dark_gray>", "|"),
                "time", time)));
    }

    /**
     * Removes the mob from the index and the world.
     *
     * @param animate play the vanilla death animation instead of vanishing instantly
     */
    public void remove(ActiveMob mob, boolean animate) {
        mob.markDead();
        byEntity.remove(mob.entity().getUniqueId());
        LivingEntity entity = mob.entity();
        if (!entity.isValid()) return;
        if (animate && plugin.getConfig().getBoolean("mobs.death-animation", true)) {
            // Vanilla logs "Named entity ... died" to the console for every named mob, which would be
            // thousands of lines per minute on a busy server: drop the name before the death animation.
            entity.setCustomNameVisible(false);
            entity.customName(null);
            // Drops and xp orbs are cleared in MobListener (the entity keeps its scoreboard tag).
            entity.setHealth(0);
        } else {
            entity.remove();
        }
    }

    /** Drops an index entry whose entity is already gone (chunk unload, /kill...). */
    public void forget(ActiveMob mob) {
        mob.markDead();
        byEntity.remove(mob.entity().getUniqueId());
        if (mob.entity().isValid()) mob.entity().remove();
    }
}
