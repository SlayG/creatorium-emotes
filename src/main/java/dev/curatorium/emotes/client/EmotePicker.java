package dev.curatorium.emotes.client;

import dev.curatorium.emotes.mixin.ChatScreenAccessor;
import dev.curatorium.emotes.net.Emote;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.ScreenEvent;

/**
 * The emote button above the right end of the chat box, and the grid it opens. Typing a
 * {@code :word} at the end of the message filters the grid. Clicking an emote types its
 * {@code :name:}; shift-click keeps the grid open for more.
 *
 * <p>Works through screen events rather than as a screen widget, so it draws over the chat and
 * gets clicks before the chat text under it does.
 */
final class EmotePicker {
    private static final int BUTTON = 12;
    private static final int CELL = 20;
    private static final int COLS = 10;
    private static final int ROWS = 6;
    private static final int PAD = 4;

    private static EmotePicker current;

    private final ChatScreen screen;
    private boolean open;
    private int scroll;

    private EmotePicker(ChatScreen screen) {
        this.screen = screen;
    }

    static void onInit(ScreenEvent.Init.Post e) {
        current = e.getScreen() instanceof ChatScreen chat ? new EmotePicker(chat) : null;
    }

    static void onRender(ScreenEvent.Render.Post e) {
        EmotePicker p = active(e.getScreen());
        if (p != null) p.render(e.getGuiGraphics(), e.getMouseX(), e.getMouseY());
    }

    static void onClick(ScreenEvent.MouseButtonPressed.Pre e) {
        EmotePicker p = active(e.getScreen());
        if (p != null && e.getButton() == 0 && p.click(e.getMouseX(), e.getMouseY())) e.setCanceled(true);
    }

    static void onScroll(ScreenEvent.MouseScrolled.Pre e) {
        EmotePicker p = active(e.getScreen());
        if (p != null && p.open && p.inPanel(e.getMouseX(), e.getMouseY())) {
            p.scroll = Mth.clamp(p.scroll - (int) Math.signum(e.getScrollDeltaY()), 0, p.maxScroll(p.shown().size()));
            e.setCanceled(true);
        }
    }

    private static EmotePicker active(net.minecraft.client.gui.screens.Screen s) {
        if (current == null || current.screen != s || !EmotesConfig.ENABLED.get() || EmoteRegistry.all().isEmpty()) return null;
        return current;
    }

    // ------------------------------------------------------------------ layout

    private int buttonX() {
        return screen.width - 2 - BUTTON;
    }

    private int buttonY() {
        return screen.height - 14 - 2 - BUTTON;
    }

    private int panelW() {
        return COLS * CELL + PAD * 2;
    }

    private int panelH() {
        return ROWS * CELL + PAD * 2 + 10;
    }

    private int panelX() {
        return screen.width - 2 - panelW();
    }

    private int panelY() {
        return buttonY() - 2 - panelH();
    }

    private boolean inButton(double x, double y) {
        return x >= buttonX() && x < buttonX() + BUTTON && y >= buttonY() && y < buttonY() + BUTTON;
    }

    private boolean inPanel(double x, double y) {
        return x >= panelX() && x < panelX() + panelW() && y >= panelY() && y < panelY() + panelH();
    }

    private int maxScroll(int count) {
        return Math.max(0, (count + COLS - 1) / COLS - ROWS);
    }

    // ------------------------------------------------------------------ content

    private EditBox input() {
        return ((ChatScreenAccessor) screen).curatorium_emotes$input();
    }

    /** The ":word" being typed at the end, without its ':' and lower-cased; null if there is none. */
    private String typing() {
        String v = input().getValue();
        String word = v.substring(v.lastIndexOf(' ') + 1);
        return word.startsWith(":") && word.indexOf(':', 1) < 0 ? word.substring(1).toLowerCase(Locale.ROOT) : null;
    }

    private String filter() {
        String t = typing();
        return t == null ? "" : t;
    }

    private List<Emote> shown() {
        String f = filter();
        List<Emote> all = EmoteRegistry.all();
        return f.isEmpty() ? all : all.stream().filter(e -> e.name().toLowerCase(Locale.ROOT).contains(f)).toList();
    }

    // ------------------------------------------------------------------ drawing

    private void render(GuiGraphics g, int mx, int my) {
        Font font = Minecraft.getInstance().font;
        List<Emote> all = EmoteRegistry.all();
        g.pose().pushPose();
        g.pose().translate(0, 0, 300);

        boolean hot = inButton(mx, my);
        g.fill(buttonX(), buttonY(), buttonX() + BUTTON, buttonY() + BUTTON, hot || open ? 0xC0606060 : 0x80000000);
        Emote icon = all.get(0);
        for (Emote e : all) {
            if (e.name().equalsIgnoreCase("catjam")) icon = e;
        }
        drawEmote(g, font, icon, buttonX() + 1.5f, buttonY() + 2.5f, 1);

        if (open) {
            List<Emote> list = shown();
            scroll = Mth.clamp(scroll, 0, maxScroll(list.size()));
            int px = panelX(), py = panelY();
            g.fill(px, py, px + panelW(), py + panelH(), 0xE0101010);
            g.renderOutline(px, py, panelW(), panelH(), 0xFF505050);
            String f = filter();
            g.drawString(font, f.isEmpty() ? list.size() + " emotes" : "\"" + f + "\": " + list.size(), px + PAD, py + PAD, 0xFFA0A0A0, false);
            Emote hover = null;
            int first = scroll * COLS;
            for (int i = first; i < list.size() && i < first + ROWS * COLS; i++) {
                int cx = px + PAD + (i - first) % COLS * CELL;
                int cy = py + PAD + 10 + (i - first) / COLS * CELL;
                boolean over = mx >= cx && mx < cx + CELL && my >= cy && my < cy + CELL;
                if (over) {
                    g.fill(cx, cy, cx + CELL, cy + CELL, 0x60FFFFFF);
                    hover = list.get(i);
                }
                drawEmote(g, font, list.get(i), cx + 1, cy + 3, 2);
            }
            if (list.isEmpty()) g.drawString(font, "No match", px + PAD, py + PAD + 14, 0xFF808080, false);
            int pages = maxScroll(list.size());
            if (pages > 0) {
                int track = ROWS * CELL, bar = Math.max(8, track * ROWS / (ROWS + pages));
                int by = py + PAD + 10 + (track - bar) * scroll / pages;
                g.fill(px + panelW() - 3, by, px + panelW() - 1, by + bar, 0xFF808080);
            }
            if (hover != null) g.renderTooltip(font, Component.literal(hover.token()), mx, my);
        } else if (hot) {
            g.renderTooltip(font, Component.literal("Emotes"), mx, my);
        }
        g.pose().popPose();
    }

    private static void drawEmote(GuiGraphics g, Font font, Emote e, float x, float y, float scale) {
        int cp = EmoteRegistry.codepoint(e);
        if (cp < 0) return;
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1);
        Component c = Component.literal(new String(Character.toChars(cp))).withStyle(Style.EMPTY.withFont(EmoteFontSet.ID));
        g.drawString(font, c, 0, 0, 0xFFFFFFFF, false);
        g.pose().popPose();
    }

    // ------------------------------------------------------------------ input

    private boolean click(double x, double y) {
        if (inButton(x, y)) {
            open = !open;
            scroll = 0;
            screen.setFocused(input());
            return true;
        }
        if (!open) return false;
        if (!inPanel(x, y)) {
            open = false;
            return false;
        }
        int col = (int) (x - panelX() - PAD) / CELL, row = (int) (y - panelY() - PAD - 10) / CELL;
        List<Emote> list = shown();
        int i = (scroll + row) * COLS + col;
        if (col >= 0 && col < COLS && row >= 0 && row < ROWS && y >= panelY() + PAD + 10 && i < list.size()) {
            insert(list.get(i));
            if (!net.minecraft.client.gui.screens.Screen.hasShiftDown()) open = false;
        }
        screen.setFocused(input());
        return true;
    }

    /** Types the emote, replacing a ":word" being typed at the end. */
    private void insert(Emote e) {
        EditBox in = input();
        String v = in.getValue();
        if (typing() != null) v = v.substring(0, v.lastIndexOf(':'));
        else if (!v.isEmpty() && !v.endsWith(" ")) v += " ";
        in.setValue(v + e.token() + " ");
        in.moveCursorToEnd(false);
    }
}
