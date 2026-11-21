package net.celestialmc.dungeons.enchant.impl;

import net.celestialmc.dungeons.enchant.Enchant;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/**
 * Movement speed while inside a zone. value = potion level (1 = Speed I).
 * The effect is short and re-applied by the zone tick, so it wears off by itself on leaving.
 */
public final class SpeedEnchant extends Enchant {

    public SpeedEnchant(String id) {
        super(id);
    }

    @Override
    public boolean ticks() {
        return true;
    }

    @Override
    public void tick(Player player, int level) {
        int amplifier = (int) Math.max(0, Math.min(9, Math.floor(value(level)) - 1));
        player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 50, amplifier, true, false, false));
    }
}
