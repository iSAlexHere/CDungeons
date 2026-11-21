package net.celestialmc.dungeons.mob;

import net.celestialmc.dungeons.CelestialDungeons;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Ageable;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Slime;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.Map;
import java.util.function.Consumer;

/**
 * The real implementation, using only the Paper API (no NMS, no packets): the entity is invisible
 * to everyone by default and shown to its owner alone, has no AI, is never saved to disk and never
 * picks anything up.
 */
public final class PaperMobEntityFactory implements MobEntityFactory {

    private final CelestialDungeons plugin;

    public PaperMobEntityFactory(CelestialDungeons plugin) {
        this.plugin = plugin;
    }

    @Override
    public LivingEntity spawn(Player owner, MobType type, Location location) {
        Entity entity = spawnEntity(location, type.entityType().getEntityClass(), spawned -> configure(spawned, type));
        if (!(entity instanceof LivingEntity living) || !entity.isValid()) {
            if (entity != null) entity.remove();
            return null;
        }
        // Hidden from everyone by default; only the owner is sent the entity.
        owner.showEntity(plugin, entity);
        return living;
    }

    @Override
    public void hurt(LivingEntity entity) {
        entity.playHurtAnimation(0);
    }

    /** Generic helper so the wildcard entity class can be captured. randomizeData=false: no random gear, babies or jockeys. */
    private <T extends Entity> T spawnEntity(Location location, Class<T> type, Consumer<Entity> setup) {
        if (type == null) return null;
        return location.getWorld().spawn(location, type, false, setup);
    }

    /** Runs before the entity is added to the world, so nobody ever sees it un-configured. */
    private void configure(Entity entity, MobType type) {
        entity.setVisibleByDefault(false);
        entity.setPersistent(false);
        entity.setSilent(plugin.getConfig().getBoolean("mobs.silent", true));
        entity.addScoreboardTag(MobManager.TAG);
        entity.setCustomNameVisible(true);
        entity.setGlowing(type.glowing());
        if (entity instanceof LivingEntity living) {
            living.setAI(false);
            living.setCollidable(false);
            living.setRemoveWhenFarAway(false);
            living.setCanPickupItems(false);
            EntityEquipment equipment = living.getEquipment();
            if (equipment != null) {
                equipment.clear();
                for (Map.Entry<EquipmentSlot, Material> entry : type.equipment().entrySet()) {
                    equipment.setItem(entry.getKey(), new ItemStack(entry.getValue()));
                }
            }
            if (type.scale() != 1.0) {
                AttributeInstance scale = living.getAttribute(Attribute.SCALE);
                if (scale != null) scale.setBaseValue(type.scale());
            }
        }
        if (entity instanceof Ageable ageable) ageable.setAdult();
        if (entity instanceof Slime slime) slime.setSize(type.slimeSize());
    }
}
