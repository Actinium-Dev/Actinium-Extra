/*
 * Copyright (c) 2026 DHJComical/Actinium-Dev
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package com.sumirelabs.celeritasextra.client.gui;

import java.util.Arrays;
import java.util.List;

import org.embeddedt.embeddium.impl.gui.framework.DrawContext;
import org.embeddedt.embeddium.impl.gui.framework.InteractionContext;
import org.embeddedt.embeddium.impl.gui.framework.TextComponent;
import org.embeddedt.embeddium.impl.util.Dim2i;
import org.taumc.celeritas.api.options.control.Control;
import org.taumc.celeritas.api.options.control.ControlElement;
import org.taumc.celeritas.api.options.structure.Option;

import com.sumirelabs.celeritasextra.compat.nothirium.VanillaExtraTextScreen;

import net.minecraft.client.Minecraft;

final class CeleritasListControl implements Control<String[]> {

    private final Option<String[]> option;
    private final String labelKey;
    private final List<String> defaults;

    CeleritasListControl(Option<String[]> option, String labelKey, String[] defaults) {
        this.option = option;
        this.labelKey = labelKey;
        this.defaults = List.of(defaults);
    }

    @Override
    public Option<String[]> getOption() {
        return option;
    }

    @Override
    public ControlElement<String[]> createElement(Dim2i dimensions) {
        return new ControlElement<>(option, dimensions) {

            @Override
            public void render(DrawContext context, int mouseX, int mouseY, float delta) {
                super.render(context, mouseX, mouseY, delta);
                var label = TextComponent.translatable("selectServer.edit");
                context.drawString(label, dim.getLimitX() - context.getStringWidth(label) - 6,
                    dim.getCenterY() - 4, 0xFFFFFFFF);
            }

            @Override
            public boolean mouseClicked(InteractionContext context, double mouseX, double mouseY, int button) {
                if (button != 0 || !option.isAvailable() || !dim.containsCursor(mouseX, mouseY))
                    return false;
                var mc = Minecraft.getMinecraft();
                mc.displayGuiScreen(new VanillaExtraTextScreen(mc.currentScreen, Translations.format(labelKey),
                    List.of(option.getValue()), defaults, entries -> {
                        var selected = entries.toArray(String[]::new);
                        if (!Arrays.equals(option.getValue(), selected))
                            option.setValue(selected);
                    }));
                context.playClickSound();
                return true;
            }

        };
    }

    @Override
    public int getMaxWidth() {
        return 70;
    }

}
