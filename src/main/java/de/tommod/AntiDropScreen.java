package de.tommod;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;

class AntiDropScreen extends BlueScreen {
    AntiDropScreen(Screen parent) {
        super("Anti Drop", parent);
    }

    @Override
    protected void init() {
        super.init();
        int left = width / 2 - 100;
        int top = windowTop();
        button(left, top + 40, 200, () -> "1. Drop Confirm: " + (AntiDrop.confirmEnabled() ? "AN" : "AUS"),
                Draw.CYAN, AntiDrop::toggleConfirm);
        button(left, top + 100, 200, () -> "2. Anti Drop: " + (AntiDrop.lockEnabled() ? "AN" : "AUS"),
                Draw.CYAN, AntiDrop::toggleLock);
        button(left, top + 124, 200, () -> "Items aussuchen", Draw.BLUE,
                () -> minecraft.setScreen(new LockScreen(this)));
        button(left, top + 186, 200, () -> "Zurück", 0xFF1C3B8A, this::onClose);
    }

    @Override
    protected void drawContent(GuiGraphics g) {
        int top = windowTop();
        g.drawCenteredString(font, "Jedes Item braucht 2x Drücken", width / 2, top + 28, Draw.GRAY);
        g.drawCenteredString(font, "Gesperrte Items gehen nicht mit Q", width / 2, top + 88, Draw.GRAY);
    }
}
