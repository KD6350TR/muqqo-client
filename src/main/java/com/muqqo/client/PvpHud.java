package com.muqqo.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

final class PvpHud {
    private static final EquipmentSlot[] SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.OFFHAND
    };

    static HudLayout.Size draw(GuiGraphicsExtractor g, int x0, int y0) {
        Config c = Config.INSTANCE;
        Minecraft mc = Minecraft.getInstance();
        if (!c.pvpHud || mc.player == null) return null;

        int y = y0;
        int maxW = 0;
        for (EquipmentSlot slot : SLOTS) {
            boolean offhand = slot == EquipmentSlot.OFFHAND;
            if (offhand ? !c.pvpOffhand : !c.pvpArmor) continue;
            ItemStack stack = mc.player.getItemBySlot(slot);
            if (stack.isEmpty()) continue;

            String text = stack.isDamageableItem()
                    ? (stack.getMaxDamage() - stack.getDamageValue()) + "/" + stack.getMaxDamage()
                    : "x" + stack.getCount();
            int w = 24 + mc.font.width(text);
            g.fill(x0, y, x0 + w, y + 18, c.backgroundColor);
            g.item(stack, x0 + 1, y + 1);
            g.text(mc.font, text, x0 + 21, y + 5, c.textColor, true);
            maxW = Math.max(maxW, w);
            y += 19;
        }

        if (c.pvpEffects) {
            // effectMode: 0 = icon + name, 1 = icon only, 2 = name only
            boolean icon = c.effectMode != 2;
            boolean name = c.effectMode != 1;
            for (MobEffectInstance effect : mc.player.getActiveEffects()) {
                String level = effect.getAmplifier() > 0 ? Integer.toString(effect.getAmplifier() + 1) : "";
                String label = "";
                if (name) {
                    label = effect.getEffect().value().getDisplayName().getString();
                    if (!level.isEmpty()) label += " " + level;
                    label += "  ";
                } else if (!level.isEmpty()) {
                    label = level + "  ";
                }
                int seconds = effect.getDuration() / 20;
                String time = effect.isInfiniteDuration() ? "∞" : String.format("%d:%02d", seconds / 60, seconds % 60);
                String text = label + time;

                int height = icon ? 18 : 12;
                int textX = x0 + (icon ? 21 : 3);
                int w = textX - x0 + mc.font.width(text) + 3;
                g.fill(x0, y, x0 + w, y + height, c.backgroundColor);
                if (icon) {
                    Identifier id = BuiltInRegistries.MOB_EFFECT.getKey(effect.getEffect().value());
                    if (id != null) {
                        g.blitSprite(GuiPipeline.TEXTURED, id.withPrefix("mob_effect/"), x0 + 2, y + 1, 16, 16);
                    }
                }
                g.text(mc.font, text, textX, y + (icon ? 5 : 2), c.textColor, true);
                maxW = Math.max(maxW, w);
                y += height + 1;
            }
        }
        return y > y0 ? new HudLayout.Size(maxW, y - y0 - 1) : null;
    }
}
