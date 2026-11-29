package com.muqqo.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

public class PvpScreen extends Screen {
    private static final String[] COUNT_MODES = {"Slot slot", "Toplam sayı", "Stack + artan"};

    private final Screen parent;

    public PvpScreen(Screen parent) {
        super(Component.literal("PvP HUD ve ekler"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        Config c = Config.INSTANCE;
        int x = width / 2 - 100;

        toggle(x, 28, "PvP HUD", () -> c.pvpHud, v -> c.pvpHud = v);
        toggle(x, 50, "Zırhlar", () -> c.pvpArmor, v -> c.pvpArmor = v);
        toggle(x, 72, "İkincil el", () -> c.pvpOffhand, v -> c.pvpOffhand = v);
        toggle(x, 94, "İksir süreleri", () -> c.pvpEffects, v -> c.pvpEffects = v);
        toggle(x, 116, "Yemek önizleme", () -> c.foodPreview, v -> c.foodPreview = v);

        addRenderableWidget(Button.builder(countLabel(), b -> {
            c.shulkerCountMode = Math.floorMod(c.shulkerCountMode + 1, COUNT_MODES.length);
            b.setMessage(countLabel());
        }).bounds(x, 138, 200, 20).build());

        number(x, 160, "PvP X", c.pvpX, v -> c.pvpX = v);
        number(x, 182, "PvP Y", c.pvpY, v -> c.pvpY = v);

        addRenderableWidget(Button.builder(Component.literal("Geri"), b -> onClose())
                .bounds(x + 50, 210, 100, 20).build());
    }

    private static Component countLabel() {
        return Component.literal("Shulker sayısı: "
                + COUNT_MODES[Math.floorMod(Config.INSTANCE.shulkerCountMode, COUNT_MODES.length)]);
    }

    private void toggle(int x, int y, String name, BooleanSupplier get, Consumer<Boolean> set) {
        addRenderableWidget(Button.builder(state(name, get.getAsBoolean()), b -> {
            set.accept(!get.getAsBoolean());
            b.setMessage(state(name, get.getAsBoolean()));
        }).bounds(x, y, 200, 20).build());
    }

    private static Component state(String name, boolean on) {
        return Component.literal(name + ": " + (on ? "Açık" : "Kapalı"));
    }

    private void number(int x, int y, String name, int value, IntConsumer set) {
        EditBox box = new EditBox(font, x + 100, y, 100, 20, Component.literal(name));
        box.setMaxLength(5);
        box.setValue(Integer.toString(value));
        box.setResponder(text -> {
            try {
                set.accept(Integer.parseInt(text));
            } catch (NumberFormatException ignored) {
                // Keep the old value while the user is still typing
            }
        });
        addRenderableWidget(box);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        Config c = Config.INSTANCE;
        g.fill(width / 2 - 110, 8, width / 2 + 110, 236, c.guiColor);
        super.extractRenderState(g, mouseX, mouseY, delta);
        g.text(font, title, width / 2 - font.width(title) / 2, 16, c.accentColor, true);
        g.text(font, "PvP X", width / 2 - 100, 166, c.textColor, true);
        g.text(font, "PvP Y", width / 2 - 100, 188, c.textColor, true);
    }

    @Override
    public void onClose() {
        Config.save();
        minecraft.setScreen(parent);
    }
}
