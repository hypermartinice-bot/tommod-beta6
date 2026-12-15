package de.tommod;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;

/** Fängt private Nachrichten auf HugoSMP ab und speichert sie. */
final class ChatLog {
    static final ChatStore STORE = new ChatStore();

    private ChatLog() {
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("tommod-chat.txt");
    }

    static void load() {
        try {
            List<String> lines = Files.readAllLines(file(), StandardCharsets.UTF_8);
            STORE.load(lines);
            List<String> kept = STORE.lines();
            if (lines.size() > kept.size() + 200) {
                Files.write(file(), kept, StandardCharsets.UTF_8);
            }
        } catch (IOException ignored) {
            // noch nichts gespeichert
        }
    }

    /** @return true, wenn es eine private Nachricht war */
    static boolean onServerMessage(Minecraft client, String raw) {
        if (!Server.onHugoSmp(client)) {
            return false;
        }
        String original = ChatFormatting.stripFormatting(raw).strip();
        ChatStore.Parsed parsed = ChatStore.parse(SpawnerMacro.normalize(original), original);
        if (parsed == null) {
            return false;
        }
        ChatStore.Chat chat = STORE.add(parsed.partner(), System.currentTimeMillis(), parsed.own(), parsed.text());
        if (!parsed.own()) {
            chat.unread++;
        }
        append(ChatStore.line(chat.name, chat.last()));
        return true;
    }

    static void hide(ChatStore.Chat chat) {
        chat.hidden = true;
        chat.unread = 0;
        append(ChatStore.hideLine(chat.name));
    }

    private static void append(String line) {
        try {
            Files.write(file(), List.of(line), StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException ignored) {
            // bleibt dann nur bis zum Neustart sichtbar
        }
    }
}
