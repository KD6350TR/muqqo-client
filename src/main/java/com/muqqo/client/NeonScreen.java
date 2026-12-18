package com.muqqo.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

import static com.muqqo.client.SettingsScreen.accent;
import static com.muqqo.client.SettingsScreen.alpha;
import static com.muqqo.client.SettingsScreen.contrast;
import static com.muqqo.client.SettingsScreen.glow;
import static com.muqqo.client.SettingsScreen.gradientRrect;
import static com.muqqo.client.SettingsScreen.hline;
import static com.muqqo.client.SettingsScreen.lerp;
import static com.muqqo.client.SettingsScreen.rrect;
import static com.muqqo.client.SettingsScreen.rrectLine;
import static com.muqqo.client.SettingsScreen.second;
import static com.muqqo.client.SettingsScreen.text;

// Shared look for the full-size pickers: neon panel, title, buttons, click handling
abstract class NeonScreen extends Screen {
    private record Btn(int x, int y, int w, int h, String label, Runnable action, boolean primary) {}

    protected final Screen parent;
    protected int px, py, pw, ph;
    protected int mouseXs, mouseYs;
    protected String status = "";
    private final List<Btn> buttons = new ArrayList<>();
    private final String heading;

    protected NeonScreen(String title, Screen parent) {
        super(Component.literal(title));
        this.heading = L.t(title).toUpperCase();
        this.parent = parent;
    }

    @Override
    protected void init() {
        buttons.clear();
        pw = Math.min(width - 16, 460);
        ph = Math.min(height - 16, 262);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        build();
    }

    protected abstract void build();

    protected abstract void drawContent(GuiGraphicsExtractor g);

    protected boolean contentClick(double mx, double my) {
        return false;
    }

    protected void button(int x, int y, int w, int h, String label, Runnable action, boolean primary) {
        buttons.add(new Btn(x, y, w, h, label, action, primary));
    }

    protected boolean hover(int x, int y, int w, int h) {
        return mouseXs >= x && mouseXs < x + w && mouseYs >= y && mouseYs < y + h;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x();
        double my = event.y();
        for (int i = 0; i < buttons.size(); i++) {
            Btn b = buttons.get(i);
            if (mx >= b.x() && mx < b.x() + b.w() && my >= b.y() && my < b.y() + b.h()) {
                b.action().run();
                return true;
            }
        }
        if (contentClick(mx, my)) return true;
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        Config c = Config.INSTANCE;
        mouseXs = (int) g.mouseX();
        mouseYs = (int) g.mouseY();
        int a = accent();
        int b = second();

        int bgAlpha = Math.max(0xB0, c.guiColor >>> 24);
        int bg = alpha(c.guiColor, bgAlpha);
        g.fill(px + 4, py + 5, px + pw + 4, py + ph + 5, 0x50000000);
        glow(g, px, py, pw, ph, 8, a);
        gradientRrect(g, px, py, pw, ph, 8, bg, lerp(bg, alpha(b, bgAlpha), 0.16f));
        rrectLine(g, px, py, pw, ph, 8, alpha(a, 0x70));
        hline(g, px + 8, py + 28, pw - 16, a, b);

        int tx = px + 14;
        for (int i = 0; i < heading.length(); i++) {
            String ch = heading.substring(i, i + 1);
            g.text(font, ch, tx, py + 10, lerp(a, b, i / (float) Math.max(1, heading.length() - 1)), true);
            tx += font.width(ch);
        }

        drawContent(g);
        for (Btn btn : buttons) {
            drawButton(g, btn.x(), btn.y(), btn.w(), btn.h(), btn.label(), btn.primary(), hover(btn.x(), btn.y(), btn.w(), btn.h()));
        }
        if (!status.isEmpty()) g.text(font, status, px + 80, py + ph - 24, a, true);
        super.extractRenderState(g);
    }

    private void drawButton(GuiGraphicsExtractor g, int x, int y, int w, int h, String label, boolean primary, boolean hover) {
        int a = accent();
        int b = second();
        if (hover) glow(g, x, y, w, h, 5, a);
        int color;
        if (primary) {
            gradientRrect(g, x, y, w, h, 5, hover ? lerp(a, 0xFFFFFFFF, 0.18f) : a, hover ? lerp(b, 0xFFFFFFFF, 0.18f) : b);
            color = contrast(lerp(a, b, 0.5f));
        } else {
            rrect(g, x, y, w, h, 5, hover ? 0x30FFFFFF : 0x14FFFFFF);
            rrectLine(g, x, y, w, h, 5, alpha(a, hover ? 0xFF : 0x90));
            color = text();
        }
        String shown = L.t(label);
        g.text(font, shown, x + (w - font.width(shown)) / 2, y + (h - 8) / 2, color, false);
    }
}
