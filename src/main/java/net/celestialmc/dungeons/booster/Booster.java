package net.celestialmc.dungeons.booster;

/**
 * A temporary multiplier. {@code target} is a currency id, "xp", "damage" or "all"
 * (every currency plus xp). Global boosters live in their own table, personal ones are saved
 * inside the owning player's data so both are written atomically with the rest of the profile.
 */
public final class Booster {

    private final String id;
    private final String target;
    private final double multiplier;
    private final String source;
    private long expiresAt;

    public Booster(String id, String target, double multiplier, long expiresAt, String source) {
        this.id = id;
        this.target = target;
        this.multiplier = multiplier;
        this.expiresAt = expiresAt;
        this.source = source == null ? "" : source;
    }

    public String id() {
        return id;
    }

    public String target() {
        return target;
    }

    public double multiplier() {
        return multiplier;
    }

    public String source() {
        return source;
    }

    public long expiresAt() {
        return expiresAt;
    }

    public void extend(long millis) {
        this.expiresAt += millis;
    }

    public long remaining() {
        return Math.max(0, expiresAt - System.currentTimeMillis());
    }

    public boolean expired() {
        return System.currentTimeMillis() >= expiresAt;
    }

    public boolean appliesTo(String key) {
        return target.equals(key) || (target.equals("all") && !key.equals("damage"));
    }

    public Booster copy() {
        return new Booster(id, target, multiplier, expiresAt, source);
    }
}
