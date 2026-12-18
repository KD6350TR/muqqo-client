package com.muqqo.client;

import java.lang.reflect.Method;

// GLFW is present at runtime but not on the mod's compile classpath, so it is called through reflection
final class Glfw {
    private static Method getKey;
    private static Method getMouse;
    private static Method getName;

    static {
        try {
            Class<?> glfw = Class.forName("org.lwjgl.glfw.GLFW");
            getKey = glfw.getMethod("glfwGetKey", long.class, int.class);
            getMouse = glfw.getMethod("glfwGetMouseButton", long.class, int.class);
            getName = glfw.getMethod("glfwGetKeyName", int.class, int.class);
        } catch (Throwable t) {
            System.err.println("[Muqqo] GLFW not reachable: " + t.getMessage());
        }
    }

    static boolean keyDown(long window, int key) {
        try {
            return getKey != null && (int) getKey.invoke(null, window, key) == 1;
        } catch (Throwable t) {
            return false;
        }
    }

    static boolean mouseDown(long window, int button) {
        try {
            return getMouse != null && (int) getMouse.invoke(null, window, button) == 1;
        } catch (Throwable t) {
            return false;
        }
    }

    static String keyName(int key) {
        try {
            return getName == null ? null : (String) getName.invoke(null, key, 0);
        } catch (Throwable t) {
            return null;
        }
    }
}
