package com.muqqo.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.rendering.v1.ClientTooltipComponentCallback;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.food.FoodProperties;

public class MuqqoClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Config.load();
        ClientLifecycleEvents.CLIENT_STOPPING.register(Perf::restore);

        KeyMapping.Category category = KeyMapping.Category.register(id("main"));
        KeyMapping settings = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.muqqo.settings", InputConstants.Type.KEYBOARD, InputConstants.KEY_RSHIFT, category));
        KeyMapping toggle = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.muqqo.hud", InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), category));
        KeyMapping pvpMode = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.muqqo.pvpmode", InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), category));
        KeyMapping trackKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.muqqo.track", InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), category));

        KeyMapping recipeKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.muqqo.recipes", InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), category));
        Keys.recipe = recipeKey;

        // Remember which screen is open, so keys only fire where they should
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            Keys.screen = screen;
            ScreenEvents.remove(screen).register(s -> {
                if (Keys.screen == s) Keys.screen = null;
            });
        });
        // Remember the item under the mouse in inventories (its tooltip is built every frame while hovering)
        ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
            Keys.hovered = stack;
            Keys.hoveredAt = System.currentTimeMillis();
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            Perf.tick(client);
            Cps.poll(client);
            while (pvpMode.consumeClick()) Perf.togglePvp();
            while (trackKey.consumeClick()) Tracker.toggleHeld(client);
            while (settings.consumeClick()) client.gui.setScreen(new SettingsScreen(null));
            while (toggle.consumeClick()) {
                Config.INSTANCE.hud = !Config.INSTANCE.hud;
                Config.save();
            }
            Keys.tick(client);
        });

        ClientTooltipComponentCallback.EVENT.register(Previews::client);

        // One renderer draws every movable HUD element (info box, PvP, compass, counters)
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, id("layout"), HudLayout::render);


        // Drop the vanilla item list from shulker tooltips since the grid already shows it
        ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
            if (!Previews.replacesShulkerText(stack)) return;
            lines.removeIf(line -> line.getContents() instanceof TranslatableContents text
                    && text.getKey().startsWith("item.container."));
        });

        // Step aside if the real AppleSkin is installed
        if (!FabricLoader.getInstance().isModLoaded("appleskin")) {
            HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, id("saturation"), Hud::saturation);
            HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, id("food_preview"), FoodPreview::render);
            ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
                if (!Config.INSTANCE.foodTooltip) return;
                FoodProperties food = stack.get(DataComponents.FOOD);
                if (food == null) return;
                lines.add(Component.literal(L.f("Açlık +%d  Doygunluk +%.1f",
                                food.nutrition(), food.saturation()))
                        .withColor(Config.INSTANCE.accentColor & 0xFFFFFF));
            });
        }
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("muqqo", path);
    }
}
