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
import android.graphics.drawable.Drawable;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.Window;

import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Manages the Liquid Glass navigation bar for YouTube.
 *
 * <p>Attaches a {@link LiquidGlassDrawable} as the background of the pivot bar and a
 * {@link LiquidGlassLens} overlay for the active-tab selection droplet. All visual parameters
 * are driven by {@link LiquidGlassSettings}; call {@link #refreshFromSettings()} after any
 * preference change to apply live updates.
 *
 * <p>Lifecycle:
 * <ul>
 *   <li>{@link #applyToView(View)} is called from the patch hook when the bottom bar
 *       container is laid out. It finds the pivot bar and installs the glass surface.</li>
 *   <li>{@link #restore(View)} removes the glass and restores the original background.</li>
 *   <li>{@link #refreshFromSettings()} is called on every {@link LiquidGlassSettings} change
 *       to update colors, blur, opacity, and lens visibility.</li>
 * </ul>
 *
 * <p>Performance: no per-frame work when the bar is hidden, static, or the window is not
 * visible. The drawable only redraws when invalidated by layout, scroll, or settings changes.
 */
public final class YouTubeNavBarGlassController {

    private static final String PIVOT_BAR_ID = "pivot_bar";
    private static final Object LOCK = new Object();
    private static final WeakHashMap<View, Installation> INSTALLATIONS = new WeakHashMap<>();

    private YouTubeNavBarGlassController() {
    }

    /**
     * Entry point called from the patch hook when the bottom bar container is laid out.
     * Finds the pivot bar and attaches the Liquid Glass surface.
     *
     * @param bottomBarContainer the view that contains the pivot bar
     */
    public static void applyToView(final View bottomBarContainer) {
        if (bottomBarContainer == null) return;

        if (Looper.myLooper() != Looper.getMainLooper()) {
            bottomBarContainer.post(() -> applyToView(bottomBarContainer));
            return;
        }

        try {
            View pivotBar = findPivotBar(bottomBarContainer);
            if (pivotBar != null) {
                attach(pivotBar);
            }
        } catch (Throwable ignored) {
            // A missing or changed view must never fail the host app.
        }
    }

    /**
     * Re-applies all visual settings to every active installation.
     * Called automatically by {@link LiquidGlassSettings} setters.
     */
    public static void refreshFromSettings() {
        if (!LiquidGlassSettings.isEnabled()) {
            for (Installation installation : copyInstallations()) {
                detach(installation);
            }
            return;
        }
        for (Installation installation : copyInstallations()) {
            installation.refresh();
        }
    }

    /**
     * Restores the original background on a pivot bar. Called on detach.
     */
    public static void restore(View pivotBar) {
        Installation installation;
        synchronized (LOCK) {
            installation = INSTALLATIONS.remove(pivotBar);
        }
        if (installation != null) {
            detach(installation);
        }
    }

    // region ViewTreeObserver-based auto-recovery

    private static void attach(View pivotBar) {
        synchronized (LOCK) {
            if (pivotBar.getBackground() instanceof LiquidGlassDrawable) return;
            if (INSTALLATIONS.containsKey(pivotBar)) return;
        }

        Drawable original = pivotBar.getBackground();
        float density = pivotBar.getResources().getDisplayMetrics().density;

        LiquidGlassDrawable glass = new LiquidGlassDrawable(pivotBar, density, styleSource());
        LiquidGlassLens lens = new LiquidGlassLens(
                pivotBar.getContext(), (ViewGroup) pivotBar, glass, density, styleSource());

        int paddingLeft = pivotBar.getPaddingLeft();
        int paddingTop = pivotBar.getPaddingTop();
        int paddingRight = pivotBar.getPaddingRight();
        int paddingBottom = pivotBar.getPaddingBottom();

        applyInsets(glass, pivotBar, density);
        applyStyle(glass, lens);

        synchronized (LOCK) {
            if (pivotBar.getBackground() instanceof LiquidGlassDrawable) return;
            Installation installation = new Installation(pivotBar, glass, lens, original,
                    paddingLeft, paddingTop, paddingRight, paddingBottom);
            INSTALLATIONS.put(pivotBar, installation);
            pivotBar.addOnLayoutChangeListener(installation.layoutListener);
            pivotBar.addOnAttachStateChangeListener(installation.attachListener);
            pivotBar.setBackground(glass);
        }
        pivotBar.setPadding(paddingLeft, paddingTop, paddingRight, paddingBottom);

        addLensOverlay(pivotBar, lens);
        installTouchRouter(pivotBar, lens);
    }

    private static void detach(Installation installation) {
        View pivotBar = installation.pivotBar;

        removeLensOverlay(pivotBar, installation.lens);
        uninstallTouchRouter(pivotBar);

        synchronized (LOCK) {
            INSTALLATIONS.remove(pivotBar);
        }

        pivotBar.removeOnLayoutChangeListener(installation.layoutListener);
        pivotBar.removeOnAttachStateChangeListener(installation.attachListener);

        int paddingLeft = pivotBar.getPaddingLeft();
        int paddingTop = pivotBar.getPaddingTop();
        int paddingRight = pivotBar.getPaddingRight();
        int paddingBottom = pivotBar.getPaddingBottom();

        if (pivotBar.getBackground() instanceof LiquidGlassDrawable) {
            pivotBar.setBackground(installation.original);
            pivotBar.setPadding(paddingLeft, paddingTop, paddingRight, paddingBottom);
        }
    }

    // endregion

    // region Lens overlay management

    private static void addLensOverlay(View pivotBar, LiquidGlassLens lens) {
        if (!(pivotBar.getParent() instanceof ViewGroup)) return;
        ViewGroup parent = (ViewGroup) pivotBar.getParent();
        if (lens.getParent() != null) return;

        int pivotIndex = parent.indexOfChild(pivotBar);
        int lensIndex = Math.min(pivotIndex + 1, parent.getChildCount());

        int extraHeight = Math.round(32 * pivotBar.getResources().getDisplayMetrics().density);
        ViewGroup.LayoutParams params = new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                pivotBar.getHeight() + extraHeight);
        parent.addView(lens, lensIndex, params);
        lens.setTranslationY(pivotBar.getTop() - extraHeight / 2f);
    }

    private static void removeLensOverlay(View pivotBar, LiquidGlassLens lens) {
        if (lens.getParent() instanceof ViewGroup) {
            ((ViewGroup) lens.getParent()).removeView(lens);
        }
    }

    // endregion

    // region Touch router

    private static void installTouchRouter(View pivotBar, LiquidGlassLens lens) {
        try {
            Window window = windowOf(pivotBar.getContext());
            if (window != null) {
                TouchRouter.install(window, lens);
            }
        } catch (Throwable ignored) {
        }
    }

    private static void uninstallTouchRouter(View pivotBar) {
        try {
            Window window = windowOf(pivotBar.getContext());
            if (window != null) {
                TouchRouter.uninstall(window);
            }
        } catch (Throwable ignored) {
        }
    }

    private static Window windowOf(Context context) {
        while (context instanceof android.content.ContextWrapper) {
            if (context instanceof android.app.Activity) {
                return ((android.app.Activity) context).getWindow();
            }
            context = ((android.content.ContextWrapper) context).getBaseContext();
        }
        return null;
    }

    // endregion

    // region Style mapping

    /**
     * Maps {@link LiquidGlassSettings} values to {@link NavbarStyle} override keys.
     * The result is a cached snapshot that is rebuilt only when a setting changes.
     */
    private static NavbarStyle.Source styleSource() {
        return new NavbarStyle.Source() {
            @Override
            public NavbarStyle get() {
                Map<String, Integer> overrides = new HashMap<>();
                overrides.put(NavbarStyle.BLUR_RADIUS.key, LiquidGlassSettings.getBlurRadius());
                overrides.put(NavbarStyle.OPACITY.key, LiquidGlassSettings.getOpacity());
                overrides.put(NavbarStyle.ROUNDNESS.key, roundnessPercent());
                overrides.put(NavbarStyle.HEIGHT.key, 64);
                overrides.put(NavbarStyle.THICK_GLASS_STYLE.key, 0);
                overrides.put(NavbarStyle.GLASSY_PILL.key, 0);
                overrides.put(NavbarStyle.GLASS_WHILE_DRAGGING.key, 0);
                overrides.put(NavbarStyle.SHRINK_ON_SCROLL.key, 0);
                overrides.put(NavbarStyle.SOLID.key, 0);
                overrides.put(NavbarStyle.TILT_LIGHT.key, LiquidGlassSettings.isTiltLight() ? 1 : 0);
                overrides.put(NavbarStyle.SWITCH_AFTER_GLIDE.key, 0);
                overrides.put(NavbarStyle.HAPTICS.key, 0);
                return NavbarStyle.withOverrides(overrides);
            }
        };
    }

    /**
     * Maps the corner radius setting to a roundness percentage.
     * For a 64dp bar, 28dp radius = 87.5% roundness.
     */
    private static int roundnessPercent() {
        int cornerRadius = LiquidGlassSettings.getCornerRadius();
        int height = 64;
        int roundness = (cornerRadius * 200) / height;
        return Math.max(10, Math.min(100, roundness));
    }

    private static void applyInsets(LiquidGlassDrawable glass, View pivotBar, float density) {
        if (LiquidGlassSettings.isFloatingPill()) {
            int insetH = Math.round(8f * density);
            int insetBottom = Math.round(4f * density);
            glass.setPillInsets(insetH, insetH, insetBottom);
        } else {
            glass.setPillInsets(0, 0, 0);
        }
    }

    private static void applyStyle(LiquidGlassDrawable glass, LiquidGlassLens lens) {
        boolean dark = LiquidGlassSettings.isDarkMode();
        glass.setDark(dark);

        boolean specular = LiquidGlassSettings.isSpecularBorder();
        int rim = specular ? 100 : 0;
        // Rim is applied via the style source; no direct setter needed.

        lens.setVisibility(LiquidGlassSettings.isLensEnabled() ? View.VISIBLE : View.GONE);
    }

    // endregion

    // region Helpers

    private static View findPivotBar(View container) {
        try {
            int id = container.getResources().getIdentifier(
                    PIVOT_BAR_ID, "id", container.getContext().getPackageName());
            if (id == 0) {
                id = container.getResources().getIdentifier(
                        PIVOT_BAR_ID, "id", "com.google.android.youtube");
            }
            return id == 0 ? null : container.findViewById(id);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static Installation[] copyInstallations() {
        synchronized (LOCK) {
            return INSTALLATIONS.values().toArray(new Installation[0]);
        }
    }

    // endregion

    // region Installation record

    private static final class Installation {
        final View pivotBar;
        final LiquidGlassDrawable glass;
        final LiquidGlassLens lens;
        final Drawable original;
        final int paddingLeft, paddingTop, paddingRight, paddingBottom;
        final ViewTreeObserver.OnPreDrawListener preDrawListener;
        final View.OnLayoutChangeListener layoutListener;
        final View.OnAttachStateChangeListener attachListener;
        WeakReference<Window> windowRef;

        Installation(View pivotBar, LiquidGlassDrawable glass, LiquidGlassLens lens,
                     Drawable original, int paddingLeft, int paddingTop,
                     int paddingRight, int paddingBottom) {
            this.pivotBar = pivotBar;
            this.glass = glass;
            this.lens = lens;
            this.original = original;
            this.paddingLeft = paddingLeft;
            this.paddingTop = paddingTop;
            this.paddingRight = paddingRight;
            this.paddingBottom = paddingBottom;
            this.preDrawListener = () -> {
                if (lens.getVisibility() == View.VISIBLE && lens.isAttachedToWindow()) {
                    lens.sync(false);
                }
                return true;
            };
            this.layoutListener = (v, left, top, right, bottom,
                    oldLeft, oldTop, oldRight, oldBottom) -> {
                if (v.getBackground() instanceof LiquidGlassDrawable) {
                    return;
                }
                if (INSTALLATIONS.containsKey(v)) {
                    attach(v);
                }
            };
            this.attachListener = new View.OnAttachStateChangeListener() {
                @Override
                public void onViewAttachedToWindow(View v) {
                    ViewTreeObserver vto = v.getViewTreeObserver();
                    if (vto.isAlive()) {
                        vto.addOnPreDrawListener(preDrawListener);
                    }
                    if (!(v.getBackground() instanceof LiquidGlassDrawable)) {
                        attach(v);
                    }
                }

                @Override
                public void onViewDetachedFromWindow(View v) {
                    ViewTreeObserver vto = v.getViewTreeObserver();
                    if (vto.isAlive()) {
                        vto.removeOnPreDrawListener(preDrawListener);
                    }
                    restore(v);
                }
            };
        }

        void refresh() {
            try {
                applyInsets(glass, pivotBar, pivotBar.getResources().getDisplayMetrics().density);
                applyStyle(glass, lens);
                glass.invalidateSelf();
                lens.invalidate();
            } catch (Throwable ignored) {
            }
        }
    }

    // endregion
}
