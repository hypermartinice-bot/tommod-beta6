package de.tommod;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Ein Preset: wenn diese Nachricht kommt, dann das tun. */
record CommandRule(boolean enabled, String trigger, String action) {
    static final CommandRule EMPTY = new CommandRule(false, "", "");

    // "[Nachricht] peter -> Du" oder mit Text: "peter -> Du: komm"
    private static final Pattern PRIVATE = Pattern.compile(
            "^(?:\\[nachricht\\] )?([.*]?[a-z0-9_]{1,16}) ?(?:->|→) ?du(?: ?: ?(.*))?$");

    boolean usable() {
        return trigger.strip().length() >= 3 && !action.strip().isEmpty();
    }

    /**
     * @param normalized Server-Nachricht, klein geschrieben und ohne Farben
     * @param pm         die Nachricht als private Nachricht, sonst null
     */
    boolean matches(String normalized, ChatStore.Parsed pm) {
        // Auf eigene gesendete Nachrichten wird nie reagiert, sonst gäbe es Schleifen.
        if (!enabled || !usable() || (pm != null && pm.own())) {
            return false;
        }
        String wanted = trigger.strip().toLowerCase(Locale.ROOT);
        Matcher match = PRIVATE.matcher(wanted);
        if (match.matches()) {
            return pm != null && pm.partner().equalsIgnoreCase(match.group(1))
                    && (match.group(2) == null || pm.text().toLowerCase(Locale.ROOT).contains(match.group(2)));
        }
        // Sonst muss die Zeile so anfangen; im öffentlichen Chat steht vorne immer der Name.
        return normalized.startsWith(wanted);
    }
}
