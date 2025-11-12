package es.celestial.celestialdungeons.commands.annotations;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Annotation to mark a class as a command
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface Command {

    /**
     * Command name
     */
    String name();

    /**
     * Command aliases
     */
    String[] aliases() default {};

    /**
     * Command description
     */
    String description() default "";

    /**
     * Permission required to execute the command
     */
    String permission() default "";

    /**
     * Whether the command can be executed from console
     */
    boolean allowConsole() default true;
}
