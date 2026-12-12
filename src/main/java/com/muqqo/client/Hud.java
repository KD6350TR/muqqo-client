package com.muqqo.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.List;

final class Hud {
    static void info(GuiGraphicsExtractor g) {
        Config c = Config.INSTANCE;
        Minecraft mc = Minecraft.getInstance();
        Cps.poll(mc);
        if (!c.hud || mc.player == null) return;

        List<String> lines = new ArrayList<>();
        if (c.showFps) lines.add("FPS: " + mc.getFps());
        if (c.showCoords) lines.add(String.format("XYZ: %.0f %.0f %.0f",
                mc.player.getX(), mc.player.getY(), mc.player.getZ()));
        if (c.showCps) {
            lines.add(switch (c.cpsMode) {
                case 1 -> "CPS: " + (Cps.left() + Cps.right());
                case 2 -> "CPS: " + Cps.left();
                default -> "CPS: " + Cps.left() + " | " + Cps.right();
            });
        }
        if (lines.isEmpty()) return;

        int width = 0;
        for (String line : lines) width = Math.max(width, mc.font.width(line));
        g.fill(c.hudX, c.hudY, c.hudX + width + 8, c.hudY + lines.size() * 10 + 6, c.backgroundColor);
        g.fill(c.hudX, c.hudY, c.hudX + 2, c.hudY + lines.size() * 10 + 6, c.accentColor);
        for (int i = 0; i < lines.size(); i++) {
            g.text(mc.font, lines.get(i), c.hudX + 5, c.hudY + 4 + i * 10, c.textColor, true);
        }
    }

    static void saturation(GuiGraphicsExtractor g) {
        Config c = Config.INSTANCE;
        Minecraft mc = Minecraft.getInstance();
        if (!c.hud || !c.saturationBar || mc.player == null) return;
        if (mc.player.isCreative() || mc.player.isSpectator()) return;

        float value = Math.min(20f, mc.player.getFoodData().getSaturationLevel());
        // Thin bar just under the vanilla hunger icons
        int x = g.guiWidth() / 2 + 10 + c.satX;
        int y = g.guiHeight() - 30 + c.satY;
        g.fill(x, y, x + 81, y + 1, c.backgroundColor);
        g.fill(x + 81 - Math.round(81 * value / 20f), y, x + 81, y + 1, c.saturationColor);
    }
}
