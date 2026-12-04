package fr.skynex.magiccarpet.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

public class ColorUtils {

    /**
     * Parses a text string into an Adventure Component.
     * Supports both MiniMessage tags (<red>, <gradient:#...:#...>, etc.)
     * and legacy ampersand color codes (&a, &l, etc.).
     */
    public static Component parse(String text) {
        if (text == null || text.isEmpty()) {
            return Component.empty();
        }
        if (text.contains("<") && text.contains(">")) {
            try {
                return MiniMessage.miniMessage().deserialize(text);
            } catch (Exception ignored) {
                return LegacyComponentSerializer.legacyAmpersand().deserialize(text);
            }
        }
        return LegacyComponentSerializer.legacyAmpersand().deserialize(text);
    }

    /**
     * Serializes text to legacy section sign (§) string for standard Bukkit APIs.
     */
    public static String toLegacy(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        return LegacyComponentSerializer.legacySection().serialize(parse(text));
    }
}
