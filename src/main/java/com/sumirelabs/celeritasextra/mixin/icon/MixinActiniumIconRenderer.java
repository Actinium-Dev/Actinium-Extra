/*
 * Copyright (c) 2026 DHJComical/Actinium-Dev
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package com.sumirelabs.celeritasextra.mixin.icon;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.dhj.actinium.gui.rso.compat.GuiGraphicsExtractor;
import com.dhj.actinium.gui.svg.SvgIcon;
import com.sumirelabs.celeritasextra.Reference;

import net.minecraft.util.ResourceLocation;

import me.flashyreese.mods.reeses_sodium_options.client.gui.theme.IconRenderer;

@Mixin(value = IconRenderer.class, remap = false)
public abstract class MixinActiniumIconRenderer {

    @Unique private static final ResourceLocation celeritasExtra$logo = new ResourceLocation(Reference.MOD_ID,
        "icon.png");
    @Unique private static final SvgIcon celeritasExtra$icon = SvgIcon
        .create(new ResourceLocation(Reference.MOD_ID, "icon.svg"));

    @Inject(method = "renderIconWithSpacing", at = @At("HEAD"), cancellable = true)
    private static void celeritasExtra$drawIcon(GuiGraphicsExtractor graphics, ResourceLocation icon, int color,
        boolean monochrome, int x, int y, int height, int spacing, CallbackInfoReturnable<Integer> cir) {
        if (!celeritasExtra$logo.equals(icon))
            return;
        int size = height - 2 * spacing;
        graphics.blit(celeritasExtra$icon, x + spacing, y + spacing, size, size, 0xFFFFFFFF);
        cir.setReturnValue(height);
    }

}
