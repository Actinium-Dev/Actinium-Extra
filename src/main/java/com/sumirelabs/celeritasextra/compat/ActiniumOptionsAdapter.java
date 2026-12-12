/*
 * Copyright (c) 2026 DHJComical/Actinium-Dev
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package com.sumirelabs.celeritasextra.compat;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.BiConsumer;

import com.dhj.actinium.render.frame.FramePacer;
import com.gtnewhorizons.angelica.glsm.GLStateManager;
import com.gtnewhorizons.angelica.glsm.backend.VSyncMode;
import com.sumirelabs.celeritasextra.Reference;
import com.sumirelabs.celeritasextra.client.CeleritasExtraClientMod;
import com.sumirelabs.celeritasextra.client.gui.CeleritasExtraGameOptions;
import com.sumirelabs.celeritasextra.client.gui.CeleritasExtraGameOptions.VerticalSyncOption;
import com.sumirelabs.celeritasextra.client.gui.Translations;
import com.sumirelabs.celeritasextra.compat.nothirium.ForgeExtraConfigElements;
import com.sumirelabs.celeritasextra.compat.nothirium.VanillaExtraTextScreen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraftforge.fml.client.config.IConfigElement;

import dhj.embeddedt.embeddium.api.OptionGUIConstructionEvent;
import dhj.embeddedt.embeddium.api.OptionGroupConstructionEvent;
import dhj.embeddedt.embeddium.api.options.OptionIdentifier;
import dhj.embeddedt.embeddium.api.options.control.ControlValueFormatter;
import dhj.embeddedt.embeddium.api.options.control.CyclingControl;
import dhj.embeddedt.embeddium.api.options.control.ExternalButtonControl;
import dhj.embeddedt.embeddium.api.options.control.SliderControl;
import dhj.embeddedt.embeddium.api.options.control.TickBoxControl;
import dhj.embeddedt.embeddium.api.options.structure.Option;
import dhj.embeddedt.embeddium.api.options.structure.OptionGroup;
import dhj.embeddedt.embeddium.api.options.structure.OptionImpl;
import dhj.embeddedt.embeddium.api.options.structure.OptionPage;
import dhj.embeddedt.embeddium.api.options.structure.OptionStorage;
import dhj.embeddedt.embeddium.api.options.structure.StandardOptions;
import dhj.embeddedt.embeddium.impl.gui.framework.TextComponent;

/** Exposes Extra's configuration through Actinium's RSO pages and controls. */
public final class ActiniumOptionsAdapter {

    private ActiniumOptionsAdapter() {}

    public static void register() {
        OptionGUIConstructionEvent.BUS.addListener(ActiniumOptionsAdapter::addPages);
        OptionGroupConstructionEvent.BUS.addListener(ActiniumOptionsAdapter::addAdaptiveVsync);
    }

    private static void addPages(OptionGUIConstructionEvent event) {
        var config = new ForgeExtraConfigElements(CeleritasExtraClientMod.options(), true);
        var storage = new OptionStorage<ForgeExtraConfigElements>() {

            @Override
            public ForgeExtraConfigElements getData() {
                return config;
            }
            @Override
            public void save() {
                config.apply();
            }

        };
        for (var category : config.categories()) {
            event.addPage(page(category, storage, (parent, entry) -> Minecraft.getMinecraft()
                .displayGuiScreen(new VanillaExtraTextScreen(parent, Translations.format(entry.getLanguageKey()),
                    strings(entry.getList()), strings(entry.getDefaults()), value -> {
                        var selected = value.toArray(String[]::new);
                        if (!Arrays.equals(entry.getList(), selected)) {
                            entry.set(selected);
                            storage.save();
                        }
                    }))));
        }
    }

    static OptionPage page(IConfigElement category, OptionStorage<?> storage,
        BiConsumer<GuiScreen, IConfigElement> editList) {
        var groups = new ArrayList<OptionGroup>();
        collect(category, "", category.getName(), storage, editList, groups);
        return new OptionPage(id(category.getName()), label(category), List.copyOf(groups));
    }

    private static void collect(IConfigElement category, String context, String path, OptionStorage<?> storage,
        BiConsumer<GuiScreen, IConfigElement> editList, List<OptionGroup> groups) {
        var group = OptionGroup.createBuilder().setId(id("group/" + path));
        boolean hasOptions = false;
        for (var entry : category.getChildElements()) {
            if (entry.isProperty() && entry.showInGui()) {
                group.add(option(entry, context, path + "/" + entry.getName(), storage, editList));
                hasOptions = true;
            }
        }
        if (hasOptions)
            groups.add(group.build());

        for (var entry : category.getChildElements()) {
            if (!entry.isProperty() && entry.showInGui()) {
                var name = ForgeExtraConfigElements.label(entry);
                collect(entry, context.isEmpty() ? name : context + " · " + name, path + "/" + entry.getName(),
                    storage, editList, groups);
            }
        }
    }

    private static Option<?> option(IConfigElement entry, String context, String path, OptionStorage<?> storage,
        BiConsumer<GuiScreen, IConfigElement> editList) {
        var name = context.isEmpty()
            ? label(entry)
            : TextComponent.literal(context + " · " + ForgeExtraConfigElements.label(entry));
        var tooltip = tooltip(entry);
        if (entry.isList()) {
            return builder(Void.class, storage, path, name, tooltip)
                .setBinding((ignored, value) -> {
                }, ignored -> null)
                .setControl(option -> new ExternalButtonControl(option, parent -> editList.accept(parent, entry),
                    TextComponent.translatable("selectServer.edit")))
                .build();
        }

        return switch (entry.getType()) {
            case BOOLEAN -> builder(boolean.class, storage, path, name, tooltip)
                .setBinding((ignored, value) -> entry.set(value),
                    ignored -> Boolean.parseBoolean(entry.get().toString()))
                .setDefaultValue(Boolean.parseBoolean(entry.getDefault().toString()))
                .setControl(TickBoxControl::new)
                .build();
            case INTEGER -> builder(int.class, storage, path, name, tooltip)
                .setBinding((ignored, value) -> entry.set(value), ignored -> Integer.parseInt(entry.get().toString()))
                .setDefaultValue(Integer.parseInt(entry.getDefault().toString()))
                .setControl(option -> new SliderControl(option, Integer.parseInt(entry.getMinValue().toString()),
                    Integer.parseInt(entry.getMaxValue().toString()), 1, ControlValueFormatter.number()))
                .build();
            case STRING -> {
                var values = entry.getValidValues();
                var labels = entry.getValidValuesDisplay();
                var names = Arrays.stream(labels == null ? values : labels).map(TextComponent::literal)
                    .toArray(TextComponent[]::new);
                yield builder(String.class, storage, path, name, tooltip)
                    .setBinding((ignored, value) -> entry.set(value), ignored -> entry.get().toString())
                    .setDefaultValue(entry.getDefault().toString())
                    .setControl(option -> new CyclingControl<>(option, values, names))
                    .build();
            }
            default -> throw new IllegalArgumentException("Unsupported Actinium option type for " + path);
        };
    }

    private static <S, T> OptionImpl.Builder<S, T> builder(Class<T> type, OptionStorage<S> storage, String path,
        TextComponent name, TextComponent tooltip) {
        return OptionImpl.createBuilder(type, storage)
            .setId(OptionIdentifier.create(Reference.MOD_ID, "option/" + path, type))
            .setName(name)
            .setTooltip(tooltip);
    }

    private static OptionIdentifier<Void> id(String path) {
        return OptionIdentifier.create(Reference.MOD_ID, path);
    }

    private static TextComponent label(IConfigElement entry) {
        var key = entry.getLanguageKey();
        return key != null && !key.isEmpty() && I18n.hasKey(key)
            ? TextComponent.translatable(key)
            : TextComponent.literal(entry.getName());
    }

    private static TextComponent tooltip(IConfigElement entry) {
        var key = entry.getLanguageKey();
        if (key != null && !key.isEmpty()) {
            var tooltipKey = Translations.tooltipKey(key);
            if (I18n.hasKey(tooltipKey))
                return TextComponent.translatable(tooltipKey);
        }
        String comment = entry.getComment();
        return TextComponent.literal(comment == null ? "" : comment);
    }

    private static List<String> strings(Object[] values) {
        return Arrays.stream(values).map(Object::toString).toList();
    }

    private static void addAdaptiveVsync(OptionGroupConstructionEvent event) {
        if (!event.getId().matches(StandardOptions.Group.WINDOW))
            return;
        var modes = VerticalSyncOption.getAvailableOptions();
        if (modes.length <= 2)
            return;
        event.getOptions()
            .replaceAll(option -> option.getId() != null && option.getId().matches(StandardOptions.Option.VSYNC)
                ? adaptiveVsync(modes)
                : option);
    }

    private static Option<VerticalSyncOption> adaptiveVsync(VerticalSyncOption[] modes) {
        var names = Arrays.stream(modes).map(VerticalSyncOption::getLocalizedName).map(TextComponent::literal)
            .toArray(TextComponent[]::new);
        return OptionImpl.createBuilder(VerticalSyncOption.class, new OptionStorage<CeleritasExtraGameOptions>() {

            @Override
            public CeleritasExtraGameOptions getData() {
                return CeleritasExtraClientMod.options();
            }
            @Override
            public void save() {
                getData().writeChanges();
            }

        }).setId(StandardOptions.Option.VSYNC.cast())
            .setName(TextComponent.translatable("options.vsync"))
            .setTooltip(TextComponent.translatable("celeritasextra.option.vsync.tooltip"))
            .setControl(option -> new CyclingControl<>(option, modes, names))
            .setBinding((options, mode) -> {
                GLStateManager.setVSyncMode(mode == VerticalSyncOption.OFF ? VSyncMode.OFF : VSyncMode.ON);
                VerticalSyncOption.apply(options, mode);
                FramePacer.invalidate();
            }, VerticalSyncOption::getCurrent)
            .setDefaultValue(VerticalSyncOption.ON)
            .build();
    }

}
