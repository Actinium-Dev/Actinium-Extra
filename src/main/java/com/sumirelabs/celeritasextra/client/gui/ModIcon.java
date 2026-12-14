/*
 * Copyright (c) 2026 DHJComical/Actinium-Dev
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package com.sumirelabs.celeritasextra.client.gui;

import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;

import com.github.weisj.jsvg.SVGDocument;
import com.github.weisj.jsvg.parser.LoaderContext;
import com.github.weisj.jsvg.parser.SVGLoader;
import com.github.weisj.jsvg.view.ViewBox;
import com.sumirelabs.celeritasextra.CeleritasExtraMod;
import com.sumirelabs.celeritasextra.Reference;

/** The bundled pack logo is immutable. Cache the last raster for repeated mod selections. */
public final class ModIcon {

    private static final SVGDocument DOCUMENT = load();
    private static BufferedImage cached;

    private ModIcon() {}

    private static SVGDocument load() {
        try (var stream = ModIcon.class.getResourceAsStream("/assets/" + Reference.MOD_ID + "/icon.svg")) {
            if (stream != null)
                return new SVGLoader().load(stream, null, LoaderContext.createDefault());
        } catch (IOException | RuntimeException e) {
            CeleritasExtraMod.LOGGER.warn("Could not load the SVG logo, using the PNG", e);
        }
        return null;
    }

    public static BufferedImage rasterize(int pixels) {
        if (DOCUMENT == null)
            return null;
        if (cached != null && cached.getWidth() == pixels)
            return cached;
        var image = new BufferedImage(pixels, pixels, BufferedImage.TYPE_INT_ARGB);
        var graphics = image.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            graphics.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            DOCUMENT.render(null, graphics, new ViewBox(pixels, pixels));
        } finally {
            graphics.dispose();
        }
        cached = image;
        return image;
    }

}
