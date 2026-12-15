package de.tommod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Private Nachrichten, nach Gesprächspartner sortiert. */
final class ChatStore {
    static final int LIMIT = 500;
    static final Pattern NAME = Pattern.compile("[.*]?[A-Za-z0-9_]{1,16}");

    record Parsed(String partner, boolean own, String text) {
    }

    record Msg(long time, boolean own, String text) {
    }

    static final class Chat {
        final String name;
        final List<Msg> messages = new ArrayList<>();
        boolean hidden;
        int unread;

        Chat(String name) {
            this.name = name;
        }

        Msg last() {
            return messages.isEmpty() ? null : messages.get(messages.size() - 1);
        }
    }

    // Am Anfang verankert, damit normale Chat-Zeilen nichts vortäuschen können.
    private static final Pattern OUT = Pattern.compile(
            "^\\[nachricht\\] du (?:->|→) (?:[^:]*? )?([.*]?[a-z0-9_]{1,16}): (.*)$");
    private static final Pattern IN = Pattern.compile(
            "^\\[nachricht\\] (?:[^:]*? )?([.*]?[a-z0-9_]{1,16}) (?:->|→) du: (.*)$");

    private final Map<String, Chat> chats = new LinkedHashMap<>();

    /**
     * @param normalized klein geschrieben, gleich lang wie original
     * @return null, wenn es keine private Nachricht ist
     */
    static Parsed parse(String normalized, String original) {
        Matcher match = OUT.matcher(normalized);
        boolean own = match.matches();
        if (!own) {
            match = IN.matcher(normalized);
            if (!match.matches()) {
                return null;
            }
        }
        return new Parsed(original.substring(match.start(1), match.end(1)), own,
                original.substring(match.start(2), match.end(2)));
    }

    Chat chat(String name) {
        return chats.computeIfAbsent(name.toLowerCase(Locale.ROOT), key -> new Chat(name));
    }

    Chat add(String partner, long time, boolean own, String text) {
        Chat chat = chat(partner);
        chat.messages.add(new Msg(time, own, text));
        if (chat.messages.size() > LIMIT) {
            chat.messages.remove(0);
        }
        chat.hidden = false;
        return chat;
    }

    /** Chats mit Nachrichten, neueste zuerst. */
    List<Chat> list(String search) {
        String wanted = search.trim().toLowerCase(Locale.ROOT);
        return chats.values().stream()
                .filter(chat -> !chat.hidden && chat.last() != null)
                .filter(chat -> chat.name.toLowerCase(Locale.ROOT).contains(wanted))
                .sorted(Comparator.comparingLong((Chat chat) -> chat.last().time()).reversed())
                .toList();
    }

    int unread() {
        return chats.values().stream().mapToInt(chat -> chat.unread).sum();
    }

    static String line(String partner, Msg msg) {
        return partner + "\t" + msg.time() + "\t" + (msg.own() ? "out" : "in") + "\t"
                + msg.text().replace("\n", " ").replace("\r", " ");
    }

    static String hideLine(String partner) {
        return partner + "\t0\thide\t";
    }

    void load(List<String> lines) {
        for (String line : lines) {
            String[] parts = line.split("\t", 4);
            if (parts.length < 4) {
                continue;
            }
            if (parts[2].equals("hide")) {
                chat(parts[0]).hidden = true;
                continue;
            }
            try {
                add(parts[0], Long.parseLong(parts[1]), parts[2].equals("out"), parts[3]);
            } catch (NumberFormatException ignored) {
                // kaputte Zeile
            }
        }
    }

    /** Alles neu als Zeilen, um die Datei klein zu halten. */
    List<String> lines() {
        List<String> result = new ArrayList<>();
        for (Chat chat : chats.values()) {
            for (Msg msg : chat.messages) {
                result.add(line(chat.name, msg));
            }
            if (chat.hidden) {
                result.add(hideLine(chat.name));
            }
        }
        return result;
    }
}
