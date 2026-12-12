# Compatibility

Compatibility is declared per patch. The tables below separate **verified upstream data** from
**this project's proposed support**. No compatibility claim in this document has been tested by
this project yet.

## YouTube versions

Source: `app/morphe/patches/youtube/shared/Constants.kt` in `MorpheApp/morphe-patches` at
commit `c564212`
([link](https://github.com/MorpheApp/morphe-patches/blob/c564212082802fad67b60608d4615fbc3beea083/patches/src/main/kotlin/app/morphe/patches/youtube/shared/Constants.kt)).

| YouTube version | APK minSdk | Upstream status | Proposed project status |
|---|---:|---|---|
| 21.47.483 | 29 | experimental | primary development target (adopted deliberately; upstream declaration verified only) |
| 21.46.524 | 29 | experimental | not claimed (unverified) |
| 21.45.90 | 29 | experimental | not claimed (unverified) |
| 21.35.448 | 29 | stable | not claimed (not independently verified) |
| 21.30.216 | 29 | stable | supported after verification |
| 21.28.208 | 29 | stable | supported after verification; last version with different miniplayers |
| 21.23.492 | 28 | stable | not planned for v1 |
| 20.26.46 | 26 | stable | not planned for v1 |

Notes:

- The upstream app entry is `com.google.android.youtube`, file type `APK_REQUIRED`, with two
  accepted APK signatures (Android 13+ and Android 7+). Users must patch the matching original
  APK; a split/APKM bundle is not accepted by this compatibility declaration.
- `minSdk` in the upstream table is the minimum Android API level the **APK build itself** declares
  (`minSdkVersion`), not the device's current Android version. The patcher logs a warning when a
  target's `minSdk` does not match the APK being patched.
  ([Patcher.kt](https://github.com/MorpheApp/morphe-patcher/blob/d5edee55b45cc041eaaef686b82e2d5d502fa6cc/src/main/kotlin/app/morphe/patcher/Patcher.kt))
- Version names alone are not enough for some releases: if multiple architectures share a
  version name with different version codes, a patch must declare `versionCodes`. No such
  restriction has been verified for the targets above.
- Experimental targets can change fingerprints without notice. Do not advertise them as
  supported before running the full test checklist.

**Decision:** target **21.47.483** first (adopted deliberately by the project owner; it is
upstream experimental). 21.35.448 is kept as a possible secondary target only if it is
independently verified, which has not happened. Do not advertise the other experimental targets
as supported before the full test checklist runs on them.

## Android API levels

| API | Android | Blur (`RenderEffect`) | AGSL refraction | Project behavior |
|---:|---|---|---|---|
| 26–30 | 8.0–11 | no | no | painted glass only: tint, sheen, rim, shadow |
| 31 | 12 | yes | no | blur; renew effect after recording; never record surfaces |
| 32 | 12L | yes | no | blur; same surface caution |
| 33 | 13 | yes | yes | blur + optional small-surface refraction |
| 34 | 14 | yes | yes | blur + optional small-surface refraction |
| 35+ | 15+ | yes | yes | blur + optional small-surface refraction; verify OEM behavior |

Important platform behavior:

- `RenderNode` + `RenderEffect` are the supported way to blur a recorded view hierarchy.
  `RenderEffect.createBlurEffect` and `createChainEffect` are API 31+.
- `RuntimeShader` / `RenderEffect.createRuntimeShaderEffect` are API 33+.
- `SurfaceView` pixels live in a separate layer. Drawing a surface into a second place can
  move it twice; upstream documents crashes on Android 12/13 during player movement.
- Android may disable cross-window blur during tunneled video playback and battery saver.
  Upstream's menu blur has a fallback that is nearly opaque.
- Hidden APIs used by upstream menu blur (`ViewRootImpl.createBackgroundBlurDrawable`,
  Samsung `semSetBlurInfo`) are not used by this project in v1.

## Device matrix

| Device class | Example | Expected profile | Status |
|---|---|---|---|
| Primary low-end | Samsung Galaxy A07 4G, Helio G99, 4 GB, 720×1600 | lightweight by default; refraction off until measured | not tested |
| Mid-range | Snapdragon 7-series / Dimensity 8000-class, 8 GB, 1080p | full profile allowed | not tested |
| Flagship | Snapdragon 8-series, 12 GB, 1440p | full profile | not tested |
| Emulator | Pixel API 31/33/35 | functional tests only; no performance claims | not tested |

The primary device is assumed to run Android 15 (API 35), because that is the launch platform
for the Galaxy A07 family. **This is an assumption, not verified.** If it runs Android 14 or
16, the API-level plan still applies; only the exact OEM blur behavior changes.

## OEM notes

- **Samsung / One UI:** upstream has a dedicated Samsung path for cross-window blur using
  `semSetBlurInfo`, and detects Samsung's window-blur support at runtime. This project's v1
  does not use it. One UI may also apply battery restrictions that affect frame pacing.
- **Pixel / AOSP:** closest to the documented Android behavior; use as the reference for
  RenderEffect and RuntimeShader correctness.
- **Xiaomi / HyperOS, Oppo / ColorOS, vivo / OriginOS:** not verified. Expect differences in
  background blur availability, battery saver, and GPU driver behavior.
- **Custom ROMs / MicroG:** out of scope for v1. Do not claim support.

## Fallback behavior

| Condition | Behavior |
|---|---|
| API < 31 | painted glass (tint + rim + sheen + shadow), no blur |
| API 31–32 | blur, no refraction |
| Refraction shader fails to compile | fall back to blur/tint, log once, keep the surface |
| Hardware canvas unavailable | painted glass |
| Battery saver | painted glass, or blur only if the user explicitly allows it |
| Low-RAM device (`ActivityManager.isLowRamDevice()`) | painted glass by default |
| Reduced transparency / high contrast | opaque tint, higher contrast rim |
| Surface/player present | painted glass; never record the video |
| Global surface cap reached | least important surface degrades to painted glass |
| Feature disabled | no listeners, no nodes, no visual change |

## Test checklist

Functional:

- [ ] App launches, signs in, opens Home, Subscriptions, Library, You.
- [ ] Feed scroll, tab switch, search, notifications, account switch.
- [ ] Watch page: play, pause, seek, scrub, queue, comments, share, save.
- [ ] Fullscreen enter/exit, rotation, PiP, background/return.
- [ ] Shorts: swipe, like, comment, share, remix, open channel.
- [ ] Live streams, premieres, 60 fps video, HDR if available.
- [ ] Dialogs, bottom sheets, flyouts, popups (upstream glass surfaces).
- [ ] Day/night switch, large font, display size, TalkBack.
- [ ] Battery saver on/off, low-RAM mode, reduced transparency.
- [ ] Feature off: visual parity with upstream.

Visual:

- [ ] No black/transparent holes where a surface was skipped.
- [ ] No double blur, double tint, or flicker during transitions.
- [ ] Rim/sheen consistent at 1x/1.5x/2x display densities.
- [ ] Text and icons readable over bright, dark, and busy backgrounds.
- [ ] No clipped shadows or rounded-corner artifacts at screen edges.

Performance:

- [ ] Frame-time trace for feed scroll, player open, Shorts swipe.
- [ ] Memory before/after 10 minutes of use; no growth per screen open/close.
- [ ] No continuous rendering when idle (GPU/CPU trace).
- [ ] Thermal/battery check over a 20-minute session.

## Known limitations (current)

- The bundle scaffold builds in CI (run `48970026887`), but no patch has been applied to a
  YouTube APK, so no compatibility declaration has been validated.
- The exact top-bar and player-control view hierarchies are not verified.
- The add-on preference merge has not been exercised by this project.
- The target device's Android version and OEM blur behavior are not verified.
- Patch ordering across independent bundles is not guaranteed and must not be assumed.
