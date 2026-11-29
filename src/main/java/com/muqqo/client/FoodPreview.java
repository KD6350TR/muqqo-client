package com.muqqo.client;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.world.food.FoodProperties;

// Blinking icons showing what the held food would restore
final class FoodPreview {
    private static final Identifier FOOD_FULL = Identifier.withDefaultNamespace("hud/food_full");
    private static final Identifier FOOD_HALF = Identifier.withDefaultNamespace("hud/food_half");
    private static final Identifier HEART_FULL = Identifier.withDefaultNamespace("hud/heart/full");
    private static final Identifier HEART_HALF = Identifier.withDefaultNamespace("hud/heart/half");

    static void render(GuiGraphicsExtractor g, DeltaTracker delta) {
        Config c = Config.INSTANCE;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (!c.hud || !c.foodPreview || player == null || player.isCreative() || player.isSpectator()) return;

        FoodProperties food = player.getMainHandItem().get(DataComponents.FOOD);
        if (food == null) food = player.getOffhandItem().get(DataComponents.FOOD);
        if (food == null) return;

        int hunger = player.getFoodData().getFoodLevel();
        float saturation = player.getFoodData().getSaturationLevel();
        int newHunger = Math.min(20, hunger + food.nutrition());
        float newSaturation = Math.min(newHunger, saturation + food.saturation());

        int alpha = 80 + (int) (150 * (0.5 + 0.5 * Math.sin(Util.getMillis() / 200.0)));
        int white = alpha << 24 | 0xFFFFFF;
        int tint = alpha << 24 | (c.saturationColor & 0xFFFFFF);

        int right = g.guiWidth() / 2 + 91;
        int y = g.guiHeight() - 39;
        // Hunger on the vanilla bar, saturation as a tinted row right above it
        icons(g, right, y, hunger, newHunger, white, FOOD_FULL, FOOD_HALF);
        icons(g, right, y - 10, (int) saturation, (int) Math.ceil(newSaturation), tint, FOOD_FULL, FOOD_HALF);

        // Rough estimate of natural regeneration: about 1.5 food points per health point
        if (newHunger < 18 || player.getHealth() >= player.getMaxHealth()) return;
        float healed = (newSaturation + newHunger - 17) / 1.5f;
        int health = (int) Math.ceil(player.getHealth());
        int newHealth = (int) Math.min(player.getMaxHealth(), health + healed);

        int rows = (int) Math.ceil((player.getMaxHealth() + player.getAbsorptionAmount()) / 20f);
        int rowHeight = Math.max(10 - (rows - 2), 3);
        int left = g.guiWidth() / 2 - 91;
        for (int i = health / 2; i * 2 < newHealth; i++) {
            Identifier sprite = i * 2 + 1 < newHealth ? HEART_FULL : HEART_HALF;
            g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite,
                    left + i % 10 * 8, y - i / 10 * rowHeight, 9, 9, white);
        }
    }

    // Hunger style icons fill from right to left
    private static void icons(GuiGraphicsExtractor g, int right, int y, int from, int to, int color,
                              Identifier full, Identifier half) {
        for (int i = from / 2; i * 2 < to && i < 10; i++) {
            g.blitSprite(RenderPipelines.GUI_TEXTURED, i * 2 + 1 < to ? full : half,
                    right - i * 8 - 9, y, 9, 9, color);
        }
    }
}
