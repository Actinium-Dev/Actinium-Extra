/*
 * Copyright (c) 2026 Pepelys
 * Copyright (c) 2026 Sumire Labs
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package com.sumirelabs.celeritasextra.compat;

import java.net.URLClassLoader;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ActiniumIntegrationTest {

    @Test
    void bothRenderersAreOrderedBeforeExtra() {
        String dependencies = com.sumirelabs.celeritasextra.CeleritasExtraMod.class
            .getAnnotation(net.minecraftforge.fml.common.Mod.class).dependencies();
        var entries = List.of(dependencies.split(";"));
        assertTrue(entries.containsAll(List.of("after:actinium", "after:celeritas")));
        assertFalse(entries.stream().anyMatch(entry -> entry.startsWith("required-after:")));
    }

    @Test
    void actiniumSelectsCommonHooksWithoutCeleritasGuiTargets() {
        assertFalse(RendererMixinPlugin.supportsMixin(false, "extra.mixin.options_search.MixinOptionsScreen"));
        assertTrue(RendererMixinPlugin.supportsMixin(false, "extra.mixin.render.sky.MixinRenderGlobalClouds"));
        assertTrue(RendererMixinPlugin.supportsMixin(false,
            "extra.mixin.render.block_entity.MixinTileEntityRenderDistance"));
    }

    @Test
    void forgeAdapterLinksWithoutPrivateRendererApis() throws Exception {
        var classes = RendererMixinPlugin.class.getProtectionDomain().getCodeSource().getLocation();
        try (var isolated = new URLClassLoader(new java.net.URL[]{classes}, getClass().getClassLoader()) {

            @Override
            protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
                if (name.startsWith("org.taumc.") || name.startsWith("org.embeddedt.")
                    || name.startsWith("meldexun.")) {
                    throw new ClassNotFoundException("Optional renderer API unavailable: " + name);
                }
                if (name.startsWith("com.sumirelabs.celeritasextra.compat.nothirium.")) {
                    synchronized (getClassLoadingLock(name)) {
                        Class<?> type = findLoadedClass(name);
                        if (type == null)
                            type = findClass(name);
                        if (resolve)
                            resolveClass(type);
                        return type;
                    }
                }
                return super.loadClass(name, resolve);
            }

        }) {
            for (String name : List.of("StandaloneOptionsAdapter", "VanillaExtraOptionsScreen",
                "VanillaExtraTextScreen",
                "ForgeExtraConfigElements")) {
                Class<?> type = isolated.loadClass("com.sumirelabs.celeritasextra.compat.nothirium." + name);
                assertTrue(type.getDeclaredMethods().length > 0);
                assertTrue(type.getDeclaredConstructors().length > 0);
            }
        }
    }

}
