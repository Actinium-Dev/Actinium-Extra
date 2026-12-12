/*
 * Copyright (c) 2026 Pepelys
 * Copyright (c) 2026 Sumire Labs
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package com.sumirelabs.celeritasextra.compat.pintonium;

import com.sumirelabs.celeritasextra.CeleritasExtraMod;

/** Loads the separately compiled Pintonium video settings adapter. */
public final class PintoniumOptionsAdapter {

    private PintoniumOptionsAdapter() {}

    public static void register() {
        try {
            Class.forName("com.sumirelabs.celeritasextra.compat.pintonium.PintoniumGuiIntegration")
                .getMethod("register").invoke(null);
            CeleritasExtraMod.LOGGER.info("Registered native Pintonium Extra settings pages");
        } catch (ReflectiveOperationException | LinkageError exception) {
            throw new IllegalStateException("Celeritas Extra requires a renderer with a supported video settings API",
                exception);
        }
    }

}
