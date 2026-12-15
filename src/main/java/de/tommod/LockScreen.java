package de.tommod;

import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Die HugoSMP-Star-Items und eigene Items sperren oder freigeben. */
class LockScreen extends BlueScreen {
    private record Star(String key, String name, Item icon) {
    }

    private static final List<Star> STARS = List.of(
            new Star("star:sell axt", "Star Sell-Axt", Items.GOLDEN_AXE),
            new Star("star:axt", "Star Axt", Items.NETHERITE_AXE),
            new Star("star:eimer", "Star Eimer", Items.BUCKET),
            new Star("star:spitzhacke", "Star Spitzhacke", Items.NETHERITE_PICKAXE),
            new Star("star:schaufel", "Star Schaufel", Items.NETHERITE_SHOVEL));
    private static final int ROWS = 3;

    private int page;

    LockScreen(Screen parent) {
        super("Items sperren", parent);
    }

    @Override
    protected int windowHeight() {
        return 236;
    }

    /** Eigene Einträge (ohne die festen Star-Items). */
    private List<Map.Entry<String, String>> own() {
        return AntiDrop.entries().stream().filter(entry -> !entry.getKey().startsWith("star:")).toList();
    }

    private int pages() {
        return Math.max(1, (own().size() + ROWS - 1) / ROWS);
    }

    @Override
    protected void init() {
        super.init();
        int left = width / 2 - 108;
        int top = windowTop();
        for (int i = 0; i < STARS.size(); i++) {
            Star star = STARS.get(i);
            button(left + 20, top + 26 + i * 21, 196,
                    () -> (AntiDrop.has(star.key()) ? "§c■ §r" : "") + star.name()
                            + (AntiDrop.has(star.key()) ? "  gesperrt" : ""),
                    Draw.BLUE, () -> AntiDrop.toggle(star.key(), "-", star.name()));
        }
        page = Math.min(page, pages() - 1);
        List<Map.Entry<String, String>> own = own();
        for (int row = 0; row < ROWS && page * ROWS + row < own.size(); row++) {
            Map.Entry<String, String> entry = own.get(page * ROWS + row);
            button(left + 190, top + 134 + row * 21, 26, () -> "X", Draw.RED, () -> {
                AntiDrop.toggle(entry.getKey(), "", "");
                rebuildWidgets();
            });
        }
        button(left, top + 198, 124, () -> "+ Aus Inventar", Draw.CYAN, () -> {
            if (minecraft.player != null) {
                minecraft.setScreen(new ItemPickScreen(this, stack -> {
                    String key = AntiDropRules.key(AntiDrop.id(stack), AntiDrop.name(stack));
                    if (!AntiDrop.has(key)) {
                        AntiDrop.toggle(key, AntiDrop.id(stack), stack.getHoverName().getString());
                    }
                }));
            }
        });
        if (pages() > 1) {
            button(left + 128, top + 198, 28, () -> ">", Draw.BLUE, () -> {
                page = (page + 1) % pages();
                rebuildWidgets();
            });
        }
        button(left + 160, top + 198, 56, () -> "Zurück", 0xFF1C3B8A, this::onClose);
    }

    /** Das echte Item aus dem Inventar zeigt die Grafik vom Server, sonst ein Ersatzbild. */
    private ItemStack icon(String key, ItemStack fallback) {
        if (minecraft.player != null) {
            var inventory = minecraft.player.getInventory();
            for (int i = 0; i < inventory.getContainerSize(); i++) {
                if (AntiDrop.matches(key, inventory.getItem(i))) {
                    return inventory.getItem(i);
                }
            }
        }
        return fallback;
    }

    private static ItemStack stackOf(String itemId) {
        for (Item item : BuiltInRegistries.ITEM) {
            if (BuiltInRegistries.ITEM.getKey(item).toString().equals(itemId)) {
                return new ItemStack(item);
            }
        }
        return new ItemStack(Items.BARRIER);
    }

    @Override
    protected void drawContent(GuiGraphics g) {
        int left = width / 2 - 108;
        int top = windowTop();
        for (int i = 0; i < STARS.size(); i++) {
            Star star = STARS.get(i);
            g.renderItem(icon(star.key(), new ItemStack(star.icon())), left, top + 28 + i * 21);
        }
        List<Map.Entry<String, String>> own = own();
        if (own.isEmpty()) {
            g.drawCenteredString(font, "Keine eigenen Items gesperrt", width / 2, top + 156, Draw.GRAY);
        }
        for (int row = 0; row < ROWS && page * ROWS + row < own.size(); row++) {
            Map.Entry<String, String> entry = own.get(page * ROWS + row);
            String[] parts = entry.getValue().split("\t", 2);
            int y = top + 136 + row * 21;
            g.renderItem(icon(entry.getKey(), stackOf(parts[0])), left, y);
            g.drawString(font, font.plainSubstrByWidth(parts.length > 1 ? parts[1] : entry.getKey(), 164),
                    left + 20, y + 4, Draw.WHITE, true);
        }
    }
}
