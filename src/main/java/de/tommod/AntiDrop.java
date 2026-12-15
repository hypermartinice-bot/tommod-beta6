package de.tommod;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Drop Confirm (zweimal drücken) und Anti Drop (gesperrte Items). */
public final class AntiDrop {
    private static final long CONFIRM_MILLIS = 3000;
    private static final int RED = 0xFFE0303A;
    private static final int DARK = 0xFF3A0508;

    private static boolean confirm;
    private static boolean lock = true;
    /** Schlüssel -> Anzeige "itemId TAB Name". */
    private static final Map<String, String> locked = new LinkedHashMap<>();

    private static boolean keyRepeating;
    private static String pendingKey;
    private static int pendingSlot;
    private static long pendingUntil;

    private AntiDrop() {
    }

    static boolean confirmEnabled() {
        return confirm;
    }

    static boolean lockEnabled() {
        return lock;
    }

    static void toggleConfirm() {
        confirm = !confirm;
        pendingKey = null;
        save();
    }

    static void toggleLock() {
        lock = !lock;
        save();
    }

    static boolean has(String key) {
        return locked.containsKey(key);
    }

    static void toggle(String key, String itemId, String name) {
        if (locked.remove(key) == null) {
            locked.put(key, itemId + "\t" + name.replace("\t", " ").replace("\n", " "));
        }
        save();
    }

    static List<Map.Entry<String, String>> entries() {
        return new ArrayList<>(locked.entrySet());
    }

    static String id(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    static String name(ItemStack stack) {
        return SpawnerMacro.normalize(stack.getHoverName().getString());
    }

    static boolean matches(String key, ItemStack stack) {
        return !stack.isEmpty() && AntiDropRules.matches(key, id(stack), name(stack));
    }

    public static boolean isLocked(ItemStack stack) {
        if (!lock || locked.isEmpty() || stack.isEmpty()) {
            return false;
        }
        String id = id(stack);
        String name = name(stack);
        return locked.keySet().stream().anyMatch(key -> AntiDropRules.matches(key, id, name));
    }

    /** Merkt sich, ob die Drop-Taste nur gehalten wird (Tastenwiederholung). */
    public static void onKey(int action, KeyEvent event) {
        if (action != 0 && Minecraft.getInstance().options.keyDrop.matches(event)) {
            keyRepeating = action == 2;
        }
    }

    /**
     * @param slot Platz, damit die Bestätigung nur für dasselbe Item gilt
     * @return true, wenn jetzt nicht gedroppt werden darf
     */
    public static boolean blockDrop(ItemStack stack, int slot) {
        if (stack.isEmpty()) {
            return false;
        }
        if (isLocked(stack)) {
            message("§c§lGesperrt! §7Nur mit der Maus aus dem Inventar ziehen.");
            return true;
        }
        if (!confirm) {
            return false;
        }
        if (keyRepeating) {
            return true; // Taste gehalten zählt nicht als zweites Drücken
        }
        String key = AntiDropRules.key(id(stack), name(stack));
        long now = System.currentTimeMillis();
        if (key.equals(pendingKey) && slot == pendingSlot && now < pendingUntil) {
            pendingKey = null;
            return false;
        }
        pendingKey = key;
        pendingSlot = slot;
        pendingUntil = now + CONFIRM_MILLIS;
        message("§eNochmal drücken zum Droppen");
        return true;
    }

    private static void message(String text) {
        Minecraft client = Minecraft.getInstance();
        if (client.player != null) {
            client.player.displayClientMessage(Component.literal(text), true);
        }
    }

    /** Kleines rotes Vorhängeschloss oben links auf einem 16x16-Item. */
    public static void drawLock(GuiGraphics g, ItemStack stack, int x, int y) {
        if (!isLocked(stack)) {
            return;
        }
        // Bügel
        g.fill(x + 1, y, x + 6, y + 1, RED);
        g.fill(x + 1, y + 1, x + 2, y + 4, RED);
        g.fill(x + 5, y + 1, x + 6, y + 4, RED);
        // Schlosskörper mit Schlüsselloch
        g.fill(x, y + 3, x + 7, y + 9, RED);
        g.fill(x + 3, y + 5, x + 4, y + 7, DARK);
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("tommod-antidrop.txt");
    }

    static void load() {
        try {
            for (String line : Files.readAllLines(file(), StandardCharsets.UTF_8)) {
                if (line.startsWith("confirm=")) {
                    confirm = Boolean.parseBoolean(line.substring(8));
                } else if (line.startsWith("anti=")) {
                    lock = Boolean.parseBoolean(line.substring(5));
                } else if (line.startsWith("lock=")) {
                    String[] parts = line.substring(5).split("\t", 2);
                    if (parts.length == 2) {
                        locked.put(parts[0], parts[1]);
                    }
                }
            }
        } catch (IOException ignored) {
            // noch nichts gespeichert
        }
    }

    private static void save() {
        List<String> lines = new ArrayList<>();
        lines.add("confirm=" + confirm);
        lines.add("anti=" + lock);
        locked.forEach((key, value) -> lines.add("lock=" + key + "\t" + value));
        try {
            Files.write(file(), lines, StandardCharsets.UTF_8);
        } catch (IOException ignored) {
            // gilt dann nur bis zum Neustart
        }
    }
}
