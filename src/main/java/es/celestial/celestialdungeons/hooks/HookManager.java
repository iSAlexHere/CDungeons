package es.celestial.celestialdungeons.hooks;

import es.celestial.celestialdungeons.CelestialDungeons;
import es.celestial.celestialdungeons.hooks.rivalpets.RivalPetsHook;
import es.celestial.celestialdungeons.util.Logger;
import org.bukkit.Bukkit;

import java.util.HashMap;
import java.util.Map;

/**
 * Manages external plugin hooks
 */
public class HookManager {

    private final CelestialDungeons plugin;
    private final Map<String, PluginHook> hooks;

    public HookManager(CelestialDungeons plugin) {
        this.plugin = plugin;
        this.hooks = new HashMap<>();
    }

    /**
     * Initialize all hooks
     */
    public void initializeHooks() {
        // Try to hook into RivalPets
        if (Bukkit.getPluginManager().getPlugin("RivalPets") != null) {
            try {
                RivalPetsHook rivalPetsHook = new RivalPetsHook(plugin);
                if (rivalPetsHook.hook()) {
                    hooks.put("RivalPets", rivalPetsHook);
                    Logger.success("Successfully hooked into RivalPets");
                }
            } catch (Exception e) {
                Logger.error("Failed to hook into RivalPets: " + e.getMessage());
            }
        }

        // Add more hooks here as needed
        // Example: PlaceholderAPI, Vault, etc.
    }

    /**
     * Get a specific hook
     */
    public PluginHook getHook(String pluginName) {
        return hooks.get(pluginName);
    }

    /**
     * Check if a hook is enabled
     */
    public boolean isHooked(String pluginName) {
        return hooks.containsKey(pluginName) && hooks.get(pluginName).isHooked();
    }

    /**
     * Get RivalPets hook
     */
    public RivalPetsHook getRivalPetsHook() {
        return (RivalPetsHook) hooks.get("RivalPets");
    }

    /**
     * Unhook all plugins
     */
    public void unhookAll() {
        for (PluginHook hook : hooks.values()) {
            try {
                hook.unhook();
            } catch (Exception e) {
                Logger.error("Failed to unhook " + hook.getPluginName() + ": " + e.getMessage());
            }
        }
        hooks.clear();
        Logger.info("Unhooked from all external plugins");
    }
}
