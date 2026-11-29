package com.muqqo.client;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

final class PvpHud {
    private static final EquipmentSlot[] SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.OFFHAND
    };

    static void render(GuiGraphicsExtractor g, DeltaTracker delta) {
        Config c = Config.INSTANCE;
        Minecraft mc = Minecraft.getInstance();
        if (!c.hud || !c.pvpHud || mc.player == null) return;

        int y = c.pvpY;
        for (EquipmentSlot slot : SLOTS) {
            boolean offhand = slot == EquipmentSlot.OFFHAND;
            if (offhand ? !c.pvpOffhand : !c.pvpArmor) continue;
            ItemStack stack = mc.player.getItemBySlot(slot);
            if (stack.isEmpty()) continue;

            String text = stack.isDamageableItem()
                    ? (stack.getMaxDamage() - stack.getDamageValue()) + "/" + stack.getMaxDamage()
                    : "x" + stack.getCount();
            g.fill(c.pvpX, y, c.pvpX + 24 + mc.font.width(text), y + 18, c.backgroundColor);
            g.item(stack, c.pvpX + 1, y + 1);
            g.text(mc.font, text, c.pvpX + 21, y + 5, c.textColor, true);
            y += 19;
        }

        if (!c.pvpEffects) return;
        for (MobEffectInstance effect : mc.player.getActiveEffects()) {
            String name = effect.getEffect().value().getDisplayName().getString();
            if (effect.getAmplifier() > 0) name += " " + (effect.getAmplifier() + 1);
            int seconds = effect.getDuration() / 20;
            String time = effect.isInfiniteDuration() ? "∞" : String.format("%d:%02d", seconds / 60, seconds % 60);
            String text = name + "  " + time;
            g.fill(c.pvpX, y, c.pvpX + 6 + mc.font.width(text), y + 12, c.backgroundColor);
            g.text(mc.font, text, c.pvpX + 3, y + 2, c.textColor, true);
            y += 13;
        }
    }
}
