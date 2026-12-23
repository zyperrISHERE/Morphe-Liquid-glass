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
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.methodCall
import app.morphe.patcher.patch.colorOption
import app.morphe.patcher.patch.intOption
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.patch
import app.morphe.patcher.resource.ResourceType
import app.morphe.patcher.resourceLiteral
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import io.github.zyperrishere.liquidglass.shared.Constants.COMPATIBILITY_YOUTUBE

private const val EXTENSION_APPLIER_CLASS =
    "Lio/github/zyperrishere/extension/youtube/liquidglass/YouTubeGlassApplier;"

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
    description = "Applies a painted Liquid Glass surface to YouTube's bottom navigation bar " +
            "without changing its layout, touch targets, or children.",
    default = false
) {
    compatibleWith(COMPATIBILITY_YOUTUBE)
    dependsOn(glassExtensionPatch)

    val glassOpacityOption = intOption(
        key = "glassOpacity",
        default = 86,
        title = "Glass opacity",
        description = "Opacity of the painted glass background, from 20 to 100 percent. " +
                "The minimum keeps the bar readable at all times.",
        validator = { value -> value == null || value in 20..100 }
    )

    val glassTintOption = colorOption(
        key = "glassTint",
        default = "#00000000",
        title = "Glass tint",
        description = "Optional #RRGGBB or #AARRGGBB tint mixed into the glass. " +
                "Transparent (#00000000) means no tint.",
        validator = { value ->
            if (value.isNullOrBlank()) {
                true
            } else {
                val hex = value.trim().removePrefix("#")
                (hex.length == 6 || hex.length == 8) &&
                        hex.all { character -> character.isDigit() || character.lowercaseChar() in 'a'..'f' }
            }
        }
    )

    execute {
        val opacity = (glassOpacityOption.value ?: 86).coerceIn(20, 100)
        val tint = glassTintOption.colorInt ?: 0

        // Bake the patch options into the extension's default getters. These are read when
        // YouTube attaches the bottom navigation bar, so the values work without a runtime menu.
        replaceExtensionIntConstant("defaultOpacity", opacity)
        replaceExtensionIntConstant("defaultTintColor", tint)

        // Optional hook: an unexpected app build skips the visual change instead of failing the
        // whole patch, per the repository's fail-safe interop rule.
        InitializeBottomBarContainerFingerprint.matchOrNull()?.let { match ->
            match.method.apply {
                val index = match.instructionMatches.last().index
                val containerRegister = getInstruction<FiveRegisterInstruction>(index).registerC

                addInstruction(
                    index,
                    "invoke-static { v$containerRegister }, " +
                            "$EXTENSION_APPLIER_CLASS->applyToView(Landroid/view/View;)V"
                )
            }
        }
    }
}

private fun replaceExtensionIntConstant(methodName: String, value: Int) {
    val applier = mutableClassDefBy(EXTENSION_APPLIER_CLASS)
    val method = applier.methods.firstOrNull { method ->
        method.name == methodName && method.parameterTypes.isEmpty()
    } ?: return
    val implementation = method.implementation ?: return
    val instructions = implementation.instructions
    val constIndex = instructions.indexOfFirst { instruction ->
        instruction.opcode == Opcode.CONST_4 ||
                instruction.opcode == Opcode.CONST_16 ||
                instruction.opcode == Opcode.CONST
    }
    if (constIndex < 0) return

    val register = (instructions.elementAt(constIndex) as OneRegisterInstruction).registerA
    method.replaceInstruction(constIndex, "const v$register, $value")
}
