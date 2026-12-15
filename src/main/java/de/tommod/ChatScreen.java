package de.tommod;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.lwjgl.glfw.GLFW;

/** Chatverlauf: links die Gespräche, rechts die Nachrichten. */
class ChatScreen extends BlueScreen {
    private static final int LIST = 116;
    private static final int ENTRY = 24;

    private static String selected = "";
    private String search = "";
    private String draft = "";
    private EditBox input;
    private int listScroll;
    private int scroll;
    private int maxScroll;

    ChatScreen(Screen parent) {
        super("", parent);
    }

    @Override
    protected int windowWidth() {
        return Math.min(420, width - 8);
    }

    @Override
    protected int windowHeight() {
        return Math.min(240, height - 8);
    }

    private int left() {
        return width / 2 - windowWidth() / 2;
    }

    private int rightX() {
        return left() + LIST + 12;
    }

    private int rightWidth() {
        return windowWidth() - LIST - 18;
    }

    private ChatStore.Chat current() {
        return selected.isEmpty() ? null : ChatLog.STORE.chat(selected);
    }

    @Override
    protected void init() {
        super.init();
        int left = left();
        int top = windowTop();
        button(left + 6, top + 4, 20, () -> "<", 0xFF1C3B8A, this::onClose);

        EditBox searchBox = new EditBox(font, left + 6, top + 28, LIST - 22, 20, Component.literal("Spieler"));
        searchBox.setMaxLength(17);
        searchBox.setHint(Component.literal("§9Spieler..."));
        searchBox.setValue(search);
        searchBox.setResponder(value -> {
            search = value;
            listScroll = 0;
        });
        addRenderableWidget(searchBox);
        button(left + LIST - 14, top + 28, 20, () -> "+", Draw.CYAN, () -> {
            if (ChatStore.NAME.matcher(search.trim()).matches()) {
                select(search.trim());
            }
        });

        int x = rightX();
        button(x, top + 28, 30, () -> "TPA", Draw.BLUE, () -> command("tpa"));
        button(x + 34, top + 28, 58, () -> "TPAHERE", Draw.BLUE, () -> command("tpahere"));
        button(x + 96, top + 28, 68, () -> "Ausblenden", Draw.RED, () -> {
            if (current() != null) {
                ChatLog.hide(current());
                selected = "";
            }
        });

        input = new EditBox(font, x, top + windowHeight() - 26, rightWidth() - 24, 20, Component.literal("Nachricht"));
        input.setMaxLength(200);
        input.setHint(Component.literal("§9Nachricht schreiben..."));
        input.setValue(draft);
        input.setResponder(value -> draft = value);
        addRenderableWidget(input);
        setInitialFocus(input);
        button(x + rightWidth() - 20, top + windowHeight() - 26, 20, () -> ">", Draw.GREEN, this::send);
    }

    private void select(String name) {
        selected = name;
        scroll = 0;
        setFocused(input);
    }

    private void command(String command) {
        if (current() != null && minecraft.player != null) {
            minecraft.player.connection.sendCommand(command + " " + current().name);
            minecraft.setScreen(null);
        }
    }

    private void send() {
        String text = draft.trim();
        if (current() == null || text.isEmpty() || minecraft.player == null) {
            return;
        }
        // Gespeichert wird erst, wenn der Server die Nachricht bestätigt.
        minecraft.player.connection.sendCommand("msg " + current().name + " " + text);
        input.setValue("");
        scroll = 0;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (getFocused() == input
                && (event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER)) {
            send();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        int listTop = windowTop() + 52;
        if (event.button() == 0 && event.x() >= left() + 6 && event.x() < left() + 6 + LIST
                && event.y() >= listTop && event.y() < listTop + visibleEntries() * ENTRY) {
            List<ChatStore.Chat> chats = ChatLog.STORE.list(search);
            int index = listScroll + (int) (event.y() - listTop) / ENTRY;
            if (index < chats.size()) {
                select(chats.get(index).name);
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (mouseX < rightX()) {
            int max = Math.max(0, ChatLog.STORE.list(search).size() - visibleEntries());
            listScroll = Math.max(0, Math.min(max, listScroll - (int) Math.signum(scrollY)));
        } else {
            scroll = Math.max(0, Math.min(maxScroll, scroll + (int) (scrollY * 20)));
        }
        return true;
    }

    private int visibleEntries() {
        return Math.max(1, (windowHeight() - 56) / ENTRY);
    }

    private static String time(long millis) {
        Date date = new Date(millis);
        SimpleDateFormat day = new SimpleDateFormat("dd.MM.");
        String clock = new SimpleDateFormat("HH:mm").format(date);
        return day.format(date).equals(day.format(new Date())) ? clock : day.format(date) + " " + clock;
    }

    @Override
    protected void drawContent(GuiGraphics g) {
        int top = windowTop();
        g.drawString(font, "§lChatverlauf", left() + 32, top + 10, Draw.CYAN, true);
        g.fill(rightX() - 4, top + 26, rightX() - 3, top + windowHeight() - 6, 0x662F7BFF);
        drawList(g, top + 52);

        ChatStore.Chat chat = current();
        if (chat == null) {
            g.drawCenteredString(font, "Wähle links einen Chat", rightX() + rightWidth() / 2,
                    top + windowHeight() / 2, Draw.GRAY);
            return;
        }
        chat.unread = 0;
        g.drawString(font, Heads.text("{head:" + chat.name + "} " + chat.name), rightX(), top + 10, Draw.WHITE, true);
        drawMessages(g, chat, top + 52, top + windowHeight() - 30);
    }

    private void drawList(GuiGraphics g, int y) {
        List<ChatStore.Chat> chats = ChatLog.STORE.list(search);
        if (chats.isEmpty()) {
            g.drawString(font, "Noch keine Chats", left() + 10, y + 6, Draw.GRAY, true);
        }
        listScroll = Math.min(listScroll, Math.max(0, chats.size() - 1));
        for (int i = listScroll; i < Math.min(chats.size(), listScroll + visibleEntries()); i++) {
            ChatStore.Chat chat = chats.get(i);
            boolean open = chat.name.equalsIgnoreCase(selected);
            Draw.card(g, left() + 6, y, LIST, ENTRY - 2, open ? Draw.CARD_HOVER : Draw.CARD,
                    open ? Draw.CYAN : 0xFF1C3B8A);
            g.drawString(font, Heads.text("{head:" + chat.name + "} " + chat.name), left() + 11, y + 3,
                    Draw.WHITE, true);
            String preview = (chat.last().own() ? "Du: " : "") + chat.last().text();
            g.drawString(font, font.plainSubstrByWidth(preview, LIST - 12), left() + 11, y + 12, Draw.GRAY, true);
            if (chat.unread > 0) {
                Draw.dot(g, left() + LIST - 4, y + 4, Draw.GREEN);
            }
            y += ENTRY;
        }
    }

    private void drawMessages(GuiGraphics g, ChatStore.Chat chat, int areaTop, int areaBottom) {
        int x = rightX();
        int w = rightWidth();
        int textWidth = w * 3 / 4;
        g.enableScissor(x, areaTop, x + w, areaBottom);
        int y = areaBottom + scroll;
        int total = 0;
        for (int i = chat.messages.size() - 1; i >= 0; i--) {
            ChatStore.Msg msg = chat.messages.get(i);
            List<FormattedCharSequence> lines = font.split(Component.literal(msg.text()), textWidth);
            int bubbleHeight = lines.size() * 10 + 6;
            int height = bubbleHeight + 14;
            y -= height;
            total += height;
            if (y > areaBottom || y + height < areaTop) {
                continue;
            }
            int bubbleWidth = lines.stream().mapToInt(font::width).max().orElse(0) + 12;
            int bubbleX = msg.own() ? x + w - bubbleWidth : x;
            String header = (msg.own() ? "Du" : chat.name) + "  " + time(msg.time());
            g.drawString(font, header, msg.own() ? x + w - font.width(header) : x, y + 1, Draw.GRAY, true);
            Draw.card(g, bubbleX, y + 11, bubbleWidth, bubbleHeight,
                    msg.own() ? 0xFF12306E : Draw.CARD, msg.own() ? Draw.BLUE : 0xFF2A3A60);
            for (int line = 0; line < lines.size(); line++) {
                g.drawString(font, lines.get(line), bubbleX + 6, y + 15 + line * 10, Draw.WHITE, true);
            }
        }
        g.disableScissor();
        maxScroll = Math.max(0, total - (areaBottom - areaTop));
    }
}
