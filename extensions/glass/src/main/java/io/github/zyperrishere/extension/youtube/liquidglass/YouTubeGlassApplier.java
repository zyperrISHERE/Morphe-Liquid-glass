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

import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.os.Looper;
import android.view.View;

import java.util.WeakHashMap;

/**
 * Minimal YouTube bottom-navigation Liquid Glass surface.
 *
 * <p>This is the safe v1 surface: painted glass only (tint, sheen, specular rim) on every API
 * level. It deliberately does not record or blur the page behind the bar, so it cannot draw a
 * playing video surface twice or add a second full-screen render pass. If YouTube supplies its own
 * navigation-bar background (including its native Android 12+ frosted background), that drawable
 * is preserved and drawn inside the capsule under the glass tint.
 *
 * <p>The navigation bar's layout, touch targets, and children are never changed. Only its
 * background drawable is wrapped, and it is restored when the bar is detached.
 *
 * <p>Superseded by {@link YouTubeNavBarGlassController} which adds live settings, the
 * selection lens, and refraction support. This class remains as a safe fallback for
 * API levels where RenderEffect is unavailable.
 */
public final class YouTubeGlassApplier {

    private static final String PIVOT_BAR_ID = "pivot_bar";
    private static final int DEFAULT_OPACITY = 86;
    private static final int DEFAULT_TINT = 0;

    private static final Object LOCK = new Object();
    private static final WeakHashMap<View, Installation> INSTALLATIONS = new WeakHashMap<>();

    private YouTubeGlassApplier() {
    }

    /**
     * Defaults replaced by {@code LiquidGlassNavBarPatch} with the patch option values at patch
     * time. The methods remain separate so the patcher can replace only their return constants.
     */
    public static int defaultOpacity() {
        return DEFAULT_OPACITY;
    }

    public static int defaultTintColor() {
        return DEFAULT_TINT;
    }

    /**
     * Hook target called from YouTube's bottom-bar initializer with the bottom-bar container.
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
                applyToPivotBar(pivotBar);
            }
        } catch (Throwable ignored) {
            // A missing or changed view must never fail the host app.
        }
    }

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

    private static void applyToPivotBar(final View pivotBar) {
        synchronized (LOCK) {
            if (pivotBar.getBackground() instanceof GlassBackground) return;
        }

        Drawable original = pivotBar.getBackground();
        float density = pivotBar.getResources().getDisplayMetrics().density;
        int opacity = clamp(opacity100(defaultOpacity()), 20, 100);
        int tint = defaultTintColor();

        final GlassBackground glass = new GlassBackground(
                pivotBar, original, density, opacity / 100f, tint);

        int paddingLeft = pivotBar.getPaddingLeft();
        int paddingTop = pivotBar.getPaddingTop();
        int paddingRight = pivotBar.getPaddingRight();
        int paddingBottom = pivotBar.getPaddingBottom();

        synchronized (LOCK) {
            if (pivotBar.getBackground() instanceof GlassBackground) return;

            Installation installation = INSTALLATIONS.get(pivotBar);
            if (installation == null) {
                installation = new Installation();
                INSTALLATIONS.put(pivotBar, installation);
                pivotBar.addOnLayoutChangeListener(installation.layoutListener);
                pivotBar.addOnAttachStateChangeListener(installation.attachListener);
            }
            installation.original = original;
            pivotBar.setBackground(glass);
        }
        // setBackground may reset padding from the replacement drawable. Keep the app's layout.
        pivotBar.setPadding(paddingLeft, paddingTop, paddingRight, paddingBottom);
    }

    private static void restore(View pivotBar) {
        Installation installation;
        synchronized (LOCK) {
            installation = INSTALLATIONS.remove(pivotBar);
        }
        if (installation != null) {
            pivotBar.removeOnLayoutChangeListener(installation.layoutListener);
            pivotBar.removeOnAttachStateChangeListener(installation.attachListener);
        }
        if (!(pivotBar.getBackground() instanceof GlassBackground)) return;

        int paddingLeft = pivotBar.getPaddingLeft();
        int paddingTop = pivotBar.getPaddingTop();
        int paddingRight = pivotBar.getPaddingRight();
        int paddingBottom = pivotBar.getPaddingBottom();

        pivotBar.setBackground(installation == null ? null : installation.original);
        pivotBar.setPadding(paddingLeft, paddingTop, paddingRight, paddingBottom);
    }

    private static final class Installation {
        Drawable original;
        final View.OnLayoutChangeListener layoutListener;
        final View.OnAttachStateChangeListener attachListener;

        Installation() {
            layoutListener = new View.OnLayoutChangeListener() {
                @Override
                public void onLayoutChange(
                        View v, int left, int top, int right, int bottom,
                        int oldLeft, int oldTop, int oldRight, int oldBottom) {
                    // The app can replace the bar background on configuration or player changes.
                    if (!(v.getBackground() instanceof GlassBackground)) {
                        applyToPivotBar(v);
                    }
                }
            };
            attachListener = new View.OnAttachStateChangeListener() {
                @Override
                public void onViewAttachedToWindow(View v) {
                    if (!(v.getBackground() instanceof GlassBackground)) {
                        applyToPivotBar(v);
                    }
                }

                @Override
                public void onViewDetachedFromWindow(View v) {
                    restore(v);
                }
            };
        }
    }

    private static int opacity100(int value) {
        return Math.max(0, Math.min(100, value));
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static final class GlassBackground extends Drawable {

        private final View host;
        private final float density;
        private final float opacity;
        private final int tint;

        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint sheenPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path clipPath = new Path();
        private final RectF capsule = new RectF();
        private final RectF rimRect = new RectF();

        private Drawable appBackground;
        private Shader sheenShader;
        private int cachedFillColor;
        private boolean fillColorValid;
        private boolean cachedDark;

        GlassBackground(View host, Drawable appBackground, float density, float opacity, int tint) {
            this.host = host;
            this.appBackground = appBackground;
            this.density = density;
            this.opacity = opacity;
            this.tint = tint;
            rimPaint.setStyle(Paint.Style.STROKE);
            fillPaint.setStyle(Paint.Style.FILL);
            sheenPaint.setStyle(Paint.Style.FILL);
        }

        @Override
        protected void onBoundsChange(Rect bounds) {
            int width = bounds.width();
            int height = bounds.height();
            if (width <= 0 || height <= 0) {
                capsule.setEmpty();
                clipPath.reset();
                sheenShader = null;
                fillColorValid = false;
                return;
            }

            float insetH = Math.min(6f * density, width * 0.04f);
            float insetV = Math.min(4f * density, height * 0.12f);
            capsule.set(
                    bounds.left + insetH,
                    bounds.top + insetV,
                    bounds.right - insetH,
                    bounds.bottom - insetV);
            if (capsule.width() <= 0f || capsule.height() <= 0f) {
                capsule.set(bounds);
            }

            float radius = capsule.height() / 2f;
            clipPath.reset();
            clipPath.addRoundRect(capsule, radius, radius, Path.Direction.CW);

            sheenShader = null;
            fillColorValid = false;
        }

        @Override
        public void draw(Canvas canvas) {
            if (capsule.isEmpty()) return;

            boolean dark = isDarkMode();
            float radius = capsule.height() / 2f;

            int save = canvas.save();
            canvas.clipPath(clipPath);
            if (appBackground != null) {
                appBackground.setBounds(getBounds());
                appBackground.draw(canvas);
            }
            canvas.restoreToCount(save);

            if (!fillColorValid || cachedDark != dark) {
                cachedDark = dark;
                cachedFillColor = glassFillColor(dark);
                sheenShader = new LinearGradient(
                        0f,
                        capsule.top,
                        0f,
                        capsule.bottom,
                        new int[]{
                                Color.argb(dark ? 0x28 : 0x3A, 0xFF, 0xFF, 0xFF),
                                Color.argb(0, 0xFF, 0xFF, 0xFF),
                                Color.argb(0, 0xFF, 0xFF, 0xFF)
                        },
                        new float[]{0f, 0.48f, 1f},
                        Shader.TileMode.CLAMP);
                fillColorValid = true;
            }
            fillPaint.setColor(cachedFillColor);
            canvas.drawRoundRect(capsule, radius, radius, fillPaint);

            sheenPaint.setShader(sheenShader);
            canvas.drawRoundRect(capsule, radius, radius, sheenPaint);

            float stroke = Math.max(1f, 0.8f * density);
            rimPaint.setStrokeWidth(stroke);
            rimPaint.setColor(dark
                    ? Color.argb(0x66, 0xFF, 0xFF, 0xFF)
                    : Color.argb(0xCC, 0xFF, 0xFF, 0xFF));
            float half = stroke / 2f;
            rimRect.set(
                    capsule.left + half,
                    capsule.top + half,
                    capsule.right - half,
                    capsule.bottom - half);
            canvas.drawRoundRect(rimRect, Math.max(0f, radius - half), Math.max(0f, radius - half), rimPaint);
        }

        private boolean isDarkMode() {
            try {
                int mode = host.getResources().getConfiguration().uiMode
                        & Configuration.UI_MODE_NIGHT_MASK;
                return mode == Configuration.UI_MODE_NIGHT_YES;
            } catch (Throwable ignored) {
                return false;
            }
        }

        private int glassFillColor(boolean dark) {
            int r = dark ? 0x0C : 0xFA;
            int g = dark ? 0x0E : 0xFA;
            int b = dark ? 0x11 : 0xFC;

            int tintAlpha = Color.alpha(tint);
            if (tintAlpha > 0) {
                float mix = (dark ? 0.32f : 0.16f) * (tintAlpha / 255f);
                r = Math.round(r + (Color.red(tint) - r) * mix);
                g = Math.round(g + (Color.green(tint) - g) * mix);
                b = Math.round(b + (Color.blue(tint) - b) * mix);
            }

            int alpha = Math.round(255f * opacity);
            return Color.argb(alpha, r, g, b);
        }

        @Override
        public void setAlpha(int alpha) {
            // The glass opacity is controlled by the patch option.
        }

        @Override
        public void setColorFilter(ColorFilter colorFilter) {
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }

        @Override
        public boolean getPadding(Rect padding) {
            // Keep the navigation bar's own padding and touch targets intact.
            return false;
        }
    }
}
