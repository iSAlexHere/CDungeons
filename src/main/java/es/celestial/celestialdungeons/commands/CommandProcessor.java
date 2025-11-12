package es.celestial.celestialdungeons.commands;

import es.celestial.celestialdungeons.commands.annotations.*;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.*;

/**
 * Processes command annotations and handles command execution
 */
public class CommandProcessor {

    private static final Map<Class<?>, Map<String, CommandMethod>> commandCache = new HashMap<>();
    private static final Map<Class<?>, CommandMethod> baseCommandCache = new HashMap<>();

    /**
     * Process a command execution
     */
    public static boolean processCommand(AbstractCommand commandInstance, CommandSender sender,
                                        org.bukkit.command.Command command, String label, String[] args) {

        Class<?> commandClass = commandInstance.getClass();

        // Get command annotation
        Command cmdAnnotation = commandClass.getAnnotation(Command.class);
        if (cmdAnnotation == null) {
            return false;
        }

        // Check sender type restrictions
        if (commandClass.isAnnotationPresent(PlayerSender.class) && !(sender instanceof Player)) {
            sender.sendMessage("§cThis command can only be executed by players.");
            return true;
        }

        if (commandClass.isAnnotationPresent(ConsoleSender.class) && !(sender instanceof ConsoleCommandSender)) {
            sender.sendMessage("§cThis command can only be executed from console.");
            return true;
        }

        // Check permission
        String permission = cmdAnnotation.permission();
        if (!permission.isEmpty() && !sender.hasPermission(permission)) {
            sender.sendMessage("§cYou don't have permission to use this command.");
            return true;
        }

        // Cache command methods if not already cached
        if (!commandCache.containsKey(commandClass)) {
            cacheCommandMethods(commandClass, commandInstance);
        }

        // If no arguments, try to execute base command
        if (args.length == 0) {
            CommandMethod baseMethod = baseCommandCache.get(commandClass);
            if (baseMethod != null) {
                return executeMethod(baseMethod, sender, args);
            }
            // No base command, show help
            showHelp(commandInstance, sender, cmdAnnotation);
            return true;
        }

        // Try to find matching subcommand
        String subCommandName = args[0].toLowerCase();
        Map<String, CommandMethod> subCommands = commandCache.get(commandClass);

        CommandMethod method = subCommands.get(subCommandName);
        if (method != null) {
            // Check sender restrictions
            if (method.isPlayerOnly() && !(sender instanceof Player)) {
                sender.sendMessage("§cThis command can only be executed by players.");
                return true;
            }

            if (method.isConsoleOnly() && !(sender instanceof ConsoleCommandSender)) {
                sender.sendMessage("§cThis command can only be executed from console.");
                return true;
            }

            // Check permission
            if (!method.getPermission().isEmpty() && !sender.hasPermission(method.getPermission())) {
                sender.sendMessage("§cYou don't have permission to use this command.");
                return true;
            }

            // Remove subcommand name from args
            String[] methodArgs = Arrays.copyOfRange(args, 1, args.length);
            return executeMethod(method, sender, methodArgs);
        }

        // No matching subcommand found
        sender.sendMessage("§cUnknown subcommand: " + subCommandName);
        showHelp(commandInstance, sender, cmdAnnotation);
        return true;
    }

    /**
     * Process tab completion
     */
    public static List<String> processTabComplete(AbstractCommand commandInstance, CommandSender sender,
                                                  org.bukkit.command.Command command, String alias, String[] args) {

        List<String> completions = new ArrayList<>();
        Class<?> commandClass = commandInstance.getClass();

        if (!commandCache.containsKey(commandClass)) {
            cacheCommandMethods(commandClass, commandInstance);
        }

        // If first argument, suggest subcommands
        if (args.length == 1) {
            String partial = args[0].toLowerCase();
            Map<String, CommandMethod> subCommands = commandCache.get(commandClass);

            for (Map.Entry<String, CommandMethod> entry : subCommands.entrySet()) {
                String subCmdName = entry.getKey();
                CommandMethod method = entry.getValue();

                // Check permission
                if (!method.getPermission().isEmpty() && !sender.hasPermission(method.getPermission())) {
                    continue;
                }

                if (subCmdName.startsWith(partial)) {
                    completions.add(subCmdName);
                }
            }
        }

        return completions;
    }

    /**
     * Cache all command methods for a command class
     */
    private static void cacheCommandMethods(Class<?> commandClass, Object instance) {
        Map<String, CommandMethod> subCommands = new HashMap<>();

        for (Method method : commandClass.getDeclaredMethods()) {
            // Check for base command
            if (method.isAnnotationPresent(CommandBase.class)) {
                CommandMethod cmdMethod = new CommandMethod(method, instance);
                baseCommandCache.put(commandClass, cmdMethod);
                continue;
            }

            // Check for subcommand
            SubCommand subCmd = method.getAnnotation(SubCommand.class);
            if (subCmd != null) {
                CommandMethod cmdMethod = new CommandMethod(method, instance);

                // Add primary name
                subCommands.put(subCmd.name().toLowerCase(), cmdMethod);

                // Add aliases
                for (String alias : subCmd.aliases()) {
                    subCommands.put(alias.toLowerCase(), cmdMethod);
                }
            }
        }

        commandCache.put(commandClass, subCommands);
    }

    /**
     * Execute a command method
     */
    private static boolean executeMethod(CommandMethod cmdMethod, CommandSender sender, String[] args) {
        try {
            Method method = cmdMethod.getMethod();
            Object instance = cmdMethod.getInstance();

            // Prepare method parameters
            List<Object> params = new ArrayList<>();
            List<CommandMethod.ArgumentInfo> argInfos = cmdMethod.getArguments();

            // Add sender parameter if method expects it
            if (method.getParameterCount() > 0 &&
                method.getParameterTypes()[0].getName().contains("CommandSender")) {
                params.add(sender);
            }

            // Parse and add remaining arguments
            for (int i = 0; i < argInfos.size(); i++) {
                CommandMethod.ArgumentInfo argInfo = argInfos.get(i);

                // Check if argument was provided
                if (i >= args.length) {
                    if (argInfo.isOptional()) {
                        params.add(argInfo.getDefaultValue());
                        continue;
                    } else {
                        sender.sendMessage("§cUsage: " + cmdMethod.getUsage());
                        return true;
                    }
                }

                // Convert argument to correct type
                Object convertedValue = convertArgument(args[i], argInfo.getType());
                if (convertedValue == null) {
                    sender.sendMessage("§cInvalid argument: " + args[i]);
                    return true;
                }

                params.add(convertedValue);
            }

            // Invoke method
            method.setAccessible(true);
            method.invoke(instance, params.toArray());
            return true;

        } catch (IllegalAccessException | InvocationTargetException e) {
            sender.sendMessage("§cAn error occurred while executing the command.");
            e.printStackTrace();
            return true;
        }
    }

    /**
     * Convert string argument to target type
     */
    private static Object convertArgument(String arg, Class<?> targetType) {
        try {
            if (targetType == String.class) {
                return arg;
            } else if (targetType == int.class || targetType == Integer.class) {
                return Integer.parseInt(arg);
            } else if (targetType == double.class || targetType == Double.class) {
                return Double.parseDouble(arg);
            } else if (targetType == float.class || targetType == Float.class) {
                return Float.parseFloat(arg);
            } else if (targetType == long.class || targetType == Long.class) {
                return Long.parseLong(arg);
            } else if (targetType == boolean.class || targetType == Boolean.class) {
                return Boolean.parseBoolean(arg);
            } else if (targetType == Player.class) {
                return Bukkit.getPlayer(arg);
            }
        } catch (NumberFormatException e) {
            return null;
        }

        return null;
    }

    /**
     * Show help for a command
     */
    private static void showHelp(AbstractCommand commandInstance, CommandSender sender, Command cmdAnnotation) {
        sender.sendMessage("§7§m                                  ");
        sender.sendMessage("§6" + cmdAnnotation.name() + " §7- §e" + cmdAnnotation.description());
        sender.sendMessage("");

        Class<?> commandClass = commandInstance.getClass();
        Map<String, CommandMethod> subCommands = commandCache.get(commandClass);

        if (subCommands != null && !subCommands.isEmpty()) {
            Set<String> processedMethods = new HashSet<>();

            for (Map.Entry<String, CommandMethod> entry : subCommands.entrySet()) {
                CommandMethod method = entry.getValue();

                // Skip if we already showed this method (aliases)
                String methodId = method.getMethod().toString();
                if (processedMethods.contains(methodId)) {
                    continue;
                }
                processedMethods.add(methodId);

                // Check permission
                if (!method.getPermission().isEmpty() && !sender.hasPermission(method.getPermission())) {
                    continue;
                }

                String usage = method.getUsage().isEmpty() ?
                    "/" + cmdAnnotation.name() + " " + method.getName() :
                    method.getUsage();

                sender.sendMessage("§7- §6" + usage + " §7- §e" + method.getDescription());
            }
        }

        sender.sendMessage("§7§m                                  ");
    }
}
