package com.muqqo.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;

// Mixin-free performance helpers: presets for vanilla options and a lower FPS limit while the window is in the background
final class Perf {
    enum Preset {
        KALITE("Kalite", 16, 12, 1.0, 5, true),
        DENGELI("Dengeli", 12, 8, 1.0, 3, true),
        PERFORMANS("Performans", 8, 6, 0.75, 1, false);

        final String label;
        final int render;
        final int simulation;
        final double entityScale;
        final int blend;
        final boolean shadows;

        Preset(String label, int render, int simulation, double entityScale, int blend, boolean shadows) {
            this.label = label;
            this.render = render;
            this.simulation = simulation;
            this.entityScale = entityScale;
            this.blend = blend;
            this.shadows = shadows;
        }
    }

    // The player's own limit, remembered while we hold it down
    private static Integer savedLimit;

    static void apply(Preset p) {
        Options o = Minecraft.getInstance().options;
        o.renderDistance().set(p.render);
        o.simulationDistance().set(p.simulation);
        o.entityDistanceScaling().set(p.entityScale);
        o.biomeBlendRadius().set(p.blend);
        o.entityShadows().set(p.shadows);
        o.save();
    }

    static void tick(Minecraft mc) {
        Config c = Config.INSTANCE;
        boolean idle = c.limitUnfocused && !mc.isWindowActive();
        if (idle && savedLimit == null) {
            savedLimit = mc.options.framerateLimit().get();
            mc.options.framerateLimit().set(Math.min(savedLimit, Math.max(10, c.unfocusedFps)));
        } else if (!idle && savedLimit != null) {
            mc.options.framerateLimit().set(savedLimit);
            savedLimit = null;
        }
    }

    // Called on shutdown so a lowered limit is never written to the options file
    static void restore(Minecraft mc) {
        if (savedLimit != null) {
            mc.options.framerateLimit().set(savedLimit);
            savedLimit = null;
        }
    }
}
