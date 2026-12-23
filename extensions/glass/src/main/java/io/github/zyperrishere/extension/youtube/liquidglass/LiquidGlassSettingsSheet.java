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

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

/**
 * A programmatic settings dialog for all {@link LiquidGlassSettings} controls.
 * Shown from the "Liquid Glass" row in YouTube's native settings.
 *
 * <p>Every control writes through to {@link LiquidGlassSettings}, which in turn calls
 * {@link YouTubeNavBarGlassController#refreshFromSettings()} so the navigation bar
 * updates immediately while the dialog is open.
 */
public final class LiquidGlassSettingsSheet {

    private final Activity activity;
    private Dialog dialog;

    private final LinearLayout rootLayout;
    private final Switch enabledSwitch;
    private final Switch floatingPillSwitch;
    private final SeekBar blurSeekBar;
    private final SeekBar opacitySeekBar;
    private final SeekBar cornerSeekBar;
    private final Switch lensSwitch;
    private final Switch specularSwitch;
    private final Switch tiltSwitch;
    private final Button autoButton;
    private final Button darkButton;
    private final Button lightButton;
    private final TextView blurValue;
    private final TextView opacityValue;
    private final TextView cornerValue;

    private LiquidGlassSettingsSheet(Activity activity) {
        this.activity = activity;
        rootLayout = new LinearLayout(activity);
        rootLayout.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(16);
        rootLayout.setPadding(pad, pad, pad, pad);

        enabledSwitch = buildSectionSwitch(rootLayout, "Liquid Glass",
                "Enable the Liquid Glass navigation bar overlay",
                LiquidGlassSettings.isEnabled());
        enabledSwitch.setOnCheckedChangeListener((button, isChecked) ->
                LiquidGlassSettings.setEnabled(isChecked));

        floatingPillSwitch = buildSectionSwitch(rootLayout, "Floating pill",
                "Float the glass pill above the bottom edge with side margins",
                LiquidGlassSettings.isFloatingPill());
        floatingPillSwitch.setOnCheckedChangeListener((button, isChecked) ->
                LiquidGlassSettings.setFloatingPill(isChecked));

        blurSeekBar = new SeekBar(activity);
        opacitySeekBar = new SeekBar(activity);
        cornerSeekBar = new SeekBar(activity);
        blurValue = buildSliderRow(rootLayout, "Blur radius", "Frost depth behind the glass (dp)",
                0, 40, LiquidGlassSettings.getBlurRadius(), "dp");
        opacityValue = buildSliderRow(rootLayout, "Opacity", "How much of the bar is solid material",
                20, 100, LiquidGlassSettings.getOpacity(), "%");
        cornerValue = buildSliderRow(rootLayout, "Corner radius", "How round the pill ends are (dp)",
                8, 40, LiquidGlassSettings.getCornerRadius(), "dp");

        blurSeekBar.setMax(40);
        blurSeekBar.setProgress(LiquidGlassSettings.getBlurRadius());
        blurSeekBar.setOnSeekBarChangeListener(sliderChangeListener(blurValue, value -> {
            LiquidGlassSettings.setBlurRadius(value);
            blurValue.setText(value + " dp");
        }));

        opacitySeekBar.setMax(80);
        opacitySeekBar.setProgress(LiquidGlassSettings.getOpacity() - 20);
        opacitySeekBar.setOnSeekBarChangeListener(sliderChangeListener(opacityValue, value -> {
            int actual = value + 20;
            LiquidGlassSettings.setOpacity(actual);
            opacityValue.setText(actual + " %");
        }));

        cornerSeekBar.setMax(32);
        cornerSeekBar.setProgress(LiquidGlassSettings.getCornerRadius() - 8);
        cornerSeekBar.setOnSeekBarChangeListener(sliderChangeListener(cornerValue, value -> {
            int actual = value + 8;
            LiquidGlassSettings.setCornerRadius(actual);
            cornerValue.setText(actual + " dp");
        }));

        lensSwitch = buildSectionSwitch(rootLayout, "Selection lens",
                "Show the animated droplet on the selected tab",
                LiquidGlassSettings.isLensEnabled());
        lensSwitch.setOnCheckedChangeListener((button, isChecked) ->
                LiquidGlassSettings.setLensEnabled(isChecked));

        specularSwitch = buildSectionSwitch(rootLayout, "Specular border",
                "Draw the bright rim highlight around the glass edge",
                LiquidGlassSettings.isSpecularBorder());
        specularSwitch.setOnCheckedChangeListener((button, isChecked) ->
                LiquidGlassSettings.setSpecularBorder(isChecked));

        tiltSwitch = buildSectionSwitch(rootLayout, "Tilt light",
                "Move the rim glint with device tilt (requires sensor)",
                LiquidGlassSettings.isTiltLight());
        tiltSwitch.setOnCheckedChangeListener((button, isChecked) ->
                LiquidGlassSettings.setTiltLight(isChecked));

        String themeMode = LiquidGlassSettings.getThemeMode();
        LinearLayout themeRow = new LinearLayout(activity);
        themeRow.setOrientation(LinearLayout.HORIZONTAL);
        themeRow.setPadding(0, dp(12), 0, 0);

        autoButton = buildThemeButton(activity, "Auto");
        darkButton = buildThemeButton(activity, "Dark");
        lightButton = buildThemeButton(activity, "Light");

        themeButtonListener(autoButton, "auto");
        themeButtonListener(darkButton, "dark");
        themeButtonListener(lightButton, "light");
        updateThemeHighlight(themeMode);

        themeRow.addView(autoButton, themeWeight(0));
        themeRow.addView(darkButton, themeWeight(1));
        themeRow.addView(lightButton, themeWeight(2));
        rootLayout.addView(themeRow);

        Button resetButton = new Button(activity);
        resetButton.setText("Reset to defaults");
        resetButton.setAllCaps(false);
        resetButton.setMinHeight(dp(48));
        resetButton.setPadding(dp(12), 0, dp(12), 0);
        resetButton.setTextColor(Color.WHITE);
        resetButton.setElevation(0f);
        GradientDrawable resetBg = new GradientDrawable();
        resetBg.setCornerRadius(dp(8));
        resetBg.setColor(0x4DFFFFFF);
        resetButton.setBackground(resetBg);
        resetButton.setOnClickListener(v -> {
            LiquidGlassSettings.resetToDefaults();
            syncControls();
        });
        LinearLayout resetContainer = new LinearLayout(activity);
        resetContainer.setOrientation(LinearLayout.HORIZONTAL);
        resetContainer.setGravity(Gravity.END);
        resetContainer.setPadding(0, dp(12), 0, 0);
        resetContainer.addView(resetButton);
        rootLayout.addView(resetContainer);
    }

    /**
     * Build and show the settings dialog. Safe to call multiple times; existing dialog is dismissed first.
     */
    public static void show(Activity activity) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            activity.runOnUiThread(() -> show(activity));
            return;
        }
        LiquidGlassSettings.init(activity);
        new LiquidGlassSettingsSheet(activity).createAndShow();
    }

    /**
     * Called from the {@code GoogleApiActivity.onCreate} hook inserted by
     * {@code LiquidGlassSettingsPatch}. Returns {@code true} when the activity was
     * launched with our intent data ({@code liquid_glass_settings}) and the dialog
     * was shown. Returns {@code false} for any other launch, letting the original
     * activity code run.
     */
    public static boolean showIfRequested(android.app.Activity activity) {
        if (activity == null) return false;
        try {
            android.content.Intent intent = activity.getIntent();
            if (intent == null) return false;
            android.net.Uri data = intent.getData();
            if (data == null) return false;
            if (!"liquid_glass_settings".equals(data.toString())) return false;
            activity.getApplicationContext().getPackageName();
            show(activity);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private void createAndShow() {
        if (dialog != null && dialog.isShowing()) return;

        dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setTitle("Liquid Glass");

        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        scroll.setPadding(0, dp(12), 0, 0);
        scroll.addView(rootLayout, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        dialog.setContentView(scroll);

        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new GradientDrawable());
            window.getDecorView().setBackground(
                    makePanelBackground(activity, 0xF21C1E24));
            int height = Math.round(activity.getResources().getDisplayMetrics().heightPixels * 0.85f);
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, height);
            window.setDimAmount(0.6f);
        }

        dialog.setOnCancelListener(cancelled -> dialog.dismiss());
        dialog.show();
    }

    private void syncControls() {
        enabledSwitch.setChecked(LiquidGlassSettings.isEnabled());
        floatingPillSwitch.setChecked(LiquidGlassSettings.isFloatingPill());
        blurSeekBar.setProgress(LiquidGlassSettings.getBlurRadius());
        blurValue.setText(LiquidGlassSettings.getBlurRadius() + " dp");
        opacitySeekBar.setProgress(LiquidGlassSettings.getOpacity() - 20);
        opacityValue.setText(LiquidGlassSettings.getOpacity() + " %");
        cornerSeekBar.setProgress(LiquidGlassSettings.getCornerRadius() - 8);
        cornerValue.setText(LiquidGlassSettings.getCornerRadius() + " dp");
        lensSwitch.setChecked(LiquidGlassSettings.isLensEnabled());
        specularSwitch.setChecked(LiquidGlassSettings.isSpecularBorder());
        tiltSwitch.setChecked(LiquidGlassSettings.isTiltLight());
        updateThemeHighlight(LiquidGlassSettings.getThemeMode());
    }

    private void updateThemeHighlight(String mode) {
        highlightThemeButton(autoButton, "auto".equals(mode));
        highlightThemeButton(darkButton, "dark".equals(mode));
        highlightThemeButton(lightButton, "light".equals(mode));
    }

    private void themeButtonListener(Button button, String mode) {
        button.setOnClickListener(v -> LiquidGlassSettings.setThemeMode(mode));
    }

    private void highlightThemeButton(Button button, boolean active) {
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(8));
        bg.setColor(active ? 0xFF5E5CE6 : 0x33FFFFFF);
        button.setBackground(bg);
        button.setTextColor(active ? Color.WHITE : 0xB3FFFFFF);
    }

    private LinearLayout.LayoutParams themeWeight(int index) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.leftMargin = index == 0 ? 0 : dp(4);
        lp.rightMargin = index == 2 ? 0 : dp(4);
        return lp;
    }

    private Button buildThemeButton(Context context, String label) {
        Button button = new Button(context);
        button.setText(label);
        button.setAllCaps(false);
        button.setMinHeight(dp(40));
        button.setPadding(dp(12), 0, dp(12), 0);
        button.setElevation(0f);
        return button;
    }

    private TextView buildSliderRow(LinearLayout parent, String title, String subtitle,
                                    int min, int max, int value, String unit) {
        LinearLayout row = new LinearLayout(parent.getContext());
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(0, dp(8), 0, 0);

        LinearLayout headerRow = new LinearLayout(parent.getContext());
        headerRow.setOrientation(LinearLayout.HORIZONTAL);
        headerRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView titleView = new TextView(parent.getContext());
        titleView.setText(title);
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        titleView.setTextColor(0xFFFFFFFF);
        titleView.setTypeface(null, Typeface.BOLD);
        headerRow.addView(titleView, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView valueView = new TextView(parent.getContext());
        valueView.setText(value + " " + unit);
        valueView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        valueView.setTextColor(0xCCFFFFFF);
        headerRow.addView(valueView);

        parent.addView(headerRow);

        TextView subtitleView = new TextView(parent.getContext());
        subtitleView.setText(subtitle);
        subtitleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        subtitleView.setTextColor(0x99FFFFFF);
        parent.addView(subtitleView);

        return valueView;
    }

    private SeekBar.OnSeekBarChangeListener sliderChangeListener(TextView valueLabel,
                                                                  java.util.function.IntConsumer consumer) {
        return new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) {
                    consumer.accept(progress);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        };
    }

    private Switch buildSectionSwitch(LinearLayout parent, String title, String subtitle,
                                     boolean checked) {
        LinearLayout row = new LinearLayout(parent.getContext());
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(10), 0, 0);

        LinearLayout textColumn = new LinearLayout(parent.getContext());
        textColumn.setOrientation(LinearLayout.VERTICAL);

        TextView titleView = new TextView(parent.getContext());
        titleView.setText(title);
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        titleView.setTextColor(0xFFFFFFFF);
        textColumn.addView(titleView);

        TextView subtitleView = new TextView(parent.getContext());
        subtitleView.setText(subtitle);
        subtitleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        subtitleView.setTextColor(0x99FFFFFF);
        textColumn.addView(subtitleView);

        Switch sw = new Switch(parent.getContext());
        sw.setChecked(checked);
        sw.setElevation(0f);

        row.addView(textColumn, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(sw);

        parent.addView(row);
        return sw;
    }

    private GradientDrawable makePanelBackground(Context context, int color) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(dp(20));
        return bg;
    }

    private int dp(int value) {
        return Math.round(activity.getResources().getDisplayMetrics().density * value);
    }
}
