package com.muqqo.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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

    // Visits every stack in the inventory, and optionally the contents of shulker boxes and other containers
    static void scan(Minecraft mc, boolean inContainers, java.util.function.Consumer<ItemStack> sink) {
        Inventory inventory = mc.player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.isEmpty()) continue;
            sink.accept(stack);
            if (inContainers) {
                ItemContainerContents contents = stack.get(DataComponents.CONTAINER);
                if (contents != null) {
                    for (ItemStackTemplate template : contents.nonEmptyItems()) sink.accept(template.create());
                }
            }
        }
    }

    // Counts matching stacks in the inventory, optionally also inside shulker boxes / other containers carried
    static int countWhere(Minecraft mc, java.util.function.Predicate<ItemStack> match, boolean inContainers) {
        int[] total = {0};
        scan(mc, inContainers, s -> {
            if (match.test(s)) total[0] += s.getCount();
        });
        return total[0];
    }

    private static final class PotEntry {
        final ItemStack icon;
        final MobEffectInstance first;
        int count;

        PotEntry(ItemStack icon, MobEffectInstance first) {
            this.icon = icon;
            this.first = first;
        }
    }

    // Potion counter: icon with the count underneath; one box for all, or one box per potion type
    static HudLayout.Size drawPots(GuiGraphicsExtractor g, int x0, int y0) {
        Config c = Config.INSTANCE;
        Minecraft mc = Minecraft.getInstance();
        if (!c.potHud || mc.player == null) return null;

        Map<String, PotEntry> entries = new LinkedHashMap<>();
        int[] all = {0};
        scan(mc, c.potShulker, s -> {
            if (!Pots.isPotion(s)) return;
            List<MobEffectInstance> effects = Pots.effects(s);
            if (effects.isEmpty()) return;
            String type = Pots.typeKey(effects);
            if (!c.potFilter.isEmpty() && !c.potFilter.contains(type)) return;
            all[0] += s.getCount();
            if (!c.potSplit) return;
            String key = c.potVariants ? Pots.variantKey(effects) : type;
            PotEntry entry = entries.computeIfAbsent(key, k -> new PotEntry(s.copyWithCount(1), effects.get(0)));
            entry.count += s.getCount();
        });

        List<String[]> cells = new ArrayList<>();   // {count, second line}
        List<ItemStack> icons = new ArrayList<>();
        if (!c.potSplit || entries.isEmpty()) {
            cells.add(new String[]{Integer.toString(c.potSplit ? 0 : all[0]), null});
            icons.add(Items.SPLASH_POTION.getDefaultInstance());
        } else {
            for (PotEntry e : entries.values()) {
                String second = null;
                if (c.potVariants) {
                    String level = e.first.getAmplifier() > 0 ? Pots.level(e.first.getAmplifier()) + " " : "";
                    second = level + Pots.time(e.first.getDuration());
                }
                cells.add(new String[]{Integer.toString(e.count), second});
                icons.add(e.icon);
            }
        }

        int x = x0;
        int maxH = 0;
        for (int i = 0; i < cells.size(); i++) {
            String first = cells.get(i)[0];
            String second = cells.get(i)[1];
            int textWidth = Math.max(mc.font.width(first), second == null ? 0 : mc.font.width(second));
            int cell = Math.max(22, textWidth + 6);
            int height = 22 + (second == null ? 11 : 21);
            boolean empty = first.equals("0");
            g.fill(x, y0, x + cell, y0 + height, c.backgroundColor);
            g.fill(x, y0, x + cell, y0 + 1, c.accentColor);
            g.item(icons.get(i), x + (cell - 16) / 2, y0 + 4);
            g.text(mc.font, first, x + (cell - mc.font.width(first)) / 2, y0 + 22, empty ? 0xFFFF5555 : c.textColor, true);
            if (second != null) {
                g.text(mc.font, second, x + (cell - mc.font.width(second)) / 2, y0 + 32, c.textColor, true);
            }
            maxH = Math.max(maxH, height);
            x += cell + 2;
        }
        return new HudLayout.Size(x - x0 - 2, maxH);
    }

    // Totem counter: framed box, number drawn over the totem (or just the number when the texture is off)
    static HudLayout.Size drawTotem(GuiGraphicsExtractor g, int x, int y) {
        Config c = Config.INSTANCE;
        Minecraft mc = Minecraft.getInstance();
        if (!c.totemHud || mc.player == null) return null;
        if (mc.player.isCreative() || mc.player.isSpectator()) return null;
        int total = countWhere(mc, s -> s.is(Items.TOTEM_OF_UNDYING), c.totemShulker);
        String text = Integer.toString(total);
        int color = total == 0 ? 0xFFFF5555 : 0xFFFFFFFF;

        int size = 20;
        g.fill(x, y, x + size, y + size, 0xE0000000);
        g.fill(x, y, x + size, y + 1, c.accentColor);
        g.fill(x, y + size - 1, x + size, y + size, c.accentColor);
        g.fill(x, y, x + 1, y + size, c.accentColor);
        g.fill(x + size - 1, y, x + size, y + size, c.accentColor);
        if (c.totemTexture) {
            g.item(Items.TOTEM_OF_UNDYING.getDefaultInstance(), x + 2, y + 2);
            g.text(mc.font, text, x + size - 2 - mc.font.width(text), y + size - 10, color, true);
        } else {
            g.text(mc.font, text, x + (size - mc.font.width(text)) / 2, y + (size - 8) / 2, color, true);
        }
        return new HudLayout.Size(size, size);
    }

    static HudLayout.Size drawTracker(GuiGraphicsExtractor g, int x0, int y0) {
        Config c = Config.INSTANCE;
        Minecraft mc = Minecraft.getInstance();
        if (!c.trackerHud || mc.player == null || c.trackedItems.isEmpty()) return null;
        Font font = mc.font;

        int x = x0;
        int maxH = 0;
        for (String id : c.trackedItems) {
            Item item = resolve(id);
            if (item == null) continue;
            ItemStack icon = item.getDefaultInstance();
            int total = count(mc, item);
            int max = icon.getMaxStackSize();

            // trackMode: 0 = total, 1 = stacks + rest, 2 = both
            String stacks = null;
            if (max > 1 && total >= max) {
                stacks = total / max + " " + L.t("stack") + (total % max == 0 ? "" : " + " + total % max);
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

            g.fill(x, y0, x + cell, y0 + height, c.backgroundColor);
            g.fill(x, y0, x + cell, y0 + 1, c.accentColor);
            g.item(icon, x + (cell - 16) / 2, y0 + 4);
            g.text(font, first, x + (cell - font.width(first)) / 2, y0 + 22, color, true);
            if (second != null) {
                g.text(font, second, x + (cell - font.width(second)) / 2, y0 + 32, color, true);
            }
            maxH = Math.max(maxH, height);
            x += cell + 2;
        }
        return x > x0 ? new HudLayout.Size(x - x0 - 2, maxH) : null;
    }
}
