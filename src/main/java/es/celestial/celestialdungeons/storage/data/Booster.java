package es.celestial.celestialdungeons.storage.data;

/**
 * Represents an active booster
 */
public class Booster {

    private final String type;
    private final double multiplier;
    private final long duration;
    private final long activatedAt;
    private long expireTime;

    public Booster(String type, double multiplier, long durationSeconds) {
        this.type = type;
        this.multiplier = multiplier;
        this.duration = durationSeconds;
        this.activatedAt = System.currentTimeMillis();
        this.expireTime = activatedAt + (durationSeconds * 1000);
    }

    public Booster(String type, double multiplier, long duration, long activatedAt, long expireTime) {
        this.type = type;
        this.multiplier = multiplier;
        this.duration = duration;
        this.activatedAt = activatedAt;
        this.expireTime = expireTime;
    }

    public String getType() {
        return type;
    }

    public double getMultiplier() {
        return multiplier;
    }

    public long getDuration() {
        return duration;
    }

    public long getActivatedAt() {
        return activatedAt;
    }

    public long getExpireTime() {
        return expireTime;
    }

    public void setExpireTime(long expireTime) {
        this.expireTime = expireTime;
    }

    public long getTimeLeft() {
        return Math.max(0, (expireTime - System.currentTimeMillis()) / 1000);
    }

    public boolean isExpired() {
        return System.currentTimeMillis() >= expireTime;
    }

    public void extendDuration(long additionalSeconds) {
        this.expireTime += (additionalSeconds * 1000);
    }
}
