package es.celestial.celestialdungeons.util;

import es.celestial.celestialdungeons.CelestialDungeons;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Message utility for CelestialDungeons
 * Handles message loading, formatting, and sending
 */
public class MessageUtil {

    private static FileConfiguration messagesConfig;
    private static final Map<String, String> MESSAGE_CACHE = new HashMap<>();

    /**
     * Load messages from messages.yml
     */
    public static void load() {
        CelestialDungeons plugin = CelestialDungeons.getInstance();
        File messagesFile = new File(plugin.getDataFolder(), "messages.yml");

        if (!messagesFile.exists()) {
            plugin.saveResource("messages.yml", false);
        }

        messagesConfig = YamlConfiguration.loadConfiguration(messagesFile);
        MESSAGE_CACHE.clear();

        Logger.debug("Messages loaded from messages.yml");
    }

    /**
     * Reload messages
     */
    public static void reload() {
        load();
        Logger.debug("Messages reloaded");
    }

    /**
     * Get a message from messages.yml
     *
     * @param path Message path (e.g., "zones.join-success")
     * @return Formatted message
     */
    public static String getMessage(String path) {
        if (MESSAGE_CACHE.containsKey(path)) {
            return MESSAGE_CACHE.get(path);
        }

        if (messagesConfig == null) {
            load();
        }

        String message = messagesConfig.getString(path, "§cMessage not found: " + path);
        message = colorize(message);
        MESSAGE_CACHE.put(path, message);

        return message;
    }

    /**
     * Get a message with placeholders replaced
     *
     * @param path Message path
     * @param placeholders Placeholder replacements (key-value pairs)
     * @return Formatted message with placeholders replaced
     */
    public static String getMessage(String path, Map<String, String> placeholders) {
        String message = getMessage(path);

        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            message = message.replace("{" + entry.getKey() + "}", entry.getValue());
        }

        return message;
    }

    /**
     * Get a message with a single placeholder
     */
    public static String getMessage(String path, String placeholder, String value) {
        Map<String, String> placeholders = new HashMap<>();
        placeholders.put(placeholder, value);
        return getMessage(path, placeholders);
    }

    /**
     * Get a list of messages
     */
    public static List<String> getMessageList(String path) {
        if (messagesConfig == null) {
            load();
        }

        return messagesConfig.getStringList(path).stream()
                .map(MessageUtil::colorize)
                .collect(Collectors.toList());
    }

    /**
     * Send a message to a player
     */
    public static void send(Player player, String path) {
        player.sendMessage(getPrefix() + getMessage(path));
    }

    /**
     * Send a message to a player with placeholders
     */
    public static void send(Player player, String path, Map<String, String> placeholders) {
        player.sendMessage(getPrefix() + getMessage(path, placeholders));
    }

    /**
     * Send a message to a command sender
     */
    public static void send(CommandSender sender, String path) {
        sender.sendMessage(getPrefix() + getMessage(path));
    }

    /**
     * Send a message to a command sender with placeholders
     */
    public static void send(CommandSender sender, String path, Map<String, String> placeholders) {
        sender.sendMessage(getPrefix() + getMessage(path, placeholders));
    }

    /**
     * Send a message to a player with a single placeholder
     */
    public static void send(Player player, String path, String placeholder, String value) {
        Map<String, String> placeholders = new HashMap<>();
        placeholders.put(placeholder, value);
        send(player, path, placeholders);
    }

    /**
     * Send a message to a command sender with a single placeholder
     */
    public static void send(CommandSender sender, String path, String placeholder, String value) {
        Map<String, String> placeholders = new HashMap<>();
        placeholders.put(placeholder, value);
        send(sender, path, placeholders);
    }

    /**
     * Send a raw message (without prefix)
     */
    public static void sendRaw(CommandSender sender, String message) {
        sender.sendMessage(colorize(message));
    }

    /**
     * Send multiple messages
     */
    public static void sendList(CommandSender sender, List<String> messages) {
        messages.forEach(message -> sendRaw(sender, message));
    }

    /**
     * Get the message prefix
     */
    public static String getPrefix() {
        return getMessage("prefix") + " ";
    }

    /**
     * Colorize a message (translate color codes)
     */
    public static String colorize(String message) {
        if (message == null) {
            return "";
        }
        return ChatColor.translateAlternateColorCodes('&', message);
    }

    /**
     * Strip color codes from a message
     */
    public static String stripColor(String message) {
        if (message == null) {
            return "";
        }
        return ChatColor.stripColor(colorize(message));
    }

    /**
     * Format a number with commas
     */
    public static String formatNumber(double number) {
        return String.format("%,.2f", number);
    }

    /**
     * Format a time duration (seconds to human-readable)
     */
    public static String formatDuration(long seconds) {
        if (seconds < 60) {
            return seconds + "s";
        } else if (seconds < 3600) {
            long minutes = seconds / 60;
            long secs = seconds % 60;
            return minutes + "m " + secs + "s";
        } else {
            long hours = seconds / 3600;
            long minutes = (seconds % 3600) / 60;
            return hours + "h " + minutes + "m";
        }
    }

    /**
     * Center a message for chat
     */
    public static String center(String message) {
        final int CENTER_PX = 154;
        int messagePxSize = 0;
        boolean previousCode = false;
        boolean isBold = false;

        for (char c : message.toCharArray()) {
            if (c == '§') {
                previousCode = true;
            } else if (previousCode) {
                previousCode = false;
                isBold = c == 'l' || c == 'L';
            } else {
                DefaultFontInfo dFI = DefaultFontInfo.getDefaultFontInfo(c);
                messagePxSize += isBold ? dFI.getBoldLength() : dFI.getLength();
                messagePxSize++;
            }
        }

        int halvedMessageSize = messagePxSize / 2;
        int toCompensate = CENTER_PX - halvedMessageSize;
        int spaceLength = DefaultFontInfo.SPACE.getLength() + 1;
        int compensated = 0;

        StringBuilder sb = new StringBuilder();
        while (compensated < toCompensate) {
            sb.append(" ");
            compensated += spaceLength;
        }

        return sb.toString() + message;
    }

    /**
     * Font info for centering
     */
    private enum DefaultFontInfo {
        A('A', 5), B('B', 5), C('C', 5), D('D', 5), E('E', 5), F('F', 5),
        G('G', 5), H('H', 5), I('I', 3), J('J', 5), K('K', 5), L('L', 5),
        M('M', 5), N('N', 5), O('O', 5), P('P', 5), Q('Q', 5), R('R', 5),
        S('S', 5), T('T', 5), U('U', 5), V('V', 5), W('W', 5), X('X', 5),
        Y('Y', 5), Z('Z', 5),
        NUM_1('1', 5), NUM_2('2', 5), NUM_3('3', 5), NUM_4('4', 5),
        NUM_5('5', 5), NUM_6('6', 5), NUM_7('7', 5), NUM_8('8', 5),
        NUM_9('9', 5), NUM_0('0', 5),
        SPACE(' ', 3), EXCLAMATION_POINT('!', 1), AT_SYMBOL('@', 6),
        POUND('#', 5), DOLLAR('$', 5), PERCENT('%', 5), UP_ARROW('^', 5),
        AMPERSAND('&', 5), ASTERISK('*', 5), LEFT_PARENTHESIS('(', 4),
        RIGHT_PERENTHESIS(')', 4), MINUS('-', 5), UNDERSCORE('_', 5),
        PLUS_SIGN('+', 5), EQUALS_SIGN('=', 5), LEFT_CURL_BRACE('{', 4),
        RIGHT_CURL_BRACE('}', 4), LEFT_BRACKET('[', 3), RIGHT_BRACKET(']', 3),
        COLON(':', 1), SEMI_COLON(';', 1), DOUBLE_QUOTE('"', 3), SINGLE_QUOTE('\'', 1),
        LEFT_ARROW('<', 4), RIGHT_ARROW('>', 4), QUESTION_MARK('?', 5),
        SLASH('/', 5), BACK_SLASH('\\', 5), LINE('|', 1), TILDE('~', 5),
        TICK('`', 2), PERIOD('.', 1), COMMA(',', 1),
        DEFAULT('a', 4);

        private final char character;
        private final int length;

        DefaultFontInfo(char character, int length) {
            this.character = character;
            this.length = length;
        }

        public char getCharacter() {
            return character;
        }

        public int getLength() {
            return length;
        }

        public int getBoldLength() {
            return (this == SPACE) ? getLength() : getLength() + 1;
        }

        public static DefaultFontInfo getDefaultFontInfo(char c) {
            for (DefaultFontInfo dFI : DefaultFontInfo.values()) {
                if (dFI.getCharacter() == c) {
                    return dFI;
                }
            }
            return DEFAULT;
        }
    }
}
