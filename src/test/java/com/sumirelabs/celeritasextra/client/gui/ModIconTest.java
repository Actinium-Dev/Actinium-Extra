/*
 * Copyright (c) 2026 DHJComical/Actinium-Dev
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package com.sumirelabs.celeritasextra.client.gui;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ModIconTest {

    @Test
    void rendersTheBundledLogoAtTheRequestedScale() {
        for (int pixels : new int[]{65, 130}) {
            var image = ModIcon.rasterize(pixels);
            assertNotNull(image);
            assertEquals(pixels, image.getWidth());
            assertEquals(pixels, image.getHeight());
            assertEquals(0xFF87E8D1, image.getRGB(0, 0));
            assertEquals(0xFF0A2934, image.getRGB(pixels * 416 / 512, pixels * 183 / 512));
            assertSame(image, ModIcon.rasterize(pixels));
        }
    }

}
