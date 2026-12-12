/*
 * Copyright (c) 2026 Pepelys
 * Copyright (c) 2026 Sumire Labs
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package com.sumirelabs.celeritasextra.compat.window;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.IntBuffer;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.Display;

import com.sumirelabs.celeritasextra.client.CeleritasExtraClientMod;
import com.sumirelabs.celeritasextra.compat.RendererCompat;

import net.minecraft.client.gui.GuiTextField;

/** Optional window functions supplied by the active loader. */
public final class WindowCompat {

    private WindowCompat() {}

    public static boolean supportsBorderlessPreference() {
        return !RendererCompat.isActiniumPresent() && Borderless.PREFERENCE != null && Borderless.SYNC != null;
    }

    public static boolean isBorderless() {
        if (!Display.isCreated())
            return false;
        if (Borderless.IS_BORDERLESS != null)
            return Boolean.TRUE.equals(invoke(Borderless.IS_BORDERLESS));
        return supportsBorderlessPreference() && Display.isFullscreen()
            && Boolean.TRUE.equals(read(Borderless.PREFERENCE));
    }

    public static void saveBorderlessPreference(boolean borderless) {
        if (!supportsBorderlessPreference())
            return;
        Field field = Borderless.PREFERENCE;
        try {
            field.setBoolean(null, borderless);
        } catch (IllegalAccessException failure) {
            throw new IllegalStateException("Cannot update the loader's borderless preference", failure);
        }
        invoke(Borderless.SYNC, field.getDeclaringClass());
    }

    public static boolean isVisible() {
        return Display.isCreated() && Display.isVisible();
    }

    public static boolean supportsAdaptiveVsync() {
        if (!Display.isCreated())
            return false;
        if (Sdl.GET_INTERVAL != null && Sdl.SET_INTERVAL != null) {
            var previous = BufferUtils.createIntBuffer(1);
            if (Boolean.TRUE.equals(invoke(Sdl.GET_INTERVAL, previous))) {
                if (!Boolean.TRUE.equals(invoke(Sdl.SET_INTERVAL, -1)))
                    return false;
                if (!Boolean.TRUE.equals(invoke(Sdl.SET_INTERVAL, previous.get(0))))
                    throw new IllegalStateException("SDL could not restore the previous swap interval");
                return true;
            }
        }
        return Glfw.supportsAdaptiveVsync();
    }

    public static boolean applyAdaptiveVsync(boolean enabled) {
        if (!enabled || !CeleritasExtraClientMod.options().extraSettings.useAdaptiveSync || !Display.isCreated())
            return false;
        if (Boolean.TRUE.equals(invoke(Sdl.SET_INTERVAL, -1)))
            return true;
        if (Glfw.supportsAdaptiveVsync()) {
            invoke(Glfw.SET_INTERVAL, -1);
            return true;
        }
        return false;
    }

    public static void setVsync(boolean enabled) {
        if (!applyAdaptiveVsync(enabled))
            Display.setVSyncEnabled(enabled);
    }

    public static boolean composingText() {
        return Boolean.TRUE.equals(invoke(Ime.COMPOSING));
    }

    public static String composition() {
        Object value = invoke(Ime.TEXT);
        return value instanceof String text ? text : "";
    }

    public static void updateTextInput(GuiTextField field) {
        if (field.isFocused())
            invoke(Ime.UPDATE, field, false);
    }

    private static Class<?> findClass(String name) {
        try {
            return Class.forName(name, false, WindowCompat.class.getClassLoader());
        } catch (ClassNotFoundException | LinkageError unavailable) {
            return null;
        }
    }

    private static Method findMethod(Class<?> owner, String name, Class<?>... parameters) {
        if (owner == null)
            return null;
        try {
            return owner.getMethod(name, parameters);
        } catch (NoSuchMethodException | LinkageError unavailable) {
            return null;
        }
    }

    private static Object invoke(Method method, Object... arguments) {
        if (method == null)
            return null;
        try {
            return method.invoke(null, arguments);
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException("Cannot call " + method, failure);
        }
    }

    private static Object read(Field field) {
        try {
            return field.get(null);
        } catch (IllegalAccessException failure) {
            throw new IllegalStateException("Cannot read " + field, failure);
        }
    }

    private static final class Borderless {

        private static final Class<?> CONFIG = findClass("net.minecraftforge.common.ForgeEarlyConfig");
        private static final Field PREFERENCE = findPreference();
        private static final Method SYNC = findMethod(findClass("net.minecraftforge.common.config.ConfigManager"),
            "sync", Class.class);
        private static final Method IS_BORDERLESS = findMethod(Display.class, "isBorderless");

        private static Field findPreference() {
            if (CONFIG == null)
                return null;
            try {
                return CONFIG.getField("WINDOW_BORDERLESS_REPLACES_FULLSCREEN");
            } catch (NoSuchFieldException unavailable) {
                return null;
            }
        }

    }

    private static final class Sdl {

        private static final Class<?> VIDEO = findClass("org.lwjgl.sdl.SDLVideo");
        private static final Method GET_INTERVAL = findMethod(VIDEO, "SDL_GL_GetSwapInterval", IntBuffer.class);
        private static final Method SET_INTERVAL = findMethod(VIDEO, "SDL_GL_SetSwapInterval", int.class);

    }

    private static final class Glfw {

        private static final Class<?> API = findGlfw();
        private static final Method GET_CONTEXT = findMethod(API, "glfwGetCurrentContext");
        private static final Method HAS_EXTENSION = findMethod(API, "glfwExtensionSupported", CharSequence.class);
        private static final Method SET_INTERVAL = findMethod(API, "glfwSwapInterval", int.class);

        private static boolean supportsAdaptiveVsync() {
            return SET_INTERVAL != null && invoke(GET_CONTEXT) instanceof Long current && current != 0
                && (Boolean.TRUE.equals(invoke(HAS_EXTENSION, "WGL_EXT_swap_control_tear"))
                    || Boolean.TRUE.equals(invoke(HAS_EXTENSION, "GLX_EXT_swap_control_tear")));
        }

        private static Class<?> findGlfw() {
            Class<?> relocated = findClass("org.lwjgl3.glfw.GLFW");
            return relocated != null ? relocated : findClass("org.lwjgl.glfw.GLFW");
        }

    }

    private static final class Ime {

        private static final Class<?> COMPOSITION = findClass("net.minecraftforge.client.ime.ImeComposition");
        private static final Method COMPOSING = findMethod(COMPOSITION, "isComposing");
        private static final Method TEXT = findMethod(COMPOSITION, "getText");
        private static final Method UPDATE = findMethod(findClass("net.minecraftforge.client.ime.TextInputArea"),
            "update", GuiTextField.class, boolean.class);

    }

}
