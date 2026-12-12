package com.muqqo.client;

import net.minecraft.client.Minecraft;

import java.util.ArrayDeque;

// Clicks per second, counted from the attack and use keys (polled every tick and every frame)
final class Cps {
    private static final ArrayDeque<Long> LEFT = new ArrayDeque<>();
    private static final ArrayDeque<Long> RIGHT = new ArrayDeque<>();
    private static boolean leftDown;
    private static boolean rightDown;

    static void poll(Minecraft mc) {
        boolean left = mc.options.keyAttack.isDown();
        boolean right = mc.options.keyUse.isDown();
        long now = System.currentTimeMillis();
        if (left && !leftDown) LEFT.addLast(now);
        if (right && !rightDown) RIGHT.addLast(now);
        leftDown = left;
        rightDown = right;
        trim(LEFT, now);
        trim(RIGHT, now);
    }

    static int left() {
        trim(LEFT, System.currentTimeMillis());
        return LEFT.size();
    }

    static int right() {
        trim(RIGHT, System.currentTimeMillis());
        return RIGHT.size();
    }

    private static void trim(ArrayDeque<Long> clicks, long now) {
        while (!clicks.isEmpty() && now - clicks.peekFirst() > 1000) clicks.pollFirst();
    }
}
