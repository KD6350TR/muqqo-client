package com.muqqo.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.ClientTooltipComponentCallback;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.food.FoodProperties;

public class MuqqoClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Config.load();

        KeyMapping.Category category = KeyMapping.Category.register(id("main"));
        KeyMapping settings = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.muqqo.settings", InputConstants.Type.KEYSYM, InputConstants.KEY_RSHIFT, category));
        KeyMapping toggle = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.muqqo.hud", InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), category));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (settings.consumeClick()) client.setScreen(new SettingsScreen(client.screen));
            while (toggle.consumeClick()) {
                Config.INSTANCE.hud = !Config.INSTANCE.hud;
                Config.save();
            }
        });

        ClientTooltipComponentCallback.EVENT.register(Previews::client);

        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, id("info"), Hud::info);

        // Step aside if the real AppleSkin is installed
        if (!FabricLoader.getInstance().isModLoaded("appleskin")) {
            HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, id("saturation"), Hud::saturation);
            ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
                if (!Config.INSTANCE.foodTooltip) return;
                FoodProperties food = stack.get(DataComponents.FOOD);
                if (food == null) return;
                lines.add(Component.literal(String.format("Açlık +%d  Doygunluk +%.1f",
                                food.nutrition(), food.saturation()))
                        .withColor(Config.INSTANCE.accentColor & 0xFFFFFF));
            });
        }
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("muqqo", path);
    }
}
