package com.muqqo.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

public class SettingsScreen extends Screen {
    private record Label(String text, int x, int y) {}

    private final Screen parent;
    private final List<Label> labels = new ArrayList<>();

    public SettingsScreen(Screen parent) {
        super(Component.literal("Muqqo Client"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        labels.clear();
        Config c = Config.INSTANCE;
        int left = width / 2 - 155;
        int right = width / 2 + 5;

        toggle(left, 30, "HUD", () -> c.hud, v -> c.hud = v);
        toggle(left, 52, "FPS", () -> c.showFps, v -> c.showFps = v);
        toggle(left, 74, "Koordinat", () -> c.showCoords, v -> c.showCoords = v);
        toggle(left, 96, "Doygunluk çubuğu", () -> c.saturationBar, v -> c.saturationBar = v);
        toggle(left, 118, "Yemek bilgisi", () -> c.foodTooltip, v -> c.foodTooltip = v);

        toggle(left, 184, "Shulker önizleme", () -> c.shulkerPreview, v -> c.shulkerPreview = v);
        toggle(left, 206, "Harita önizleme", () -> c.mapPreview, v -> c.mapPreview = v);
        color(right, 184, "Önizleme", c.previewColor, v -> c.previewColor = v);
        number(right, 206, "Harita boy", c.mapSize, v -> c.mapSize = v);

        number(left, 140, "HUD X", c.hudX, v -> c.hudX = v);
        number(left, 162, "HUD Y", c.hudY, v -> c.hudY = v);

        color(right, 30, "Yazı", c.textColor, v -> c.textColor = v);
        color(right, 52, "Arka plan", c.backgroundColor, v -> c.backgroundColor = v);
        color(right, 74, "Vurgu", c.accentColor, v -> c.accentColor = v);
        color(right, 96, "Doygunluk", c.saturationColor, v -> c.saturationColor = v);
        color(right, 118, "Menü", c.guiColor, v -> c.guiColor = v);
        number(right, 140, "Çubuk X", c.satX, v -> c.satX = v);
        number(right, 162, "Çubuk Y", c.satY, v -> c.satY = v);

        addRenderableWidget(Button.builder(Component.literal("Tamam"), b -> onClose())
                .bounds(width / 2 + 55, 232, 100, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Kaynak paketleri"),
                        b -> minecraft.setScreen(new PackScreen(this)))
                .bounds(width / 2 - 155, 232, 100, 20).build());
        addRenderableWidget(Button.builder(Component.literal("PvP HUD ve ekler"),
                        b -> minecraft.setScreen(new PvpScreen(this)))
                .bounds(width / 2 - 50, 232, 100, 20).build());
    }

    private void toggle(int x, int y, String name, BooleanSupplier get, Consumer<Boolean> set) {
        addRenderableWidget(Button.builder(state(name, get.getAsBoolean()), b -> {
            set.accept(!get.getAsBoolean());
            b.setMessage(state(name, get.getAsBoolean()));
        }).bounds(x, y, 150, 20).build());
    }

    private static Component state(String name, boolean on) {
        return Component.literal(name + ": " + (on ? "Açık" : "Kapalı"));
    }

    private EditBox box(int x, int y, String name, String value) {
        labels.add(new Label(name, x, y + 6));
        EditBox box = new EditBox(font, x + 70, y, 80, 20, Component.literal(name));
        box.setMaxLength(8);
        box.setValue(value);
        return addRenderableWidget(box);
    }

    private void number(int x, int y, String name, int value, IntConsumer set) {
        box(x, y, name, Integer.toString(value)).setResponder(text -> {
            try {
                set.accept(Integer.parseInt(text));
            } catch (NumberFormatException ignored) {
                // Keep the old value while the user is still typing
            }
        });
    }

    // Colors are typed as AARRGGBB hex
    private void color(int x, int y, String name, int value, IntConsumer set) {
        box(x, y, name, String.format("%08X", value)).setResponder(text -> {
            if (text.matches("[0-9a-fA-F]{8}")) set.accept(Integer.parseUnsignedInt(text, 16));
        });
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        Config c = Config.INSTANCE;
        g.fill(width / 2 - 165, 8, width / 2 + 165, 258, c.guiColor);
        g.fill(width / 2 - 165, 8, width / 2 + 165, 10, c.accentColor);
        super.extractRenderState(g, mouseX, mouseY, delta);
        g.text(font, title, width / 2 - font.width(title) / 2, 16, c.accentColor, true);
        for (Label label : labels) g.text(font, label.text(), label.x(), label.y(), c.textColor, true);
    }

    @Override
    public void onClose() {
        Config.save();
        minecraft.setScreen(parent);
    }
}
