package com.muqqo.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

// Shows how many of the chosen items are in the inventory, as an icon with the count underneath
final class Tracker {
    static Item resolve(String text) {
        String id = text.trim().toLowerCase();
        if (id.isEmpty()) return null;
        Identifier parsed = Identifier.tryParse(id.contains(":") ? id : "minecraft:" + id);
        if (parsed == null) return null;
        Item item = BuiltInRegistries.ITEM.getOptional(parsed).orElse(null);
        return item == null || item == Items.AIR ? null : item;
    }

    static String idOf(Item item) {
        return BuiltInRegistries.ITEM.getKey(item).toString();
    }

    static boolean add(String text) {
        Item item = resolve(text);
        if (item == null) return false;
        String id = idOf(item);
        List<String> list = Config.INSTANCE.trackedItems;
        if (!list.contains(id)) list.add(id);
        Config.save();
        return true;
    }

    // Used by the item picker: returns true when the item was added
    static boolean toggleId(String id) {
        List<String> list = Config.INSTANCE.trackedItems;
        boolean added = !list.remove(id);
        if (added) list.add(id);
        Config.save();
        return added;
    }

    static boolean remove(String text) {
        Item item = resolve(text);
        String id = item != null ? idOf(item) : text.trim();
        boolean removed = Config.INSTANCE.trackedItems.remove(id);
        if (removed) Config.save();
        return removed;
    }

    // Key binding: add the held item to the list, or take it off if it is already there
    static void toggleHeld(Minecraft mc) {
        if (mc.player == null) return;
        ItemStack held = mc.player.getMainHandItem();
        if (held.isEmpty()) return;
        String id = idOf(held.getItem());
        if (!Config.INSTANCE.trackedItems.remove(id)) Config.INSTANCE.trackedItems.add(id);
        Config.save();
    }

    static int count(Minecraft mc, Item item) {
        return countWhere(mc, s -> s.is(item), Config.INSTANCE.trackShulker);
    }

    // Counts matching stacks in the inventory, optionally also inside shulker boxes / other containers carried
    static int countWhere(Minecraft mc, java.util.function.Predicate<ItemStack> match, boolean inContainers) {
        Inventory inventory = mc.player.getInventory();
        int total = 0;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.isEmpty()) continue;
            if (match.test(stack)) total += stack.getCount();
            if (inContainers) {
                ItemContainerContents contents = stack.get(DataComponents.CONTAINER);
                if (contents != null) {
                    for (ItemStackTemplate template : contents.nonEmptyItems()) {
                        ItemStack inner = template.create();
                        if (match.test(inner)) total += inner.getCount();
                    }
                }
            }
        }
        return total;
    }

    private static boolean isPot(ItemStack s) {
        if (Config.INSTANCE.potKind == 0) return s.is(Items.SPLASH_POTION);
        return s.is(Items.SPLASH_POTION) || s.is(Items.LINGERING_POTION) || s.is(Items.POTION);
    }

    // Potion counter: one box, splash potion icon with the count underneath
    static void renderPots(GuiGraphicsExtractor g) {
        Config c = Config.INSTANCE;
        Minecraft mc = Minecraft.getInstance();
        if (!c.hud || !c.potHud || mc.player == null) return;
        int total = countWhere(mc, Tracker::isPot, c.potShulker);
        String text = Integer.toString(total);
        int cell = Math.max(22, mc.font.width(text) + 6);
        g.fill(c.potX, c.potY, c.potX + cell, c.potY + 33, c.backgroundColor);
        g.fill(c.potX, c.potY, c.potX + cell, c.potY + 1, c.accentColor);
        g.item(Items.SPLASH_POTION.getDefaultInstance(), c.potX + (cell - 16) / 2, c.potY + 4);
        g.text(mc.font, text, c.potX + (cell - mc.font.width(text)) / 2, c.potY + 22, total == 0 ? 0xFFFF5555 : c.textColor, true);
    }

    // Totem counter: sits above the XP bar between the hearts and the hunger bar, number drawn over the totem
    static void renderTotems(GuiGraphicsExtractor g) {
        Config c = Config.INSTANCE;
        Minecraft mc = Minecraft.getInstance();
        if (!c.hud || !c.totemHud || mc.player == null) return;
        if (mc.player.isCreative() || mc.player.isSpectator()) return;
        int total = countWhere(mc, s -> s.is(Items.TOTEM_OF_UNDYING), c.totemShulker);
        String text = Integer.toString(total);
        int cx = g.guiWidth() / 2 + c.totemX;
        int y = g.guiHeight() - 42 + c.totemY;
        int color = total == 0 ? 0xFFFF5555 : 0xFFFFFFFF;
        if (c.totemTexture) {
            g.item(Items.TOTEM_OF_UNDYING.getDefaultInstance(), cx - 8, y);
            // number on top of the texture, bottom right like vanilla stack counts
            g.text(mc.font, text, cx + 8 - mc.font.width(text), y + 8, color, true);
        } else {
            g.text(mc.font, text, cx - mc.font.width(text) / 2, y + 4, color, true);
        }
    }

    static void render(GuiGraphicsExtractor g) {
        Config c = Config.INSTANCE;
        Minecraft mc = Minecraft.getInstance();
        if (!c.hud || !c.trackerHud || mc.player == null || c.trackedItems.isEmpty()) return;
        Font font = mc.font;

        int x = c.trackX;
        for (String id : c.trackedItems) {
            Item item = resolve(id);
            if (item == null) continue;
            ItemStack icon = item.getDefaultInstance();
            int total = count(mc, item);
            int max = icon.getMaxStackSize();

            // trackMode: 0 = total, 1 = stacks + rest, 2 = both
            String stacks = null;
            if (max > 1 && total >= max) {
                stacks = total / max + " stack" + (total % max == 0 ? "" : " + " + total % max);
            }
            String first;
            String second = null;
            if (c.trackMode == 1) {
                first = stacks != null ? stacks : Integer.toString(total);
            } else {
                first = Integer.toString(total);
                if (c.trackMode == 2 && stacks != null) second = stacks;
            }

            int textWidth = Math.max(font.width(first), second == null ? 0 : font.width(second));
            int cell = Math.max(22, textWidth + 6);
            int height = 22 + (second == null ? 11 : 21);
            int color = total == 0 ? 0xFFFF5555 : c.textColor;

            g.fill(x, c.trackY, x + cell, c.trackY + height, c.backgroundColor);
            g.fill(x, c.trackY, x + cell, c.trackY + 1, c.accentColor);
            g.item(icon, x + (cell - 16) / 2, c.trackY + 4);
            g.text(font, first, x + (cell - font.width(first)) / 2, c.trackY + 22, color, true);
            if (second != null) {
                g.text(font, second, x + (cell - font.width(second)) / 2, c.trackY + 32, color, true);
            }
            x += cell + 2;
        }
    }
}
