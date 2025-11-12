package es.celestial.celestialdungeons.hooks;

/**
 * Base interface for plugin hooks
 */
public interface PluginHook {

    /**
     * Attempt to hook into the plugin
     * @return true if successful
     */
    boolean hook();

    /**
     * Unhook from the plugin
     */
    void unhook();

    /**
     * Check if successfully hooked
     * @return true if hooked
     */
    boolean isHooked();

    /**
     * Get the plugin name
     * @return plugin name
     */
    String getPluginName();
}
