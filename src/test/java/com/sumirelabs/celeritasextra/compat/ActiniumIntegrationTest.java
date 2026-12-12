/*
 * Copyright (c) 2026 Pepelys
 * Copyright (c) 2026 Sumire Labs
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package com.sumirelabs.celeritasextra.compat;

import java.net.URLClassLoader;
import java.util.List;

import org.junit.jupiter.api.Test;

import net.minecraftforge.common.config.ConfigElement;
import net.minecraftforge.common.config.Property;
import net.minecraftforge.fml.client.config.ConfigGuiType;
import net.minecraftforge.fml.client.config.DummyConfigElement;
import net.minecraftforge.fml.client.config.DummyConfigElement.DummyCategoryElement;

import dhj.embeddedt.embeddium.api.options.OptionIdentifier;
import dhj.embeddedt.embeddium.api.options.control.CyclingControl;
import dhj.embeddedt.embeddium.api.options.control.SliderControl;
import dhj.embeddedt.embeddium.api.options.control.TickBoxControl;
import dhj.embeddedt.embeddium.api.options.structure.OptionStorage;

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
    void actiniumPageBindsNativeControlsAndKeepsEditsPendingUntilApply() {
        var enabled = new DummyConfigElement("enabled", true, ConfigGuiType.BOOLEAN, "") {

            @Override
            public String getComment() {
                return "";
            }

        };
        var count = new Property("count", "20", Property.Type.INTEGER);
        count.setDefaultValue("20");
        count.setMinValue(1);
        count.setMaxValue(50);
        count.setLanguageKey("");
        var mode = new DummyConfigElement("mode", "off", ConfigGuiType.STRING, "",
            new String[]{"off", "on"}) {

            @Override
            public String getComment() {
                return "";
            }

        };
        var category = new DummyCategoryElement("render", "", List.of(enabled, new ConfigElement(count),
            new DummyCategoryElement("advanced", "", List.of(mode))));
        var page = ActiniumOptionsAdapter.page(category, new OptionStorage<Object>() {

            @Override
            public Object getData() {
                return this;
            }
            @Override
            public void save() {}

        }, (parent, entry) -> fail("Expected native scalar controls"));

        assertEquals(OptionIdentifier.create("celeritasextra", "render"), page.getId());
        assertEquals(2, page.getGroups().size());
        assertInstanceOf(TickBoxControl.class, page.getOptions().get(0).getControl());
        var slider = assertInstanceOf(SliderControl.class, page.getOptions().get(1).getControl());
        assertInstanceOf(CyclingControl.class, page.getOptions().get(2).getControl());
        slider.getOption().setValue(45);
        assertEquals(20, count.getInt());
        slider.getOption().applyChanges();
        assertEquals(45, count.getInt());
        slider.getOption().resetToDefault();
        assertEquals(20, slider.getOption().getValue());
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
            for (String name : List.of("VanillaExtraTextScreen", "ForgeExtraConfigElements")) {
                Class<?> type = isolated.loadClass("com.sumirelabs.celeritasextra.compat.nothirium." + name);
                assertTrue(type.getDeclaredMethods().length > 0);
                assertTrue(type.getDeclaredConstructors().length > 0);
            }
        }
    }

}
