/*
 * Copyright 2026 Liquid Glass Patches contributors.
 * https://github.com/zyperrISHERE/Morphe-Liquid-glass
 *
 * The bottom-bar fingerprint below is adapted from MorpheApp/morphe-patches
 * (patches/src/main/kotlin/app/morphe/patches/youtube/misc/navigation/Fingerprints.kt,
 * commit c564212082802fad67b60608d4615fbc3beea083), Copyright 2026 Morphe.
 * Modified for this project: the fingerprint is local to this independent bundle and the hook
 * calls the Liquid Glass extension instead of Morphe's extension.
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package io.github.zyperrishere.liquidglass

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.methodCall
import app.morphe.patcher.patch.patch
import app.morphe.patcher.resource.ResourceType
import app.morphe.patcher.resourceLiteral
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import io.github.zyperrishere.liquidglass.shared.Constants.COMPATIBILITY_YOUTUBE

private const val EXTENSION_CONTROLLER_CLASS =
    "Lio/github/zyperrishere/extension/youtube/liquidglass/YouTubeNavBarGlassController;"

/**
 * Verified against the upstream Morphe YouTube fingerprint source. The matching method reads
 * the bottom-bar container resource and attaches its layout-change listener.
 */
private object InitializeBottomBarContainerFingerprint : Fingerprint(
    name = "run",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    filters = listOf(
        resourceLiteral(ResourceType.ID, "bottom_bar_container"),
        methodCall(
            opcode = Opcode.INVOKE_VIRTUAL,
            smali = $$"Landroid/view/View;->addOnLayoutChangeListener(Landroid/view/View$OnLayoutChangeListener;)V"
        )
    )
)

val liquidGlassNavBarPatch = patch(
    name = "Liquid Glass navigation bar",
    description = "Applies a Liquid Glass surface to YouTube's bottom navigation bar " +
            "with live settings, selection lens, and optional blur/refraction. " +
            "All visual parameters are controlled from the Liquid Glass settings dialog.",
    default = false
) {
    compatibleWith(COMPATIBILITY_YOUTUBE)
    dependsOn(glassExtensionPatch)

    execute {
        // Optional hook: an unexpected app build skips the visual change instead of failing
        // the whole patch, per the repository's fail-safe interop rule.
        InitializeBottomBarContainerFingerprint.matchOrNull()?.let { match ->
            match.method.apply {
                val index = match.instructionMatches.last().index
                val containerRegister = getInstruction<FiveRegisterInstruction>(index).registerC

                addInstruction(
                    index,
                    "invoke-static { v$containerRegister }, " +
                            "$EXTENSION_CONTROLLER_CLASS->applyToView(Landroid/view/View;)V"
                )
            }
        }
    }
}
