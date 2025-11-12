package es.celestial.celestialdungeons.iapi.crystals;

/**
 * Data class for crystals
 */
public class CrystalData {

    private final String type;
    private final String displayName;
    private final int amount;

    public CrystalData(String type, String displayName, int amount) {
        this.type = type;
        this.displayName = displayName;
        this.amount = amount;
    }

    public String getType() {
        return type;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getAmount() {
        return amount;
    }
}
