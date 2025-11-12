package es.celestial.celestialdungeons.commands;

import es.celestial.celestialdungeons.CelestialDungeons;
import es.celestial.celestialdungeons.commands.annotations.Command;
import es.celestial.celestialdungeons.util.Logger;
import org.bukkit.command.CommandMap;
import org.bukkit.command.PluginCommand;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

/**
 * Manages command registration using the annotation system
 */
public class CommandManager {

    private final CelestialDungeons plugin;
    private final List<AbstractCommand> registeredCommands;

    public CommandManager(CelestialDungeons plugin) {
        this.plugin = plugin;
        this.registeredCommands = new ArrayList<>();
    }

    /**
     * Register a command class
     */
    public void registerCommand(Class<? extends AbstractCommand> commandClass) {
        try {
            // Check if class has @Command annotation
            Command cmdAnnotation = commandClass.getAnnotation(Command.class);
            if (cmdAnnotation == null) {
                Logger.error("Command class " + commandClass.getSimpleName() + " missing @Command annotation");
                return;
            }

            // Create command instance
            Constructor<? extends AbstractCommand> constructor = commandClass.getConstructor(CelestialDungeons.class);
            AbstractCommand commandInstance = constructor.newInstance(plugin);

            // Get Bukkit command
            org.bukkit.command.Command bukkitCommand = plugin.getCommand(cmdAnnotation.name());

            if (bukkitCommand instanceof PluginCommand) {
                PluginCommand pluginCommand = (PluginCommand) bukkitCommand;
                pluginCommand.setExecutor(commandInstance);
                pluginCommand.setTabCompleter(commandInstance);

                // Set aliases if provided
                if (cmdAnnotation.aliases().length > 0) {
                    List<String> aliases = new ArrayList<>();
                    for (String alias : cmdAnnotation.aliases()) {
                        aliases.add(alias);
                    }
                    pluginCommand.setAliases(aliases);
                }

                registeredCommands.add(commandInstance);
                Logger.success("Registered command: " + cmdAnnotation.name());
            } else {
                Logger.error("Could not register command: " + cmdAnnotation.name() + " (not found in plugin.yml)");
            }

        } catch (Exception e) {
            Logger.error("Failed to register command: " + commandClass.getSimpleName());
            e.printStackTrace();
        }
    }

    /**
     * Register multiple command classes
     */
    public void registerCommands(Class<? extends AbstractCommand>... commandClasses) {
        for (Class<? extends AbstractCommand> commandClass : commandClasses) {
            registerCommand(commandClass);
        }
    }

    /**
     * Get all registered commands
     */
    public List<AbstractCommand> getRegisteredCommands() {
        return new ArrayList<>(registeredCommands);
    }

    /**
     * Unregister all commands
     */
    public void unregisterAll() {
        try {
            Field commandMapField = plugin.getServer().getClass().getDeclaredField("commandMap");
            commandMapField.setAccessible(true);
            CommandMap commandMap = (CommandMap) commandMapField.get(plugin.getServer());

            for (AbstractCommand command : registeredCommands) {
                Command cmdAnnotation = command.getClass().getAnnotation(Command.class);
                if (cmdAnnotation != null) {
                    org.bukkit.command.Command bukkitCommand = commandMap.getCommand(cmdAnnotation.name());
                    if (bukkitCommand != null) {
                        bukkitCommand.unregister(commandMap);
                    }
                }
            }

            registeredCommands.clear();
            Logger.info("Unregistered all commands");

        } catch (Exception e) {
            Logger.error("Failed to unregister commands");
            e.printStackTrace();
        }
    }
}
