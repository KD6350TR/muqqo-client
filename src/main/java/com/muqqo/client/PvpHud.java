package com.muqqo.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

final class PvpHud {
    private static final EquipmentSlot[] SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.OFFHAND
    };

    static void render(GuiGraphicsExtractor g) {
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
            int textX = c.pvpX + (icon ? 21 : 3);
            g.fill(c.pvpX, y, textX + mc.font.width(text) + 3, y + height, c.backgroundColor);
            if (icon) {
                Identifier id = BuiltInRegistries.MOB_EFFECT.getKey(effect.getEffect().value());
                if (id != null) {
                    g.blitSprite(RenderPipelines.GUI_TEXTURED, id.withPrefix("mob_effect/"),
                            c.pvpX + 2, y + 1, 16, 16);
                }
            }
            g.text(mc.font, text, textX, y + (icon ? 5 : 2), c.textColor, true);
            y += height + 1;
        }
    }
}
