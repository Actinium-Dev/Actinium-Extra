/*
 * Copyright (c) 2026 Pepelys
 * Copyright (c) 2026 Sumire Labs
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package com.sumirelabs.celeritasextra.mixin.adaptive_sync;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.WrapWithCondition;
import com.sumirelabs.celeritasextra.compat.window.WindowCompat;

import net.minecraft.client.settings.GameSettings;

@Mixin(GameSettings.class)
public class MixinVsync {

    // Forge's LaunchWrapper excludes LWJGL classes from transformation.
    @WrapWithCondition(method = "setOptionValue", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/Display;setVSyncEnabled(Z)V", remap = false))
    private boolean celeritasExtra$useVanillaVsync(boolean enabled) {
        return !WindowCompat.applyAdaptiveVsync(enabled);
    }

}
