package net.celestialmc.dungeons.util;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** MiniMessage / string helpers shared by the whole plugin. */
public final class Text {

    private static final MiniMessage MM = MiniMessage.miniMessage();
    private static final Pattern DURATION_PART = Pattern.compile("(\\d+)([dhms])");

    private Text() {
    }

    public static Component mm(String miniMessage) {
        if (miniMessage == null || miniMessage.isEmpty()) return Component.empty();
        return MM.deserialize(miniMessage);
    }

    /** Same as {@link #mm(String)} but without the default italic style items apply to names and lore. */
    public static Component item(String miniMessage) {
        return mm(miniMessage).decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    public static String plain(String miniMessage) {
        return PlainTextComponentSerializer.plainText().serialize(mm(miniMessage));
    }

    /** Escapes user-controlled text before it is inserted into a MiniMessage string. */
    public static String escape(String text) {
        return MM.escapeTags(text);
    }

    /** Replaces {@code {key}} tokens: {@code replace("Hi {player}", "player", "Steve")}. */
    public static String replace(String text, String... keyValues) {
        if (text == null) return "";
        for (int i = 0; i + 1 < keyValues.length; i += 2) {
            text = text.replace("{" + keyValues[i] + "}", keyValues[i + 1] == null ? "" : keyValues[i + 1]);
        }
        return text;
    }

    /** 3725000 -> "1h 2m 5s". Only the two most significant units are shown. */
    public static String duration(long millis) {
        long seconds = Math.max(0, millis / 1000);
        long days = seconds / 86400, hours = (seconds % 86400) / 3600, minutes = (seconds % 3600) / 60, secs = seconds % 60;
        if (days > 0) return days + "d " + hours + "h";
        if (hours > 0) return hours + "h " + minutes + "m";
        if (minutes > 0) return minutes + "m " + secs + "s";
        return secs + "s";
    }

    /**
     * Parses "90" (seconds), "30m", "1h30m", "2d"...
     *
     * @return milliseconds, or -1 if invalid
     */
    public static long parseDuration(String input) {
        if (input == null || input.isBlank()) return -1;
        String text = input.toLowerCase(Locale.ROOT).trim();
        try {
            long seconds = Long.parseLong(text);
            return seconds > 0 ? seconds * 1000L : -1;
        } catch (NumberFormatException ignored) {
            // unit syntax below
        }
        Matcher matcher = DURATION_PART.matcher(text);
        long total = 0;
        int consumed = 0;
        while (matcher.find()) {
            if (matcher.start() != consumed) return -1;
            consumed = matcher.end();
            long amount;
            try {
                amount = Long.parseLong(matcher.group(1));
            } catch (NumberFormatException e) {
                return -1;
            }
            total += amount * switch (matcher.group(2).charAt(0)) {
                case 'd' -> 86_400_000L;
                case 'h' -> 3_600_000L;
                case 'm' -> 60_000L;
                default -> 1000L;
            };
        }
        return consumed == text.length() && total > 0 ? total : -1;
    }

    /** Plays a sound described as "namespaced.key,volume,pitch" (volume and pitch optional). Empty = no sound. */
    public static void sound(Player player, String spec) {
        if (spec == null || spec.isBlank() || spec.equalsIgnoreCase("none")) return;
        String[] parts = spec.split(",");
        try {
            float volume = parts.length > 1 ? Float.parseFloat(parts[1].trim()) : 1f;
            float pitch = parts.length > 2 ? Float.parseFloat(parts[2].trim()) : 1f;
            @SuppressWarnings("PatternValidation")
            Key key = Key.key(parts[0].trim().toLowerCase(Locale.ROOT));
            player.playSound(Sound.sound(key, Sound.Source.PLAYER, volume, pitch));
        } catch (RuntimeException ignored) {
            // invalid key or number in config: silently skip the sound
        }
    }

    /** Text progress bar used by placeholders. */
    public static String bar(double progress, int length, String filled, String empty, String symbol) {
        int done = (int) Math.round(Math.max(0, Math.min(1, progress)) * length);
        return filled + symbol.repeat(done) + empty + symbol.repeat(length - done);
    }
}
