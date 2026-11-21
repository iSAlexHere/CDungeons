package net.celestialmc.dungeons.config;

import net.celestialmc.dungeons.CelestialDungeons;
import net.celestialmc.dungeons.util.Text;
import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/** messages.yml accessor. Every player-facing string goes through here. */
public final class Messages {

    private final CelestialDungeons plugin;
    private YamlConfiguration config = new YamlConfiguration();
    private String prefix = "";

    public Messages(CelestialDungeons plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        File file = new File(plugin.getDataFolder(), "messages.yml");
        YamlConfiguration loaded = YamlConfiguration.loadConfiguration(file);
        // Bundled file acts as defaults so new keys keep working after an update.
        try (InputStream in = plugin.getResource("messages.yml")) {
            if (in != null) loaded.setDefaults(YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8)));
        } catch (Exception ignored) {
            // defaults are optional
        }
        this.config = loaded;
        this.prefix = loaded.getString("prefix", "");
    }

    /** Raw MiniMessage string with {prefix} and the given {key} placeholders replaced. Empty if the message is disabled. */
    public String raw(String key, String... keyValues) {
        String text = config.getString(key);
        if (text == null) return key;
        return Text.replace(text.replace("{prefix}", prefix), keyValues);
    }

    public Component get(String key, String... keyValues) {
        return Text.mm(raw(key, keyValues));
    }

    /** Sends the message unless it has been blanked out in messages.yml. */
    public void send(CommandSender target, String key, String... keyValues) {
        String text = raw(key, keyValues);
        if (!text.isEmpty()) target.sendMessage(Text.mm(text));
    }
}
