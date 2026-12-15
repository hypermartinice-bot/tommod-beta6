package de.tommod;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.fabricmc.loader.api.FabricLoader;

/** Wer ein Totem hält, streckt den Arm hoch (nur Anzeige bei dir). */
public final class TotemHold {
    /** Merkt am Zeichen-Zustand eines Wesens, welche Arme ein Totem halten. */
    public static final RenderStateDataKey<Boolean> RIGHT = RenderStateDataKey.create(() -> "tommod totem right");
    public static final RenderStateDataKey<Boolean> LEFT = RenderStateDataKey.create(() -> "tommod totem left");

    private static boolean enabled;

    private TotemHold() {
    }

    public static boolean isEnabled() {
        return enabled;
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("tommod-totemhold.txt");
    }

    static void load() {
        try {
            enabled = Boolean.parseBoolean(Files.readString(file()).trim());
        } catch (IOException ignored) {
            // bleibt aus
        }
    }

    static void toggle() {
        enabled = !enabled;
        try {
            Files.writeString(file(), Boolean.toString(enabled));
        } catch (IOException ignored) {
            // gilt dann nur bis zum Neustart
        }
    }
}
