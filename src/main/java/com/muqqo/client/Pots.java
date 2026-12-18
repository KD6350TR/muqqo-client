package com.muqqo.client;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;

import java.util.ArrayList;
import java.util.List;

// Helpers for the potion counter: which stacks are potions, and how to tell them apart
final class Pots {
    static boolean isPotion(ItemStack s) {
        if (Config.INSTANCE.potKind == 0) return s.is(Items.SPLASH_POTION);
        return s.is(Items.SPLASH_POTION) || s.is(Items.LINGERING_POTION) || s.is(Items.POTION);
    }

    static List<MobEffectInstance> effects(ItemStack s) {
        List<MobEffectInstance> list = new ArrayList<>();
        PotionContents contents = s.get(DataComponents.POTION_CONTENTS);
        if (contents != null) {
            for (MobEffectInstance e : contents.getAllEffects()) list.add(e);
        }
        return list;
    }

    static String effectId(MobEffectInstance e) {
        Identifier id = BuiltInRegistries.MOB_EFFECT.getKey(e.getEffect().value());
        return id == null ? "?" : id.toString();
    }

    // Same effects = same type, whatever the strength or length
    static String typeKey(List<MobEffectInstance> effects) {
        List<String> ids = new ArrayList<>();
        for (MobEffectInstance e : effects) ids.add(effectId(e));
        java.util.Collections.sort(ids);
        return String.join("+", ids);
    }

    // Type plus level and duration
    static String variantKey(List<MobEffectInstance> effects) {
        List<String> parts = new ArrayList<>();
        for (MobEffectInstance e : effects) parts.add(effectId(e) + "@" + e.getAmplifier() + ":" + e.getDuration());
        java.util.Collections.sort(parts);
        return String.join("+", parts);
    }

    private static final String[] ROMAN = {"I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};

    static String level(int amplifier) {
        return amplifier >= 0 && amplifier < ROMAN.length ? ROMAN[amplifier] : Integer.toString(amplifier + 1);
    }

    static String time(int ticks) {
        int seconds = ticks / 20;
        return String.format("%d:%02d", seconds / 60, seconds % 60);
    }
}
