package de.tommod;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;

class TotemPopScreen extends BlueScreen {
    private record Slider(int y, String label, double min, double max, double step, int color,
                          DoubleSupplier get, DoubleConsumer set) {
    }

    private static final String[] TABS = {"Allgemein", "Füllung", "Rahmen"};
    private static final String[] CHANNELS = {"Rot", "Grün", "Blau", "Deckkraft"};
    private static final int[] CHANNEL_COLORS = {0xFFE0454F, 0xFF3DBB6C, 0xFF2F7BFF, 0xFF8A94B0};
    private static int tab;

    private final List<Slider> sliders = new ArrayList<>();
    private Slider dragged;
    private int row;

    TotemPopScreen(Screen parent) {
        super("Totem Pop", parent);
    }

    @Override
    protected int windowHeight() {
        return 236;
    }

    @Override
    protected void init() {
        super.init();
        sliders.clear();
        int left = width / 2 - 108;
        int top = windowTop();
        for (int i = 0; i < TABS.length; i++) {
            int index = i;
            button(left + i * 73, top + 24, 70, () -> (tab == index ? "§b§l" : "") + TABS[index],
                    tab == i ? Draw.CYAN : 0xFF1C3B8A, () -> {
                        tab = index;
                        rebuildWidgets();
                    });
        }
        row = top + 48;
        if (tab == 0) {
            toggle("Modul", () -> TotemPop.enabled, () -> TotemPop.enabled = !TotemPop.enabled);
            toggle("Eigene Pops zeigen", () -> TotemPop.ownPops, () -> TotemPop.ownPops = !TotemPop.ownPops);
            toggle("Langsam ausblenden", () -> TotemPop.fadeOut, () -> TotemPop.fadeOut = !TotemPop.fadeOut);
            slider("Dauer (Ticks)", 1, 250, 1, Draw.BLUE, () -> TotemPop.lifeTime,
                    v -> TotemPop.lifeTime = (int) v);
            toggle("Auseinanderfliegen", () -> TotemPop.disperse, () -> TotemPop.disperse = !TotemPop.disperse);
            slider("Flug-Tempo", 0, 10, 0.5, Draw.BLUE, () -> TotemPop.disperseSpeed,
                    v -> TotemPop.disperseSpeed = v);
            slider("Flug-Weite", 0, 8, 0.1, Draw.BLUE, () -> TotemPop.disperseDistance,
                    v -> TotemPop.disperseDistance = v);
        } else if (tab == 1) {
            toggle("Füllung", () -> TotemPop.fill, () -> TotemPop.fill = !TotemPop.fill);
            toggle("Echten Skin zeigen", () -> TotemPop.skin, () -> TotemPop.skin = !TotemPop.skin);
            colors(TotemPop.fillColor);
        } else {
            toggle("Rahmen", () -> TotemPop.wireframe, () -> TotemPop.wireframe = !TotemPop.wireframe);
            colors(TotemPop.lineColor);
            slider("Dicke", 0, 5, 0.1, Draw.BLUE, () -> TotemPop.thickness, v -> TotemPop.thickness = v);
        }
        button(left, top + 210, 106, () -> "Test-Pop", Draw.GREEN, () -> {
            if (minecraft.player != null) {
                TotemPop.enabled = true;
                TotemPop.save();
                TotemPop.test(minecraft.player);
                minecraft.setScreen(null);
            }
        });
        button(left + 110, top + 210, 106, () -> "Zurück", 0xFF1C3B8A, this::onClose);
    }

    private void toggle(String label, BooleanSupplier value, Runnable flip) {
        button(width / 2 - 108, row, 216, () -> label + ": " + (value.getAsBoolean() ? "§aAN" : "§cAUS"),
                0xFF1C3B8A, () -> {
                    flip.run();
                    TotemPop.save();
                });
        row += 23;
    }

    private void slider(String label, double min, double max, double step, int color,
                        DoubleSupplier get, DoubleConsumer set) {
        sliders.add(new Slider(row, label, min, max, step, color, get, set));
        row += 23;
    }

    private void colors(int[] rgba) {
        for (int i = 0; i < 4; i++) {
            int channel = i;
            slider(CHANNELS[i], 0, 255, 1, CHANNEL_COLORS[i], () -> rgba[channel],
                    v -> rgba[channel] = (int) v);
        }
    }

    private void drag(Slider slider, double mouseX) {
        double part = Math.max(0, Math.min(1, (mouseX - (width / 2 - 108)) / 216));
        double value = slider.min() + part * (slider.max() - slider.min());
        slider.set().accept(Math.round(Math.round(value / slider.step()) * slider.step() * 100) / 100.0);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0 && Math.abs(event.x() - width / 2.0) <= 108) {
            for (Slider slider : sliders) {
                if (event.y() >= slider.y() && event.y() < slider.y() + 20) {
                    dragged = slider;
                    drag(slider, event.x());
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
        if (dragged != null) {
            drag(dragged, event.x());
            return true;
        }
        return super.mouseDragged(event, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (dragged != null) {
            dragged = null;
            TotemPop.save();
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    protected void drawContent(GuiGraphics g) {
        int left = width / 2 - 108;
        for (Slider slider : sliders) {
            double value = slider.get().getAsDouble();
            int filled = (int) (216 * (value - slider.min()) / (slider.max() - slider.min()));
            Draw.card(g, left, slider.y(), 216, 20, Draw.CARD, 0xFF1C3B8A);
            g.fill(left + 4, slider.y() + 15, left + 212, slider.y() + 17, 0xFF26345A);
            g.fill(left + 4, slider.y() + 15, left + 4 + filled * 208 / 216, slider.y() + 17, slider.color());
            String number = slider.step() < 1
                    ? String.format(Locale.GERMANY, "%.1f", value) : Integer.toString((int) value);
            g.drawString(font, slider.label(), left + 7, slider.y() + 4, Draw.WHITE, true);
            g.drawString(font, number, left + 209 - font.width(number), slider.y() + 4, Draw.CYAN, true);
        }
        if (tab > 0) {
            int[] c = tab == 1 ? TotemPop.fillColor : TotemPop.lineColor;
            g.fill(width / 2 + 62, windowTop() + 7, width / 2 + 108, windowTop() + 19,
                    0xFF000000 | c[0] << 16 | c[1] << 8 | c[2]);
        }
    }
}
