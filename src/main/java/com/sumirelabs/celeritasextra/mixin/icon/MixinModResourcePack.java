/*
 * Copyright (c) 2026 DHJComical/Actinium-Dev
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package com.sumirelabs.celeritasextra.mixin.icon;

import java.awt.image.BufferedImage;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.sumirelabs.celeritasextra.Reference;
import com.sumirelabs.celeritasextra.client.gui.ModIcon;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraftforge.fml.client.FMLFileResourcePack;
import net.minecraftforge.fml.client.FMLFolderResourcePack;
import net.minecraftforge.fml.common.FMLContainerHolder;

@Mixin(value = {FMLFileResourcePack.class, FMLFolderResourcePack.class}, remap = false)
public abstract class MixinModResourcePack implements FMLContainerHolder {

    @Inject(method = {"getPackImage", "func_110586_a"}, at = @At("HEAD"), cancellable = true)
    private void celeritasExtra$packImage(CallbackInfoReturnable<BufferedImage> cir) {
        if (!Reference.MOD_ID.equals(getFMLContainer().getModId()))
            return;
        // Forge fits square logos into a 65 GUI-pixel slot. Celeritas also reads this pack image.
        int pixels = 65 * new ScaledResolution(Minecraft.getMinecraft()).getScaleFactor();
        BufferedImage image = ModIcon.rasterize(pixels);
        if (image != null)
            cir.setReturnValue(image);
    }

}
