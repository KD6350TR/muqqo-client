package com.muqqo.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

// Collects the recipes the game knows about, grouped by the item they make.
// Single player: every recipe from the built-in server. Always: the ones in the recipe book.
final class RecipeData {
    static final Map<Item, List<RecipeDisplay>> BY_RESULT = new LinkedHashMap<>();

    static void rebuild(Minecraft mc) {
        BY_RESULT.clear();
        if (mc.level == null) return;
        Set<RecipeDisplay> seen = new HashSet<>();
        try {
            var server = mc.getSingleplayerServer();
            if (server != null) {
                for (var holder : server.getRecipeManager().getRecipes()) {
                    for (RecipeDisplay display : holder.value().display()) add(mc, display, seen);
                }
            }
        } catch (Throwable ignored) {
            // fall back to the recipe book below
        }
        try {
            for (var collection : mc.player.getRecipeBook().getCollections()) {
                for (var entry : collection.getRecipes()) add(mc, entry.display(), seen);
            }
        } catch (Throwable ignored) {
        }
    }

    private static void add(Minecraft mc, RecipeDisplay display, Set<RecipeDisplay> seen) {
        if (!seen.add(display)) return;
        ItemStack result = first(mc, display.result());
        if (result.isEmpty()) return;
        BY_RESULT.computeIfAbsent(result.getItem(), k -> new ArrayList<>()).add(display);
    }

    static ItemStack first(Minecraft mc, SlotDisplay slot) {
        try {
            return slot.resolveForFirstStack(SlotDisplayContext.fromLevel(mc.level));
        } catch (Throwable t) {
            return ItemStack.EMPTY;
        }
    }

    // All stacks a slot can show (tags have several); the screen cycles through them
    static List<ItemStack> stacks(Minecraft mc, SlotDisplay slot) {
        try {
            return slot.resolveForStacks(SlotDisplayContext.fromLevel(mc.level));
        } catch (Throwable t) {
            return List.of();
        }
    }
}
