package es.celestial.celestialdungeons.commands.annotations;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Annotation to mark a method as a subcommand
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface SubCommand {

    /**
     * Subcommand name
     */
    String name();

    /**
     * Subcommand aliases
     */
    String[] aliases() default {};

    /**
     * Subcommand description
     */
    String description() default "";

    /**
     * Permission required to execute the subcommand
     */
    String permission() default "";
}
