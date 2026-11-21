package net.celestialmc.dungeons.enchant;

import net.celestialmc.dungeons.util.Cfg;
import net.celestialmc.dungeons.util.Formula;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;
import java.util.logging.Logger;

/**
 * Base class of every sword enchant, built-in or registered by an addon.
 *
 * <p>An enchant is described by three formulas, all using the variable {@code level}:</p>
 * <ul>
 *   <li><b>cost</b> - price of buying the level after {@code level} (extra variables {@code base}, {@code growth})</li>
 *   <li><b>chance</b> - proc chance in percent (0-100) for triggered enchants</li>
 *   <li><b>value</b> - the strength of the effect; its meaning depends on the enchant</li>
 * </ul>
 *
 * <p>Addons subclass this, set defaults in the constructor with the protected setters and register
 * the instance through {@code DungeonsAPI#registerEnchant}. If enchants.yml contains a section with
 * the same id, it overrides those defaults, so server owners can rebalance addon enchants too.</p>
 */
public abstract class Enchant {

    /** When {@link #proc(EnchantContext)} is invoked. */
    public enum Trigger {
        /** Never procs; contributes through {@link #multiplierBonus} or {@link #tick}. */
        PASSIVE,
        /** Rolled on every direct hit, before the damage is applied. May change the damage. */
        HIT,
        /** Rolled on every direct hit, after the damage was applied. */
        AFTER_HIT,
        /** Rolled when a mob dies. */
        KILL
    }

    private static final Logger LOGGER = Logger.getLogger("CelestialDungeons");

    private final String id;
    private String displayName;
    private List<String> description = List.of();
    private Material icon = Material.ENCHANTED_BOOK;
    private int customModelData;
    private int maxLevel = 100;
    private String currency = "money";
    private double costBase = 100;
    private double costGrowth = 1.1;
    private Formula cost = Formula.parse("base * growth ^ level");
    private Formula chance = Formula.constant(100);
    private Formula value = Formula.parse("level");
    private int requiredLevel;
    private int requiredRebirths;
    private boolean enabled = true;

    protected Enchant(String id) {
        this.id = id.toLowerCase(Locale.ROOT);
        this.displayName = id;
    }

    // ---- behaviour, overridden by implementations -----------------------------------------------

    public Trigger trigger() {
        return Trigger.PASSIVE;
    }

    /**
     * Additive bonus this enchant gives to a multiplier type ("damage", "xp" or a currency id).
     * 0.5 means +50%. Called on the hot path: keep it cheap.
     */
    public double multiplierBonus(String type, int level) {
        return 0;
    }

    /** Extra condition checked before the chance roll (e.g. Execute only below a health threshold). */
    public boolean canProc(EnchantContext context, int level) {
        return true;
    }

    /** The effect. Only called for non-passive triggers after the chance roll and the EnchantProcEvent. */
    public void proc(EnchantContext context) {
    }

    /** @return true to receive {@link #tick} twice per second while the player is inside a zone */
    public boolean ticks() {
        return false;
    }

    public void tick(Player player, int level) {
    }

    /** Hook for implementations to read their own keys from the enchant's config section. */
    protected void loadExtra(ConfigurationSection section) {
    }

    // ---- configuration --------------------------------------------------------------------------

    /** Applies a section of enchants.yml on top of the current values. */
    public final void configure(ConfigurationSection section) {
        enabled = section.getBoolean("enabled", enabled);
        displayName = section.getString("display-name", displayName);
        if (section.isList("description")) description = List.copyOf(section.getStringList("description"));
        Material material = Material.matchMaterial(section.getString("icon", icon.name()));
        if (material != null && material.isItem()) icon = material;
        customModelData = section.getInt("custom-model-data", customModelData);
        maxLevel = Math.max(1, section.getInt("max-level", maxLevel));
        currency = section.getString("currency", currency).toLowerCase(Locale.ROOT);
        costBase = Cfg.num(section, "cost.base", costBase);
        costGrowth = Cfg.num(section, "cost.growth", costGrowth);
        cost = Cfg.formula(section, "cost.formula", cost.source(), LOGGER);
        chance = Cfg.formula(section, "chance", chance.source(), LOGGER);
        value = Cfg.formula(section, "value", value.source(), LOGGER);
        requiredLevel = section.getInt("required-level", requiredLevel);
        requiredRebirths = section.getInt("required-rebirths", requiredRebirths);
        loadExtra(section);
    }

    // ---- maths ----------------------------------------------------------------------------------

    /** Price of going from {@code currentLevel} to {@code currentLevel + 1}. */
    public double cost(int currentLevel) {
        double result = cost.eval("level", currentLevel, "base", costBase, "growth", costGrowth);
        return Double.isFinite(result) ? Math.max(0, result) : Double.MAX_VALUE;
    }

    /** Proc chance in percent, clamped to 0-100. */
    public double chance(int level) {
        return Math.max(0, Math.min(100, chance.eval("level", level)));
    }

    public double value(int level) {
        return value.eval("level", level);
    }

    // ---- getters / protected setters for addon defaults -----------------------------------------

    public final String id() {
        return id;
    }

    /** MiniMessage name. */
    public String displayName() {
        return displayName;
    }

    public List<String> description() {
        return description;
    }

    public Material icon() {
        return icon;
    }

    public int customModelData() {
        return customModelData;
    }

    public int maxLevel() {
        return maxLevel;
    }

    public String currency() {
        return currency;
    }

    public int requiredLevel() {
        return requiredLevel;
    }

    public int requiredRebirths() {
        return requiredRebirths;
    }

    public boolean enabled() {
        return enabled;
    }

    protected void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    protected void setDescription(List<String> description) {
        this.description = List.copyOf(description);
    }

    protected void setIcon(Material icon) {
        this.icon = icon;
    }

    protected void setMaxLevel(int maxLevel) {
        this.maxLevel = Math.max(1, maxLevel);
    }

    protected void setCurrency(String currency) {
        this.currency = currency.toLowerCase(Locale.ROOT);
    }

    /** @param formula uses the variables level, base and growth */
    protected void setCost(double base, double growth, String formula) {
        this.costBase = base;
        this.costGrowth = growth;
        this.cost = Formula.parse(formula);
    }

    protected void setChance(String formula) {
        this.chance = Formula.parse(formula);
    }

    protected void setValue(String formula) {
        this.value = Formula.parse(formula);
    }

    protected void setRequiredLevel(int requiredLevel) {
        this.requiredLevel = requiredLevel;
    }
}
