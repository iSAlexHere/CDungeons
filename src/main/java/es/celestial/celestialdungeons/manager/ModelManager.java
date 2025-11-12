package es.celestial.celestialdungeons.manager;

import es.celestial.celestialdungeons.CelestialDungeons;
import es.celestial.celestialdungeons.util.Logger;
import org.bukkit.entity.Entity;

import java.util.HashMap;
import java.util.Map;

/**
 * Manager for 3D models (via resource packs or plugins like ModelEngine)
 */
public class ModelManager {

    private final CelestialDungeons plugin;
    private final Map<String, ModelData> models;
    private boolean modelEngineEnabled;

    public ModelManager(CelestialDungeons plugin) {
        this.plugin = plugin;
        this.models = new HashMap<>();
    }

    /**
     * Load models
     */
    public void load() {
        // Check if ModelEngine is available
        modelEngineEnabled = plugin.getServer().getPluginManager().getPlugin("ModelEngine") != null;

        if (modelEngineEnabled) {
            Logger.info("ModelEngine detected, 3D models will be available");
        } else {
            Logger.debug("ModelEngine not found, models will use vanilla entities");
        }

        Logger.debug("ModelManager loaded");
    }

    /**
     * Reload models
     */
    public void reload() {
        load();
        Logger.debug("ModelManager reloaded");
    }

    /**
     * Register a model
     */
    public void registerModel(String id, String modelName, double scale) {
        ModelData modelData = new ModelData(id, modelName, scale);
        models.put(id, modelData);
        Logger.debug("Registered model: " + id + " (" + modelName + ")");
    }

    /**
     * Get model by ID
     */
    public ModelData getModel(String id) {
        return models.get(id);
    }

    /**
     * Apply model to entity
     */
    public void applyModel(Entity entity, String modelId) {
        if (!modelEngineEnabled) {
            Logger.debug("ModelEngine not available, skipping model application");
            return;
        }

        ModelData model = getModel(modelId);
        if (model == null) {
            Logger.warn("Model not found: " + modelId);
            return;
        }

        // TODO: Integrate with ModelEngine API
        // Example: ModelEngine.getAPI().createModel(model.getModelName(), entity);

        Logger.debug("Applied model " + modelId + " to entity " + entity.getUniqueId());
    }

    /**
     * Remove model from entity
     */
    public void removeModel(Entity entity) {
        if (!modelEngineEnabled) {
            return;
        }

        // TODO: Integrate with ModelEngine API
        // Example: ModelEngine.getAPI().removeModel(entity);

        Logger.debug("Removed model from entity " + entity.getUniqueId());
    }

    /**
     * Check if ModelEngine is enabled
     */
    public boolean isModelEngineEnabled() {
        return modelEngineEnabled;
    }

    /**
     * Shutdown manager
     */
    public void shutdown() {
        models.clear();
        Logger.debug("ModelManager shutdown");
    }

    /**
     * Model data class
     */
    public static class ModelData {
        private final String id;
        private final String modelName;
        private final double scale;

        public ModelData(String id, String modelName, double scale) {
            this.id = id;
            this.modelName = modelName;
            this.scale = scale;
        }

        public String getId() {
            return id;
        }

        public String getModelName() {
            return modelName;
        }

        public double getScale() {
            return scale;
        }
    }
}
