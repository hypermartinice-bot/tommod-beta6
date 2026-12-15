package de.tommod;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Die 5 Presets des Befehl-Knopfs. */
class CommandScreen extends BlueScreen {
    private static int slot;
    private String trigger;
    private String action;
    private boolean enabled;
    private String status = "";
    private int loaded = -1;

    CommandScreen(Screen parent) {
        super("Befehl", parent);
    }

    @Override
    protected int windowHeight() {
        return 228;
    }

    @Override
    protected void init() {
        super.init();
        if (loaded != slot) { // Eingaben bleiben beim Neuaufbau erhalten
            loaded = slot;
            CommandRule rule = AutoCommands.rule(slot);
            trigger = rule.trigger();
            action = rule.action();
            enabled = rule.enabled();
        }
        int left = width / 2 - 108;
        int top = windowTop();
        for (int i = 0; i < AutoCommands.SLOTS; i++) {
            int index = i;
            button(left + i * 44, top + 26, 40,
                    () -> (slot == index ? "§b§l" : AutoCommands.rule(index).enabled() ? "§a" : "") + (index + 1),
                    slot == i ? Draw.CYAN : 0xFF1C3B8A, () -> {
                        slot = index;
                        status = "";
                        rebuildWidgets();
                    });
        }
        EditBox first = new EditBox(font, left, top + 66, 216, 20, Component.literal("Nachricht"));
        first.setMaxLength(120);
        first.setHint(Component.literal("§9[Nachricht] peter -> Du"));
        first.setValue(trigger);
        first.setResponder(value -> trigger = value);
        addRenderableWidget(first);

        EditBox second = new EditBox(font, left, top + 106, 216, 20, Component.literal("Befehl"));
        second.setMaxLength(200);
        second.setHint(Component.literal("§9/tpaccept oder Text"));
        second.setValue(action);
        second.setResponder(value -> action = value);
        addRenderableWidget(second);

        button(left, top + 132, 216, () -> "Preset " + (slot + 1) + ": " + (enabled ? "§aAN" : "§cAUS"),
                0xFF1C3B8A, () -> {
                    enabled = !enabled;
                    save();
                });
        button(left, top + 156, 106, () -> "Speichern", Draw.GREEN, () -> {
            enabled = true;
            save();
        });
        button(left + 110, top + 156, 106, () -> "Löschen", Draw.RED, () -> {
            AutoCommands.set(slot, CommandRule.EMPTY);
            loaded = -1;
            status = "Gelöscht";
            rebuildWidgets();
        });
        button(left, top + 202, 216, () -> "Zurück", 0xFF1C3B8A, this::onClose);
    }

    private void save() {
        CommandRule rule = new CommandRule(enabled, trigger.strip(), action.strip());
        if (enabled && !rule.usable()) {
            enabled = false;
            status = "§cBitte beide Felder ausfüllen";
            return;
        }
        AutoCommands.set(slot, rule);
        status = "§aGespeichert";
    }

    @Override
    protected void drawContent(GuiGraphics g) {
        int left = width / 2 - 108;
        int top = windowTop();
        g.drawString(font, "Wenn diese Nachricht kommt:", left, top + 54, Draw.GRAY, true);
        g.drawString(font, "Dann ausführen oder schreiben:", left, top + 94, Draw.GRAY, true);
        g.drawCenteredString(font, status, width / 2, top + 186, Draw.WHITE);
    }
}
