# References

All repositories were cloned read-only for research. No source code from them has been copied
into this repository yet. Commits are pinned so claims can be re-checked.

## Primary upstream

| Project | Pinned commit | License | Used for |
|---|---|---|---|
| [MorpheApp/morphe-patches](https://github.com/MorpheApp/morphe-patches) | `c564212082802fad67b60608d4615fbc3beea083` | GPLv3 + GPLv3 §7 terms ([NOTICE](https://github.com/MorpheApp/morphe-patches/blob/c564212082802fad67b60608d4615fbc3beea083/NOTICE)) | Glass system, fingerprints, settings, add-on contracts, YouTube targets |
| [MorpheApp/morphe-patcher](https://github.com/MorpheApp/morphe-patcher) | `d5edee55b45cc041eaaef686b82e2d5d502fa6cc` | GPLv3 | Patch/fingerprint/extension APIs and documentation |
| [MorpheApp/morphe-patches-library](https://github.com/MorpheApp/morphe-patches-library) | `2f57b25a39e9587fbc92000b92a6492304c06586` | GPLv3 | Shared extension infrastructure |
| [MorpheApp/morphe-patches-template](https://github.com/MorpheApp/morphe-patches-template) | `c15f7faa7e0695c96fd2130f0daf8e3a0b6820ca` | GPLv3 | Build scaffold, wrapper, project conventions |
| [MorpheApp/morphe-patches-gradle-plugin](https://github.com/MorpheApp/morphe-patches-gradle-plugin) | `28e7dde80ec20198e6d113ae1d6b0ec151739078` | GPLv3 + §7 name restriction ([LICENSE](https://github.com/MorpheApp/morphe-patches-gradle-plugin/blob/main/LICENSE)) | `buildAndroid`, bundle index, extension packaging |
| [MorpheApp/morphe-documentation](https://github.com/MorpheApp/morphe-documentation) | `b3bc4241033027a605f2b7582f188b41aa7f6778` | No license file observed | Developer setup and user documentation; reference only |

> The Gradle-plugin clone was made late in research; the local hash above is pinned so plugin
> behavior can be re-checked. The version required by the scaffold is
> `software.morphe.patches` **2.3.0**, as used by the template.
>
> The build scaffold in this repository is adapted from the template. In particular,
> `patches/src/main/kotlin/util/PatchListGenerator.kt` is copied from it and keeps the
> upstream copyright header. It is build tooling, not patch or extension runtime code.

## Key upstream files

### Glass and UI

- `patches/src/main/kotlin/app/morphe/patches/youtube/layout/buttons/navigation/NavigationBarPatch.kt`
- `patches/src/main/kotlin/app/morphe/patches/youtube/layout/buttons/navigation/Fingerprints.kt`
- `patches/src/main/kotlin/app/morphe/patches/youtube/layout/miniplayer/Fingerprints.kt`
- `patches/src/main/kotlin/app/morphe/patches/youtube/layout/hide/shorts/Fingerprints.kt`
- `patches/src/main/kotlin/app/morphe/patches/youtube/misc/toolbar/Fingerprints.kt`
- `patches/src/main/kotlin/app/morphe/patches/youtube/misc/toolbar/ToolbarHookPatch.kt`
- `patches/src/main/kotlin/app/morphe/patches/youtube/layout/player/buttons/Fingerprints.kt`
- `patches/src/main/kotlin/app/morphe/patches/youtube/layout/player/buttons/PlayerOverlayButtonsHookPatch.kt`
- `patches/src/main/kotlin/app/morphe/patches/youtube/shared/Fingerprints.kt`
- `patches/src/main/kotlin/app/morphe/patches/shared/layout/glassmenus/GlassMenusPatch.kt`
- `patches/src/main/kotlin/app/morphe/patches/youtube/layout/glassmenus/GlassMenusPatch.kt`
- `extensions/shared-youtube/library/src/main/java/app/morphe/extension/shared/ui/glass/GlassBackdrop.java`
- `extensions/shared-youtube/library/src/main/java/app/morphe/extension/shared/ui/glass/GlassCapsuleDrawable.java`
- `extensions/shared-youtube/library/src/main/java/app/morphe/extension/shared/patches/glassmenus/GlassMenusPatch.java`
- `extensions/shared-youtube/library/src/main/java/app/morphe/extension/shared/patches/glassmenus/AppBackdropDrawable.java`
- `extensions/shared-youtube/library/src/main/java/app/morphe/extension/shared/patches/glassmenus/BlurRegion.java`
- `extensions/youtube/src/main/java/app/morphe/extension/youtube/patches/NavigationBarPatch.java`
- `extensions/youtube/src/main/java/app/morphe/extension/youtube/patches/YouTubeGlassNavigationBar.java`
- `extensions/youtube/src/main/java/app/morphe/extension/youtube/patches/MinimalMiniplayerPatch.java`
- `extensions/reddit/src/main/java/app/morphe/extension/reddit/patches/GlassNavigationBarBlur.java`

### Contracts and settings

- `extensions/youtube/src/main/java/app/morphe/extension/youtube/addon/AddOnApi.java`
- `extensions/youtube/src/main/java/app/morphe/extension/youtube/addon/AddOnManager.java`
- `patches/src/main/kotlin/app/morphe/patches/youtube/misc/addon/AddOnSupport.kt`
- `patches/src/main/kotlin/app/morphe/patches/shared/misc/settings/SettingsPatch.kt`
- `extensions/shared-youtube/library/src/main/java/app/morphe/extension/shared/settings/SharedYouTubeSettings.java`
- `extensions/youtube/src/main/java/app/morphe/extension/youtube/settings/Settings.java`

### Compatibility

- `patches/src/main/kotlin/app/morphe/patches/youtube/shared/Constants.kt` — YouTube targets,
  signatures, minimum device SDKs.
- `patches-list.json` — generated patch catalog used by Morphe Manager.

## Liquid Glass references

| Project | Pinned commit | License | What was learned |
|---|---|---|---|
| [southstar21dev/southstar21-patches](https://github.com/southstar21dev/southstar21-patches) | `b5de90d960cf7bad0ee802950fa60186eb003a7c` | GPLv3; some files Apache-2.0 ([NOTICE](https://github.com/southstar21dev/southstar21-patches/blob/b5de90d960cf7bad0ee802950fa60186eb003a7c/NOTICE), `LICENSES/`) | AGSL refraction, downsampling, surface exclusion, invalidation policy, lightweight mode |
| [Kyant0/AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass) | referenced by southstar21 | Apache-2.0 (per southstar21 `LICENSES/AndroidLiquidGlass-Apache-2.0.txt`) | Lens/refraction and pressed-highlight concepts |
| [yesnt10/NuvioMobile-Enhanced](https://github.com/yesnt10/NuvioMobile-Enhanced) | `894499115fb1a69cd4bb34d6969a74832f0e5636` | GPLv3 | Compose/Haze visual proportions; floating pill nav; not directly reusable |
| [kushagrasinghx/BitChord](https://github.com/kushagrasinghx/BitChord) | `06b658585891248bb7dafa117000b22540a96673` | GPLv3 | Vendored Kyant0 backdrop; full vs lightweight glass; API 31 gate; top-bar pattern |

Specific files read:

- `southstar21-patches/extensions/youtubemusic/.../liquidglass/LiquidGlassDrawable.java`
- `.../liquidglass/LiquidGlassLens.java`
- `.../liquidglass/LiquidGlassController.java`
- `.../liquidglass/Siblings.java`
- `.../liquidglass/SurfaceSnapshots.java`
- `southstar21-patches/patches/.../youtubemusic/layout/liquidglass/LiquidGlassNavBarPatch.kt`
- `NuvioMobile-Enhanced/composeApp/src/commonMain/kotlin/com/nuvio/app/core/ui/NavigationBar.kt`
- `BitChord/app/src/main/java/com/music/bitchord/ui/components/LiquidGlass.kt`
- `BitChord/.../GlassNavBar.kt`, `FrostedTopBar.kt`, `TopFadeBlur.kt`
- `BitChord/.../backdrop/effects/Blur.kt`

## Platform documentation

- `RenderNode`: https://developer.android.com/reference/android/graphics/RenderNode
- `RenderEffect`: https://developer.android.com/reference/android/graphics/RenderEffect
- `RuntimeShader`: https://developer.android.com/reference/android/graphics/RuntimeShader
- `RuntimeShader` / AGSL guide: https://developer.android.com/develop/ui/views/graphics/agsl
- `PixelCopy`: https://developer.android.com/reference/android/view/PixelCopy
- `SurfaceView`: https://developer.android.com/reference/android/view/SurfaceView
- `TextureView`: https://developer.android.com/reference/android/view/TextureView
- `ViewTreeObserver.OnPreDrawListener`:
  https://developer.android.com/reference/android/view/ViewTreeObserver.OnPreDrawListener
- `ActivityManager.isLowRamDevice`:
  https://developer.android.com/reference/android/app/ActivityManager#isLowRamDevice()
- `Settings.Global.ANIMATOR_DURATION_SCALE`:
  https://developer.android.com/reference/android/provider/Settings.Global#ANIMATOR_DURATION_SCALE

## Morphe documentation

- Patcher introduction:
  https://github.com/MorpheApp/morphe-patcher/blob/d5edee55b45cc041eaaef686b82e2d5d502fa6cc/docs/1_patcher_intro.md
- Patch anatomy:
  https://github.com/MorpheApp/morphe-patcher/blob/d5edee55b45cc041eaaef686b82e2d5d502fa6cc/docs/2_2_patch_anatomy.md
- Fingerprinting:
  https://github.com/MorpheApp/morphe-patcher/blob/d5edee55b45cc041eaaef686b82e2d5d502fa6cc/docs/2_2_1_fingerprinting.md
- Patcher APIs:
  https://github.com/MorpheApp/morphe-patcher/blob/d5edee55b45cc041eaaef686b82e2d5d502fa6cc/docs/4_apis.md
- Project structure and conventions:
  https://github.com/MorpheApp/morphe-patcher/blob/d5edee55b45cc041eaaef686b82e2d5d502fa6cc/docs/3_structure_and_conventions.md
- Developer setup:
  https://github.com/MorpheApp/morphe-documentation/blob/b3bc4241033027a605f2b7582f188b41aa7f6778/docs/morphe-development/README.md
- Patches template:
  https://github.com/MorpheApp/morphe-patches-template
- Gradle plugin:
  https://github.com/MorpheApp/morphe-patches-gradle-plugin

## License obligations

- **Morphe code:** GPLv3 plus section 7 terms. Preserve `NOTICE`, identify modified versions,
  and do not use the Morphe name as the product name. This repository's [NOTICE](../NOTICE)
  preserves the upstream notice.
- **southstar21 code:** GPLv3. Files adapted from Kyant0 are Apache-2.0; retain the header and
  the Apache license text if any of that code is ported.
- **Nuvio / BitChord:** GPLv3. Their Compose code is reference only for this project. A port
  would be a derivative work and must be attributed and licensed accordingly.
- **Android documentation:** quoted sparingly; links are provided instead of copying.
- **Morphe documentation repository:** no license file was observed. Do not copy its text or
  code; link to it.

If a source's license cannot be confirmed, it must not be used.
