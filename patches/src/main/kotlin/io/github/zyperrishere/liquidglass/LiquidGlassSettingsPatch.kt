/*
 * Copyright 2026 Liquid Glass Patches contributors.
 * https://github.com/zyperrISHERE/Morphe-Liquid-glass
 *
 * This patch adds a "Liquid Glass" settings row to the Morphe settings screen
 * via the add-on preferences contract (morphe_addon_prefs.xml). Clicking the
 * row opens the {@code LiquidGlassSettingsSheet} dialog for live configuration.
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package io.github.zyperrishere.liquidglass

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.resourceFile
import app.morphe.patcher.patch.resourceXml
import com.android.tools.smali.dexlib2.AccessFlags
import io.github.zyperrishere.liquidglass.shared.Constants.COMPATIBILITY_YOUTUBE

private const val SETTINGS_SHEET_CLASS =
    "Lio/github/zyperrishere/extension/youtube/liquidglass/LiquidGlassSettingsSheet;"
private const val GOOGLE_API_ACTIVITY = "Lcom/google/android/gms/common/api/GoogleApiActivity;"
private const val ADD_ON_PREFS_FILE = "morphe_addon_prefs.xml"
private const val INTENT_DATA = "liquid_glass_settings"

/**
 * Verifies that GoogleApiActivity.onCreate exists in the target. The hook inserts
 * an early call to LiquidGlassSettingsSheet.showIfRequested() before the original
 * method body runs.
 */
private object GoogleApiActivityOnCreateFingerprint : Fingerprint(
    definingClass = GOOGLE_API_ACTIVITY,
    name = "onCreate",
    accessFlags = listOf(AccessFlags.PROTECTED),
    returnType = "V",
    parameters = listOf("Landroid/os/Bundle;")
)

val liquidGlassSettingsPatch = patch(
    name = "Liquid Glass settings",
    description = "Adds a Liquid Glass settings entry to the Morphe settings screen. " +
            "Clicking it opens a live settings dialog for blur, opacity, corner radius, " +
            "lens, specular border, tilt light, and theme mode.",
    default = false
) {
    compatibleWith(COMPATIBILITY_YOUTUBE)
    dependsOn(glassExtensionPatch)

    execute {
        // 1. Add string resources for the preference title and summary.
        resourceXml("res/values/strings.xml", copy = false).use { strings ->
            val root = strings.root
            fun ensureString(name: String, value: String) {
                val existing = root.children.firstOrNull { it.attribute("name") == name }
                if (existing == null) {
                    root.appendChild("string") {
                        setAttribute("name", name)
                        text = value
                    }
                }
            }
            ensureString("liquid_glass_title", "Liquid Glass")
            ensureString("liquid_glass_summary", "Customize the navigation bar glass effects")
        }

        // 2. Write the add-on preferences declaration. The official Morphe settings
        //    patch reads this file and merges our preference into its screens.
        //    Our single preference appears in the Morphe settings section.
        resourceFile(ADD_ON_PREFS_FILE, copy = false).use { file ->
            file.writeText(
                """
                <?xml version="1.0" encoding="utf-8"?>
                <morphe-add-on-preferences>
                    <screen>
                        <Preference
                            android:key="liquid_glass_settings"
                            android:title="@string/liquid_glass_title"
                            android:summary="@string/liquid_glass_summary">
                            <intent
                                android:data="$INTENT_DATA"
                                android:targetClass="com.google.android.gms.common.api.GoogleApiActivity"
                                android:targetPackage="com.google.android.youtube" />
                        </Preference>
                    </screen>
                </morphe-add-on-preferences>
                """.trimIndent()
            )
        }

        // 3. Hook GoogleApiActivity.onCreate to intercept the intent and show our dialog.
        //    The official Morphe settings patch also modifies this method, so we use
        //    matchOrNull to avoid a hard failure when the official patch is absent.
        GoogleApiActivityOnCreateFingerprint.matchOrNull()?.let { match ->
            match.method.apply {
                addInstruction(
                    0,
                    "invoke-static { p0 }, $SETTINGS_SHEET_CLASS->showIfRequested(Landroid/app/Activity;)Z"
                )
                addInstruction(
                    1,
                    "move-result v0"
                )
                addInstruction(
                    2,
                    "if-eqz v0, :not_ours"
                )
                addInstruction(
                    3,
                    "return-void"
                )
                addInstruction(
                    4,
                    ":not_ours"
                )
            }
        }
    }
}
