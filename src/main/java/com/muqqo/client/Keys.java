package com.muqqo.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.item.ItemStack;

// The recipe key. Other keys use the game's normal key system (see MuqqoClient).
final class Keys {
    static KeyMapping recipe;
    static Screen screen;                 // the screen that is open right now
    static ItemStack hovered = ItemStack.EMPTY;
    static long hoveredAt;
    private static boolean was;

    private static int keyValue() {
        try {
            if (recipe == null || recipe.isUnbound()) return -1;
            InputConstants.Key key = InputConstants.getKey(recipe.saveString());
            return key.getType() == InputConstants.Type.KEYBOARD ? key.getValue() : -1;
        } catch (Throwable t) {
            return -1;
        }
    }

    static void tick(Minecraft mc) {
        if (recipe == null) return;
        boolean clicked = false;
        while (recipe.consumeClick()) clicked = true;
        if (mc.player == null || mc.level == null) return;

        boolean inGame = mc.mouseHandler.isMouseGrabbed();
        boolean fire = false;
        if (inGame) {
            screen = null;
            fire = clicked;
            was = false;
        } else if (screen instanceof AbstractContainerScreen<?>) {
            // inventories do not deliver key clicks, so look at the key itself
            int value = keyValue();
            boolean now = value > 0 && Glfw.keyDown(mc.getWindow().handle(), value);
            fire = now && !was;
            was = now;
        }
        if (!fire) return;
        ItemStack item = System.currentTimeMillis() - hoveredAt < 200 ? hovered : ItemStack.EMPTY;
        mc.gui.setScreen(new RecipeScreen(inGame ? null : screen, item));
    }
}
