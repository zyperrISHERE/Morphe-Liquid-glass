/*
 * Copyright 2026 Liquid Glass Patches contributors.
 * https://github.com/zyperrISHERE/Morphe-Liquid-glass
 *
 * This patch adds the YouTube Liquid Glass extension
 * (extensions/glass.mpe, runtime package
 * io.github.zyperrishere.extension.youtube.liquidglass) to the bundle.
 *
 * The extension provides:
 *  - LiquidGlassDrawable: blurred/refracted glass background with painted fallback
 *  - LiquidGlassLens: animated selection droplet with spring physics
 *  - TouchRouter: window-level gesture interception for drag-to-select
 *  - TiltLight: device-tilt-driven rim glint
 *  - LiquidGlassSettings: SharedPreferences-backed live settings
 *  - YouTubeNavBarGlassController: lifecycle-aware attach/refresh for the pivot bar
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package io.github.zyperrishere.liquidglass

import app.morphe.patcher.patch.patch
import io.github.zyperrishere.liquidglass.shared.Constants.COMPATIBILITY_YOUTUBE

val glassExtensionPatch = patch(
    name = "YouTube Liquid Glass extension",
    description = "Adds the YouTube Liquid Glass extension (io.github.zyperrishere.extension.youtube.liquidglass: " +
            "LiquidGlassDrawable, LiquidGlassLens, TouchRouter, TiltLight, LiquidGlassSettings, " +
            "YouTubeNavBarGlassController).",
    default = false
) {
    compatibleWith(COMPATIBILITY_YOUTUBE)
    extendWith("extensions/glass.mpe")
    execute {
        // The extension is wired via extendWith(). The actual hooks are in
        // liquidGlassNavBarPatch and liquidGlassSettingsPatch.
    }
}
