/*
 * Copyright 2026 Liquid Glass Patches contributors.
 * https://github.com/zyperrISHERE/Morphe-Liquid-glass
 *
 * This patch adds the SouthStar21 Instagram Liquid Glass extension
 * (extensions/glass.mpe) to the bundle.
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package io.github.zyperrishere.liquidglass

import app.morphe.patcher.patch.patch
import io.github.zyperrishere.liquidglass.shared.Constants.COMPATIBILITY_YOUTUBE

val glassExtensionPatch = patch(
    name = "SouthStar21 Instagram Liquid Glass extension",
    description = "Adds the SouthStar21 Instagram Liquid Glass extension (LiquidGlassLens, TouchRouter, shaders).",
    default = false
) {
    dependsOn(glassExtensionPatch)
    compatibleWith(COMPATIBILITY_YOUTUBE)
    extendWith("extensions/glass.mpe")
    execute {
        // Patch placeholder - instructions will be added when YouTube integration is implemented.
        // The patch is currently structural; the extension is wired via extendWith().
    }
}