package es.celestial.celestialdungeons.commands;

import es.celestial.celestialdungeons.commands.annotations.*;

import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.ArrayList;
import java.util.List;

/**
 * Wrapper for a command method with metadata
 */
public class CommandMethod {

    private final Method method;
    private final Object instance;
    private final String name;
    private final String[] aliases;
    private final String description;
    private final String permission;
    private final String usage;
    private final boolean playerOnly;
    private final boolean consoleOnly;
    private final List<ArgumentInfo> arguments;

    public CommandMethod(Method method, Object instance) {
        this.method = method;
        this.instance = instance;

        // Get subcommand info
        SubCommand subCmd = method.getAnnotation(SubCommand.class);
        if (subCmd != null) {
            this.name = subCmd.name();
            this.aliases = subCmd.aliases();
            this.description = subCmd.description();
            this.permission = subCmd.permission();
        } else {
            this.name = "";
            this.aliases = new String[0];
            this.description = "";
            this.permission = "";
        }

        // Get usage
        CommandUsage usageAnnotation = method.getAnnotation(CommandUsage.class);
        this.usage = usageAnnotation != null ? usageAnnotation.value() : "";

        // Get sender restrictions
        this.playerOnly = method.isAnnotationPresent(PlayerSender.class);
        this.consoleOnly = method.isAnnotationPresent(ConsoleSender.class);

        // Parse arguments
        this.arguments = parseArguments(method);
    }

    private List<ArgumentInfo> parseArguments(Method method) {
        List<ArgumentInfo> args = new ArrayList<>();
        Parameter[] parameters = method.getParameters();

        // Skip first parameter if it's CommandSender
        int start = 0;
        if (parameters.length > 0 &&
            parameters[0].getType().getName().contains("CommandSender")) {
            start = 1;
        }

        for (int i = start; i < parameters.length; i++) {
            Parameter param = parameters[i];
            Arg argAnnotation = param.getAnnotation(Arg.class);

            String argName = argAnnotation != null ? argAnnotation.name() : "arg" + i;
            boolean optional = argAnnotation != null && argAnnotation.optional();

            Object defaultValue = getDefaultValue(param);

            args.add(new ArgumentInfo(argName, param.getType(), optional, defaultValue));
        }

        return args;
    }

    private Object getDefaultValue(Parameter param) {
        for (Annotation annotation : param.getAnnotations()) {
            if (annotation instanceof DefaultString) {
                return ((DefaultString) annotation).value();
            } else if (annotation instanceof DefaultInteger) {
                return ((DefaultInteger) annotation).value();
            } else if (annotation instanceof DefaultDouble) {
                return ((DefaultDouble) annotation).value();
            } else if (annotation instanceof DefaultFloat) {
                return ((DefaultFloat) annotation).value();
            } else if (annotation instanceof DefaultLong) {
                return ((DefaultLong) annotation).value();
            } else if (annotation instanceof DefaultCharacter) {
                return ((DefaultCharacter) annotation).value();
            }
        }
        return null;
    }

    public Method getMethod() {
        return method;
    }

    public Object getInstance() {
        return instance;
    }

    public String getName() {
        return name;
    }

    public String[] getAliases() {
        return aliases;
    }

    public String getDescription() {
        return description;
    }

    public String getPermission() {
        return permission;
    }

    public String getUsage() {
        return usage;
    }

    public boolean isPlayerOnly() {
        return playerOnly;
    }

    public boolean isConsoleOnly() {
        return consoleOnly;
    }

    public List<ArgumentInfo> getArguments() {
        return arguments;
    }

    /**
     * Information about a command argument
     */
    public static class ArgumentInfo {
        private final String name;
        private final Class<?> type;
        private final boolean optional;
        private final Object defaultValue;

        public ArgumentInfo(String name, Class<?> type, boolean optional, Object defaultValue) {
            this.name = name;
            this.type = type;
            this.optional = optional;
            this.defaultValue = defaultValue;
        }

        public String getName() {
            return name;
        }

        public Class<?> getType() {
            return type;
        }

        public boolean isOptional() {
            return optional;
        }

        public Object getDefaultValue() {
            return defaultValue;
        }
    }
}
