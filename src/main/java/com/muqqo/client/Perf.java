package com.muqqo.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;

// Mixin-free performance helpers: presets for vanilla options, a lower FPS limit while the window is in the background,
// and a PvP mode that turns off camera effects and uncaps the frame rate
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

    // PvP mode: the values to go back to
    private static boolean pvpActive;
    private static boolean oldBob;
    private static boolean oldVsync;
    private static double oldScreenEffects;
    private static double oldFovEffects;
    private static int oldFpsLimit;

    static void apply(Preset p) {
        Options o = Minecraft.getInstance().options;
        o.renderDistance().set(p.render);
        o.simulationDistance().set(p.simulation);
        o.entityDistanceScaling().set(p.entityScale);
        o.biomeBlendRadius().set(p.blend);
        o.entityShadows().set(p.shadows);
        o.save();
    }

    static boolean pvpActive() {
        return pvpActive;
    }

    static void togglePvp() {
        if (pvpActive) restorePvp();
        else applyPvp();
    }

    static void applyPvp() {
        if (pvpActive) return;
        Options o = Minecraft.getInstance().options;
        oldBob = o.bobView().get();
        oldScreenEffects = o.screenEffectScale().get();
        oldFovEffects = o.fovEffectScale().get();
        oldVsync = o.enableVsync().get();
        oldFpsLimit = o.framerateLimit().get();
        o.bobView().set(false);
        o.screenEffectScale().set(0.0);
        o.fovEffectScale().set(0.0);
        o.enableVsync().set(false);
        o.framerateLimit().set(260);
        pvpActive = true;
    }

    static void restorePvp() {
        if (!pvpActive) return;
        Options o = Minecraft.getInstance().options;
        o.bobView().set(oldBob);
        o.screenEffectScale().set(oldScreenEffects);
        o.fovEffectScale().set(oldFovEffects);
        o.enableVsync().set(oldVsync);
        o.framerateLimit().set(oldFpsLimit);
        pvpActive = false;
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

    // Called on shutdown so lowered or PvP values are never left in the options file
    static void restore(Minecraft mc) {
        if (savedLimit != null) {
            mc.options.framerateLimit().set(savedLimit);
            savedLimit = null;
        }
        restorePvp();
    }
}
