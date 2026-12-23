/*
 * Copyright 2026 Liquid Glass Patches contributors.
 * https://github.com/zyperrISHERE/Morphe-Liquid-glass
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */
package io.github.zyperrishere.extension.youtube.liquidglass;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;

/**
 * Liquid Glass settings backed by SharedPreferences named {@code liquid_glass_prefs}.
 * All settings changes trigger {@link YouTubeNavBarGlassController#refreshFromSettings()}
 * to update the navigation bar appearance immediately.
 */
public final class LiquidGlassSettings {

    public static final String PREFERENCES = "liquid_glass_prefs";

    private static final String KEY_ENABLED = "enabled";
    private static final String KEY_FLOATING_PILL = "floating_pill";
    private static final String KEY_BLUR_RADIUS = "blur_radius";
    private static final String KEY_OPACITY = "opacity";
    private static final String KEY_CORNER_RADIUS = "corner_radius";
    private static final String KEY_LENS_ENABLED = "lens_enabled";
    private static final String KEY_SPECULAR_BORDER = "specular_border";
    private static final String KEY_TILT_LIGHT = "tilt_light";
    private static final String KEY_THEME_MODE = "theme_mode";

    private static SharedPreferences preferences;
    private static Context appContext;

    private LiquidGlassSettings() {
    }

    /**
     * Initialize settings with application context. Called once at app start.
     */
    public static void init(Context context) {
        if (preferences == null) {
            appContext = context.getApplicationContext();
            preferences = appContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE);
        }
    }

    private static SharedPreferences preferences() {
        if (preferences == null) {
            throw new IllegalStateException("LiquidGlassSettings.init() not called");
        }
        return preferences;
    }

    /**
     * Get application context, or null if not initialized.
     */
    public static Context contextOrNull() {
        try {
            if (appContext != null) return appContext;
            Context app = (Context) Class.forName("android.app.ActivityThread")
                    .getMethod("currentApplication").invoke(null);
            if (app != null) init(app);
            return appContext;
        } catch (Throwable ignored) {
            return null;
        }
    }

    /**
     * Register a listener for preference changes. The listener is held weakly.
     */
    public static void addChangeListener(SharedPreferences.OnSharedPreferenceChangeListener listener) {
        preferences().registerOnSharedPreferenceChangeListener(listener);
    }

    /**
     * Unregister a preference change listener.
     */
    public static void removeChangeListener(SharedPreferences.OnSharedPreferenceChangeListener listener) {
        preferences().unregisterOnSharedPreferenceChangeListener(listener);
    }

    /**
     * Whether Liquid Glass is enabled. Default: true.
     */
    public static boolean isEnabled() {
        return preferences().getBoolean(KEY_ENABLED, true);
    }

    public static void setEnabled(boolean enabled) {
        preferences().edit().putBoolean(KEY_ENABLED, enabled).apply();
        YouTubeNavBarGlassController.refreshFromSettings();
    }

    /**
     * Whether the pill floats above the bottom with margins. Default: true.
     */
    public static boolean isFloatingPill() {
        return preferences().getBoolean(KEY_FLOATING_PILL, true);
    }

    public static void setFloatingPill(boolean floating) {
        preferences().edit().putBoolean(KEY_FLOATING_PILL, floating).apply();
        YouTubeNavBarGlassController.refreshFromSettings();
    }

    /**
     * Blur radius in dp. Default: 24, range 0-40.
     */
    public static int getBlurRadius() {
        return clamp(preferences().getInt(KEY_BLUR_RADIUS, 24), 0, 40);
    }

    public static void setBlurRadius(int radius) {
        preferences().edit().putInt(KEY_BLUR_RADIUS, clamp(radius, 0, 40)).apply();
        YouTubeNavBarGlassController.refreshFromSettings();
    }

    /**
     * Glass opacity 0-100. Default: 72.
     */
    public static int getOpacity() {
        return clamp(preferences().getInt(KEY_OPACITY, 72), 20, 100);
    }

    public static void setOpacity(int opacity) {
        preferences().edit().putInt(KEY_OPACITY, clamp(opacity, 20, 100)).apply();
        YouTubeNavBarGlassController.refreshFromSettings();
    }

    /**
     * Corner radius in dp. Default: 28, range 8-40.
     */
    public static int getCornerRadius() {
        return clamp(preferences().getInt(KEY_CORNER_RADIUS, 28), 8, 40);
    }

    public static void setCornerRadius(int radius) {
        preferences().edit().putInt(KEY_CORNER_RADIUS, clamp(radius, 8, 40)).apply();
        YouTubeNavBarGlassController.refreshFromSettings();
    }

    /**
     * Whether the active tab lens effect is enabled. Default: true.
     */
    public static boolean isLensEnabled() {
        return preferences().getBoolean(KEY_LENS_ENABLED, true);
    }

    public static void setLensEnabled(boolean enabled) {
        preferences().edit().putBoolean(KEY_LENS_ENABLED, enabled).apply();
        YouTubeNavBarGlassController.refreshFromSettings();
    }

    /**
     * Whether the specular border (rim light) is enabled. Default: true.
     */
    public static boolean isSpecularBorder() {
        return preferences().getBoolean(KEY_SPECULAR_BORDER, true);
    }

    public static void setSpecularBorder(boolean enabled) {
        preferences().edit().putBoolean(KEY_SPECULAR_BORDER, enabled).apply();
        YouTubeNavBarGlassController.refreshFromSettings();
    }

    /**
     * Whether tilt-based rim lighting is enabled. Default: false.
     */
    public static boolean isTiltLight() {
        return preferences().getBoolean(KEY_TILT_LIGHT, false);
    }

    public static void setTiltLight(boolean enabled) {
        preferences().edit().putBoolean(KEY_TILT_LIGHT, enabled).apply();
        YouTubeNavBarGlassController.refreshFromSettings();
    }

    /**
     * Theme mode: "auto", "dark", or "light". Default: "auto".
     */
    public static String getThemeMode() {
        String mode = preferences().getString(KEY_THEME_MODE, "auto");
        return mode != null ? mode : "auto";
    }

    public static void setThemeMode(String mode) {
        if (!"auto".equals(mode) && !"dark".equals(mode) && !"light".equals(mode)) {
            mode = "auto";
        }
        preferences().edit().putString(KEY_THEME_MODE, mode).apply();
        YouTubeNavBarGlassController.refreshFromSettings();
    }

    /**
     * Determine if dark mode is active based on theme mode setting.
     */
    public static boolean isDarkMode() {
        String mode = getThemeMode();
        if ("dark".equals(mode)) return true;
        if ("light".equals(mode)) return false;
        Context ctx = contextOrNull();
        if (ctx == null) return false;
        int uiMode = ctx.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return uiMode == Configuration.UI_MODE_NIGHT_YES;
    }

    /**
     * Reset all settings to defaults.
     */
    public static void resetToDefaults() {
        preferences().edit()
                .putBoolean(KEY_ENABLED, true)
                .putBoolean(KEY_FLOATING_PILL, true)
                .putInt(KEY_BLUR_RADIUS, 24)
                .putInt(KEY_OPACITY, 72)
                .putInt(KEY_CORNER_RADIUS, 28)
                .putBoolean(KEY_LENS_ENABLED, true)
                .putBoolean(KEY_SPECULAR_BORDER, true)
                .putBoolean(KEY_TILT_LIGHT, false)
                .putString(KEY_THEME_MODE, "auto")
                .apply();
        YouTubeNavBarGlassController.refreshFromSettings();
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
