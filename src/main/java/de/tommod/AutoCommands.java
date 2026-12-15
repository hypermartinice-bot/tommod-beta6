package de.tommod;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Befehl-Knopf: nur für den Spieler MrTom787, läuft nur in seinem eigenen Spiel. */
final class AutoCommands {
    static final int SLOTS = 5;
    private static final String OWNER = "MrTom787";
    private static final long PAUSE_MILLIS = 10_000;

    private static final CommandRule[] rules = new CommandRule[SLOTS];
    private static final long[] lastRun = new long[SLOTS];

    static {
        Arrays.fill(rules, CommandRule.EMPTY);
    }

    private AutoCommands() {
    }

    static boolean allowed(Minecraft client) {
        return client.getUser().getName().equalsIgnoreCase(OWNER);
    }

    static CommandRule rule(int slot) {
        return rules[slot];
    }

    static void set(int slot, CommandRule rule) {
        rules[slot] = rule;
        save();
    }

    static void onServerMessage(Minecraft client, String raw) {
        if (!allowed(client) || client.player == null || !Server.onHugoSmp(client)) {
            return;
        }
        String original = ChatFormatting.stripFormatting(raw).strip();
        String normalized = SpawnerMacro.normalize(original);
        ChatStore.Parsed pm = ChatStore.parse(normalized, original);
        long now = System.currentTimeMillis();
        for (int i = 0; i < SLOTS; i++) {
            // Pause pro Preset, damit nichts gespammt wird.
            if (rules[i].matches(normalized, pm) && now - lastRun[i] >= PAUSE_MILLIS) {
                lastRun[i] = now;
                run(client, i, rules[i].action().strip());
                return; // höchstens ein Preset pro Nachricht
            }
        }
    }

    private static void run(Minecraft client, int slot, String action) {
        client.execute(() -> {
            if (client.player == null) {
                return;
            }
            if (action.startsWith("/")) {
                client.player.connection.sendCommand(action.substring(1));
            } else {
                client.player.connection.sendChat(action);
            }
            client.player.displayClientMessage(
                    Component.literal("§9[TomMod] §7Befehl " + (slot + 1) + " ausgeführt: §f" + action), false);
        });
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("tommod-befehle.txt");
    }

    static void load() {
        try {
            for (String line : Files.readAllLines(file(), StandardCharsets.UTF_8)) {
                String[] parts = line.split("\t", -1);
                if (parts.length == 4 && parts[0].matches("[0-4]")) {
                    rules[Integer.parseInt(parts[0])] =
                            new CommandRule(Boolean.parseBoolean(parts[1]), parts[2], parts[3]);
                }
            }
        } catch (IOException ignored) {
            // noch nichts gespeichert
        }
    }

    private static void save() {
        List<String> lines = new ArrayList<>();
        for (int i = 0; i < SLOTS; i++) {
            lines.add(i + "\t" + rules[i].enabled() + "\t" + rules[i].trigger().replace("\t", " ")
                    + "\t" + rules[i].action().replace("\t", " "));
        }
        try {
            Files.write(file(), lines, StandardCharsets.UTF_8);
        } catch (IOException ignored) {
            // gilt dann nur bis zum Neustart
        }
    }
}
