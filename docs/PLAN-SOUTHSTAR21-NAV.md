# Implementation plan: SouthStar21-style Liquid Glass navigation for Morphe YouTube

Status: **plan only**. This document records the inspected sources, the reuse analysis,
and the integration plan. It does not claim that any fingerprint or runtime hook is
verified for YouTube 21.47.483, because the target APK is not available in this
environment.

## 1. Goal

Keep Morphe's official navigation-bar glass as the geometry and integration
foundation (floating capsule, tint, rim, shadow, moving selection indicator,
reuse of the app's native blurred background), and layer SouthStar21's
"southstar21 style" behaviour on top:

- Actual background refraction via AGSL shaders (`LENS_SHADER`,
  `DROP_SHADER` from SouthStar21), not a plain blur.
- A liquid selection drop that swells when a navigation icon is pressed and
  held, can be dragged between tabs, wobbles/stretches while dragged, and
  settles/glides to a tab on release.

Morphe's existing blur-only rendering must not be the final glass
implementation for the selection drop; refraction must be present on
supported devices (Android 13+ with AGSL support, plus a fallback).

## 2. Verified facts

### 2.1 Morphe side (verified against `MorpheApp/morphe-patches` at
`c564212082802fad67b60608d4615fbc3beea083`)

| Fact | Evidence |
|---|---|
| Official nav glass option key `morphe_navigation_bar_glass` (off by default) | `patches/src/main/kotlin/app/morphe/patches/youtube/layout/buttons/navigation/NavigationBarPatch.kt` |
| Official glass option settings: `morphe_navigation_bar_glass_opacity`, `_round`, `_edge`, `_bottom_margin`, `_height` | same file |
| `YouTubeGlassNavigationBar.apply(View)` installs a `GlassCapsuleDrawable` on the `pivot_bar` view; the app's background drawable is kept and set as the glass `appBackground` | `extensions/youtube/src/main/java/app/morphe/extension/youtube/patches/YouTubeGlassNavigationBar.java` |
| `CapsuleHost` contract: `getCapsule(Rect, RectF)`, `getSelectedTabView()`, `isOverDarkPlayer()`, `getCornerRadius(RectF)` | `YouTubeGlassNavigationBar.java` (`private static final class CapsuleHost implements GlassCapsuleDrawable.Host`) |
| Verified YouTube nav anchors: resource id `bottom_bar_container` in a method calling `View.addOnLayoutChangeListener`; resource id `pivot_bar`; `PivotBar.setSelected(int, boolean)` containing a `setSelected` call; `PivotBar.dispatchTouchEvent(MotionEvent)` | `patches/src/main/kotlin/app/morphe/patches/youtube/misc/navigation/Fingerprints.kt`, `.../youtube/layout/buttons/navigation/Fingerprints.kt` |
| The official `NavigationBarPatch` adds methods to `PivotBar` (`setTranslationY`, `setPadding`, `setPaddingRelative`); a replacement must not add the same methods | `patches/src/main/kotlin/app/morphe/patches/youtube/layout/buttons/navigation/NavigationBarPatch.kt` |
| Native YouTube nav blur (`frostedGlassRenderNode`, flag `45630927L`) must not be duplicated | `youtube/layout/buttons/navigation/Fingerprints.kt` |

### 2.2 SouthStar21 side (verified against `southstar21dev/southstar21-patches` at
`b5de90d960cf7bad0ee802950fa60186eb003a7c`)

| Fact | Evidence |
|---|---|
| `LiquidGlassLens` contains two AGSL shader source constants: `LENS_SHADER` and `DROP_SHADER` | `extensions/instagram/src/main/java/app/southstar21/extension/instagram/liquidglass/LiquidGlassLens.java` |
| `LiquidGlassLens` implements the press/drag/settle interaction: `onTouchEvent` (never a touch target), `beginPress`, `shouldStartDrag` (touch slop), `dragTo` (drop follows finger via `dragAnchor`, `lean` spring, rubber-band clamping), `endDrag` (snap to the tab nearest the drop, `glideThenOpen`), `release`, `deferTapOnOtherTab`, `glideThenOpen`/`openPending` (drop glides to the target tab and opens it), tab hit-testing (`tabAt`, `tabCenterX`, `centerOf`), Springs (`x`, `width`, `press`, `minimize`, `hold`, `rubber`, `dropScaleX/Y`, `squash`, `lean`, `glow`), tilt handling, `onContentScroll` (shrink on scroll) | same file |
| `TouchRouter` installs a `Window.Callback` proxy: the original gets `ACTION_DOWN`; if the lens claims the down, the gesture is taken over (drag start sends an `ACTION_CANCEL` to the original); taps/long presses still pass through unless the gesture becomes a drag | `extensions/instagram/src/main/java/app/southstar21/extension/instagram/liquidglass/TouchRouter.java` |
| SouthStar21 settings: `liquid_glass_southstar21_style` ("southstar21 style"), `liquid_glass_blur_radius`, `liquid_glass_refraction`, `liquid_glass_edge_colors` | `extensions/instagram/src/main/java/app/southstar21/extension/instagram/liquidglass/LiquidGlassNavBarPatch.java` |
| Licenses: SouthStar21 is GPLv3; AndroidLiquidGlass is Apache-2.0 (separate license file) | `LICENSE`, `LICENSES/AndroidLiquidGlass-Apache-2.0.txt` |

## 3. Reuse analysis

### 3.1 Reuse from Morphe (retain)

- `GlassCapsuleDrawable` and the `YouTubeGlassNavigationBar.CapsuleHost`
  geometry (capsule rect, corner radius, selected tab view, dark-player
  detection). The capsule shape, positioning, padding and existing
  navigation layout/click behaviour stay untouched.
- The app's own background drawable (native blur) as the glass
  `appBackground`; the lens draws over the same capsule, so no second
  backdrop/blur layer is created.
- The verified nav anchor fingerprints listed in §2.1 for the new hooks.

### 3.2 Reuse/adapt from SouthStar21 (GPL-3.0, with attribution)

Adapt (copy with attribution, preserving copyright headers, NOTICE, and
marking files as modified):

- `LiquidGlassLens.java` shader constants `LENS_SHADER` and `DROP_SHADER`
  (inline string constants).
- The `LiquidGlassLens` touch/interaction state machine
  (`beginPress`, `shouldStartDrag`, `dragTo`, `endDrag`, `release`,
  `deferTapOnOtherTab`, `glideThenOpen`, `openPending`, tab hit-testing,
  Springs, `step()` animation, tilt handling).
- `TouchRouter` (Window.Callback proxy installation).

Do not copy without attribution:

- `BackdropSampler`, `Siblings`, `SurfaceSnapshots` (they belong to the
  backdrop/blur pipeline; the plan reuses the app's native background
  instead, per the Morphe evidence).

### 3.3 YouTube-specific adaptations (assumption, falsifiable)

- The tab views are not yet identified for YouTube 21.47.483. The SouthStar21
  tab hit-testing (`tabAt`, `centerOf`, `tabCenterX`) must be re-pointed at
  the YouTube tab views, discovered from the `pivot_bar` container after
  the verified anchors are confirmed against the APK.
- The window touch interception point (SouthStar21 used
  `Window.Callback`) is unverified for YouTube; it must be confirmed
  against the YouTube window.

## 4. Implementation plan

Phase 1 - settings and conflict handling (no bytecode yet):

- Add add-on preferences (`morphe_addon_prefs.xml`) for:
  - `morphe_liquid_glass_southstar21_style` (master switch for the SouthStar21 style; default off),
  - `morphe_liquid_glass_blur_radius`,
  - `morphe_liquid_glass_refraction`,
  - `morphe_liquid_glass_edge_colors`,
  - and a key to disable the official glass's own selection indicator when the SouthStar21 style is on (to avoid two selection indicators on the same bar).
- Detect the official `morphe_navigation_bar_glass` setting from the
  `morphe_prefs` SharedPreferences file; when it is enabled, keep the
  official glass for geometry/background and suppress its own indicator
  only if the SouthStar21 style is also on.

Phase 2 - rendering layer (extension code):

- Port `LENS_SHADER` and `DROP_SHADER` (RuntimeShader, API 33+, with a
  painted fallback below API 33).
- Port the lens drawing: draw the app background inside the capsule (as
  `YouTubeGlassNavigationBar` does), then the lens shader over the drop
  shape, tint, rim and optical highlights; rainbow edge fringes where the
  shader supports them (edge colors setting).

Phase 3 - interaction layer:

- Adapt `TouchRouter` to the YouTube window (verify the window callback
  first).
- Adapt the `LiquidGlassLens` touch state machine to the YouTube tab views:
  press on the pill -> `beginPress`; move beyond touch slop ->
  `dragTo` (drop follows the finger via `dragAnchor`, `lean` spring,
  rubber band); release -> `endDrag` (snap to the nearest tab,
  `glideThenOpen`); taps/long presses pass through to YouTube.

Phase 4 - wiring and lifecycle:

- Hook the verified anchors (bottom bar container, pivot bar, tab
  selection via `PivotBar.setSelected(int, boolean)`) without adding
  methods to app classes.
- Respect all performance rules: no per-frame work, invalidate only on
  backdrop/layout/touch/animation change, release on detach, battery
  saver/reduced transparency fallbacks.

## 5. Explicitly missing (cannot be verified here)

- YouTube 21.47.483 APK: no fingerprints can be verified for any new
  YouTube integration point.
- JDK: no local Gradle build; CI only.
- YouTube tab view hierarchy and window touch dispatch: unverified.
- Any runtime test on a device.

Nothing below this section may be claimed as verified.

## 6. Expected compatibility risks

- The SouthStar21 interaction assumes taps, double taps and long
  presses on the tabs behave as before. The `TouchRouter` adaptation must
  preserve that (it only takes over a gesture once it becomes a drag).
- YouTube tab view hierarchy and the YouTube window touch dispatch are
  unverified; the tab hit-testing and the window proxy must be confirmed
  against the YouTube 21.47.483 APK before the interaction can be claimed.
- The official `morphe_navigation_bar_glass` must not double-draw its
  selection indicator when the SouthStar21 style is on.
- AGSL (`RuntimeShader`) is API 33+; below that the refraction shaders
  must fall back to the Morphe glass (tint, rim, shadow) without breaking.
- Battery: the SouthStar21 Springs run only while a press/drag is active
  or a settle is pending; no continuous animation loop.
