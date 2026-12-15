package de.tommod;

import java.util.Locale;

/**
 * Welche Items gesperrt sind. Zwei Arten von Schlüsseln:
 * "star:schaufel" (HugoSMP-Item, egal wo) und "minecraft:diamond_sword|name".
 */
final class AntiDropRules {
    private AntiDropRules() {
    }

    static String clean(String name) {
        return name.toLowerCase(Locale.ROOT).replaceAll("[-_\\s]+", " ").trim();
    }

    static String key(String itemId, String normalizedName) {
        return itemId + "|" + clean(normalizedName);
    }

    static boolean matches(String key, String itemId, String normalizedName) {
        if (key.startsWith("star:")) {
            String wanted = clean("star " + key.substring(5));
            // Ganzes Wort, damit "Star Axt" nicht auch "Star Axtkopf" trifft.
            return (" " + clean(normalizedName) + " ").contains(" " + wanted + " ");
        }
        return key.equals(key(itemId, normalizedName));
    }
}
