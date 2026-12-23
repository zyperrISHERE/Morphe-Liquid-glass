# Research findings

Research date: 2026-12-12. All source repositories were cloned read-only into a separate
workspace. No upstream patch or extension runtime code was copied into this repository; the
build scaffold and patch-list tooling are adapted and attributed.

## 1. Existing repository

- Repository: `https://github.com/zyperrISHERE/Morphe-Liquid-glass`
- Branch: `main`
- Initial commit: `2b27020` (`Initial commit`)
- Contents before this work: a single `README.md` containing `# Morphe-Liquid-glass`.
- Build, patches, extensions, tests, and CI: none.
- Remote was reachable for reads. Writes were **not** available with the provided token at the
  time of this phase (HTTP 403). See section 10.

## 2. Method and sources

Sources were inspected at pinned commits (full list in [REFERENCES.md](REFERENCES.md)):

1. `MorpheApp/morphe-patches` — the official patch bundle, including its glass system.
2. `MorpheApp/morphe-patcher` — patcher and fingerprint APIs, and documentation.
3. `MorpheApp/morphe-patches-library` — shared patch/extension library.
4. `MorpheApp/morphe-patches-template` — project scaffold and release conventions.
5. `MorpheApp/morphe-patches-gradle-plugin` — build tasks and bundle format.
6. `MorpheApp/morphe-documentation` — user/developer documentation.
7. `southstar21dev/southstar21-patches` — AGSL Liquid Glass for Instagram and YouTube Music.
8. `yesnt10/NuvioMobile-Enhanced` — Compose glass UI reference.
9. `kushagrasinghx/BitChord` — Compose liquid-glass UI reference.
10. Android platform documentation for `RenderNode`, `RenderEffect`, `RuntimeShader`,
    `SurfaceView`, and `PixelCopy`.

The BitChord repository initially failed to clone twice with
`fatal: fetch-pack: invalid index-pack output` and missing temporary pack files. A blobless,
no-checkout clone with `GIT_LFS_SKIP_SMUDGE=1` succeeded, after which individual files were
read with `git show`. This is recorded so future work does not repeat the failure.

## 3. What the official bundle already does

### 3.1 Glass inventory

| Feature | Implementation | Default | Notes |
|---|---|---|---|
| Glass navigation bar | `NavigationBarPatch` + `YouTubeGlassNavigationBar` + `GlassCapsuleDrawable` | off (`morphe_navigation_bar_glass`) | Floating capsule; keeps YouTube's own blurred background instead of adding a second one |
| Glass menus | `shared/layout/glassmenus/GlassMenusPatch` + `youtube/.../GlassMenusPatch` | on (Android 12+) | Bottom sheets, dialogs, flyouts, list popups, add-to-playlist |
| Glass miniplayer | `MinimalMiniplayerPatch` + `GlassCapsuleDrawable` | on (`morphe_miniplayer_glass`) | Capsule miniplayer; shares the navigation glass style |
| Reddit glass top/nav bar | `extensions/reddit/.../GlassNavigationBarBlur` | app-specific | Records page/feed into render nodes; useful top-bar reference |

Evidence paths (pinned):

- `patches/src/main/kotlin/app/morphe/patches/youtube/layout/buttons/navigation/NavigationBarPatch.kt`
- `extensions/youtube/src/main/java/app/morphe/extension/youtube/patches/NavigationBarPatch.java`
- `extensions/youtube/src/main/java/app/morphe/extension/youtube/patches/YouTubeGlassNavigationBar.java`
- `extensions/shared-youtube/library/src/main/java/app/morphe/extension/shared/ui/glass/GlassCapsuleDrawable.java`
- `extensions/shared-youtube/library/src/main/java/app/morphe/extension/shared/ui/glass/GlassBackdrop.java`
- `patches/src/main/kotlin/app/morphe/patches/youtube/layout/buttons/navigation/Fingerprints.kt`
- `patches/src/main/kotlin/app/morphe/patches/youtube/misc/navigation/Fingerprints.kt`
- `patches/src/main/kotlin/app/morphe/patches/youtube/layout/buttons/navigation/NavigationBarPatch.kt` (settings keys)
- `extensions/shared-youtube/library/src/main/java/app/morphe/extension/shared/patches/glassmenus/GlassMenusPatch.java`
- `extensions/shared-youtube/library/src/main/java/app/morphe/extension/shared/patches/glassmenus/AppBackdropDrawable.java`
- `extensions/shared-youtube/library/src/main/java/app/morphe/extension/shared/patches/glassmenus/BlurRegion.java`
- `extensions/reddit/src/main/java/app/morphe/extension/reddit/patches/GlassNavigationBarBlur.java`

Settings keys verified in `SharedYouTubeSettings.java` and YouTube `Settings.java`:

- `morphe_glass_menus`, `morphe_glass_menus_opacity`, `morphe_glass_menus_blur`,
  `morphe_glass_menus_dim`
- `morphe_navigation_bar_glass`, `morphe_navigation_bar_glass_opacity`,
  `morphe_navigation_bar_glass_round`, `..._edge`, `..._bottom_margin`, `..._height`,
  `..._width`, `..._button_spacing`
- `morphe_miniplayer_glass`

### 3.2 YouTube has its own navigation blur

Fingerprints in `youtube/layout/buttons/navigation/Fingerprints.kt` contain the string
`frostedGlassRenderNode` and feature flag `45630927L`, documented as the "blurred, translucent
background of the navigation bar". The official patch toggles/reuses that background; it does
not add a duplicate layer.

**Implication:** a new project that adds another nav blur would create double blur, extra GPU
work, and inconsistent behavior. The navigation bar is out of scope for v1.

### 3.3 Reusable engineering patterns

From `GlassBackdrop`:

- Record views into a `RenderNode`, blur with `RenderEffect.createChainEffect(colorFilter,
  blur)`.
- Frosted color matrix: saturation 1.5, brightness +15.
- Skip `SurfaceView`/`TextureView`; Android 12/13 crash when a player surface is drawn into two
  places while it moves.
- Nested-recording guard; reuse cached blur or fill the base color.
- Android 12 needs the render effect renewed after each recording.
- Hash the copied state of surfaces' ancestor subtrees to avoid unnecessary redraws.

From `southstar21`:

- `DOWNSAMPLE = 2` (refraction) and `LIGHT_DOWNSAMPLE = 4` (lightweight); record small, scale
  up when drawing.
- Refraction in its own `RenderNode`; chaining after blur breaks shader coordinates.
- `RenderEffect.createRuntimeShaderEffect(shader, "content")`.
- Shader computes rounded-rect SDF coverage, so no separate clip node.
- Backdrop area limited to the pill plus margin, not the whole page.
- Explicit invalidation: moving/touch/layout/position change, plus a once-per-second fallback.
- `Siblings` manually traverses subtrees containing a `SurfaceView` and leaves the surface out.
- Optional `PixelCopy` snapshots for video holes; warns that some surfaces return "no data".
- Lightweight mode does not blur on Android 12/13 while the player can move; it blurs on
  Android 14+.

From `Reddit GlassNavigationBarBlur`:

- Separate nodes for the page, feed, top bar, and button blurs.
- The top bar is part of the page, so it blurs a separate feed recording.
- Render nodes reference page display lists; the blur stays current while the page scrolls.

### 3.4 Cross-window and hidden APIs

`BlurRegion` uses `View.getViewRootImpl()` and
`ViewRootImpl.createBackgroundBlurDrawable()` through `HiddenApiBypass`, plus Samsung's
`semSetBlurInfo` path. It detects when Android has disabled cross-window blur (battery saver,
tunneled video) and falls back to a nearly opaque menu.

**Decision:** v1 does not depend on hidden APIs or Samsung-specific blur. The official menu
patch keeps that responsibility.

### 3.5 Add-on and settings contracts

- Bundles load in separate class loaders; cross-bundle references are not possible at patch
  time.
- The official bundle declares `AddOnApi` and `AddOnManager` as a public contract for
  third-party add-on bundles.
- An add-on inserts a registration call into `AddOnManager.registerAddOns()`; the first hook
  triggers loading.
- An add-on can declare preferences in `morphe_addon_prefs.xml`; the official settings patch
  merges them into `morphe_prefs*.xml` and deletes the file.
- Morphe Manager Expert mode applies multiple sources together; southstar21 documents this as
  a requirement for its YouTube Music glass.

**Implication:** the add-on model is the lowest-risk path for settings and player hooks. It
still needs a real end-to-end test.

### 3.6 Verified navigation anchors

Evidence: upstream `patches/src/main/kotlin/app/morphe/patches/youtube/misc/navigation/Fingerprints.kt`
and `patches/src/main/kotlin/app/morphe/patches/youtube/layout/buttons/navigation/Fingerprints.kt`.

- Resource id `bottom_bar_container` in a method that calls `View.addOnLayoutChangeListener`
  (`InitializeBottomBarContainerFingerprint`).
- Resource id `pivot_bar` (from `NavigationBarPatch.java`, `PIVOT_BAR`).
- `PivotBar.setSelected(int, boolean)` containing a `setSelected` call
  (`PivotBarButtonsViewSetSelectedFingerprint`).
- `PivotBar.dispatchTouchEvent(MotionEvent)` (`PivotBarDispatchTouchEventFingerprint`).

These anchors exist in upstream source. No runtime hook uses them yet: the bytecode injection
technique (where and how to insert the hook calls) cannot be verified without the target APK,
and the project rule requires evidence before any integration point is implemented. The
proposed runtime hook design (hook the bottom bar container, the tab selection, and touches
without adding methods to app classes) is documented as a proposal only, not as implemented.

## 4. Nuvio Enhanced findings

Repository: `yesnt10/NuvioMobile-Enhanced` (GPLv3), pinned at `8944991`.

- Compose Multiplatform app.
- Uses `dev.chrisbanes.haze:haze:1.7.2` for background blur.
- Navigation bar: floating pill, `hazeEffect` with `blurRadius = 24.dp`, translucent fill
  `Color(0xFF1C1C1E).copy(alpha = 0.55f)` over blur and `0.82f` without it, fully rounded
  shape, content labels that collapse with scroll.
- Other surfaces use larger radii (36 dp for poster overlay, 56 dp in a tablet layout).
- `hazeSource` is applied to the content behind each glass surface.

Source:
`composeApp/src/commonMain/kotlin/com/nuvio/app/core/ui/NavigationBar.kt` (lines around
117–140), `.../PosterZoomActionOverlay.kt`, `.../streams/StreamsTabletLayout.kt`.

**Reusability:** none directly. Haze is a Compose modifier that samples Compose content; YouTube
is a View/Litho app patched at the bytecode level. Nuvio is useful for visual proportions,
translucency values, and the floating-pill pattern only.

## 5. BitChord findings

Repository: `kushagrasinghx/BitChord` (GPLv3), pinned at `06b6585`.

- Compose app. Uses Haze `1.3.1` plus a **vendored** `Kyant0/backdrop` renderer under
  `com.music.bitchord.ui.components.backdrop` (Apache-2.0 per its header and the repository's
  attribution).
- `LiquidGlass.kt` documents the split:
  - full `liquidGlass`: backdrop sampling, blur, lens/refraction, highlight/rim, shadow;
  - `lightweightLiquidGlass`: fill + highlight/rim only, no lens;
  - `rimOnly`: keeps a control's own fill and draws only the directional highlight.
- `isGlassSupported()` requires `Build.VERSION.SDK_INT >= S` (API 31) for `RenderEffect` on a
  `RenderNode`.
- `GlassNavBar.kt` applies a glass modifier per surface; the selection pill is a separate
  layer that refracts the glass beneath it.
- `FrostedTopBar.kt` and `TopFadeBlur.kt` show the frosted top-bar pattern.
- The vendored backdrop adds a resolution scale for cheaper rendering.

Source:
`app/src/main/java/com/music/bitchord/ui/components/LiquidGlass.kt`,
`.../GlassNavBar.kt`, `.../FrostedTopBar.kt`, `.../backdrop/effects/Blur.kt`.

**Reusability:** the Compose code is not directly usable. The architecture is a strong
validation of the proposed layers (blur + lens + highlight + lightweight fallback) and of the
API 31 gate.

## 6. Feasibility assessment

**Rendering is feasible.** The View-level techniques are proven by two independent projects:
official Morphe (navigation/menus/miniplayer) and southstar21 (AGSL refraction, downsampling,
surface exclusion). A bounded Java engine can reproduce the same pipeline for new surfaces.

**The main uncertainty is not rendering; it is view-tree anchoring.** The exact top app bar,
player controls container, and Shorts action rail are not identified by the upstream
fingerprints that were inspected. These require static analysis of the exact YouTube target
before any patch can be written. Guessing would violate the project's evidence rules.

**Performance is plausible but unmeasured.** Small surfaces at 1/2–1/4 resolution should be
affordable on a Helio G99. Fullscreen blur or fullscreen AGSL is not affordable and is
excluded. The design must be validated with frame-time and memory traces on the primary
device.

**Compatibility is manageable** with an API-level fallback ladder and a master switch. The
riskiest platform path (drawing a video surface twice) is avoided entirely.

## 7. Verified integration points

| Point | Evidence | Use |
|---|---|---|
| `PivotBar` class descriptor | `PIVOT_BAR_CLASS` in navigation `Fingerprints.kt` | Navigation bar anchor (upstream, not ours) |
| Native nav blur | `frostedGlassRenderNode`, flag `45630927L` | Do not duplicate |
| Toolbar button hook | `ToolBarButtonFingerprint` + `ToolbarHookPatch` | Candidate top-bar ancestor discovery |
| Fullscreen button | `ExploderUIFullscreenButtonFingerprint` (`fullscreen_button`, `time_bar_live_label`) | Candidate player-controls ancestor discovery |
| Seekbar | `SeekbarFingerprint` (`timed_markers_width`) and `SeekbarOnDrawFingerprint` | Seekbar `onDraw` candidate |
| Shorts bottom bar | `ShortsBottomBarContainerFingerprint` (`r_pfvc`, `bottom_bar_container`) | Shorts bottom-bar anchor |
| Miniplayer controller | `miniplayerControllerType()` via `MiniplayerRectDragFieldsNameFingerprint` | Upstream, not ours |
| App/activity init | YouTube `Application.onCreate` / `Application creation`; `YouTubeActivityOnCreateFingerprint` | Runtime init |
| Add-on hooks | `AddOnApi`, `AddOnManager.registerAddOns()` | Player/button interop |
| Add-on preferences | `morphe_addon_prefs.xml` merge in `SettingsPatch` | Settings integration |
| Optional lookup | `matchOrNull()`, `classDefByOrNull()` | Safe interop |

What is **not** verified:

- The top app bar container class or a stable ancestor of the toolbar button.
- The modern player-controls container.
- The Shorts action rail.
- Whether the seekbar's `onDraw` injection point has usable dimensions and does not disrupt
  thumb/track drawing.
- Whether `morphe_addon_prefs.xml` merges correctly when produced by a third-party bundle in a
  real session.

### Implemented from upstream-source evidence (not device-verified)

- `patches/src/main/kotlin/io/github/zyperrishere/liquidglass/LiquidGlassNavBarPatch.kt` copies the
  upstream `InitializeBottomBarContainerFingerprint` (`bottom_bar_container` resource literal and
  `View.addOnLayoutChangeListener` virtual call) and inserts, before that call, an `invoke-static`
  to `YouTubeGlassApplier.applyToView(View)` with the `registerC` view register. The match is
  optional (`matchOrNull()`).
- `extensions/glass/.../YouTubeGlassApplier.java` resolves `pivot_bar` inside the matched container,
  preserves the app background inside the capsule, and draws painted glass only. It does not
  record or blur video or page content.
- The patch bakes its opacity/tint options into the extension's `defaultOpacity()` and
  `defaultTintColor()` methods. It restores the original background on detach and only rechecks on
  attach/layout changes (no per-frame listener).
- These files are based on the upstream source above and have not been compiled, applied to an APK,
  or run on a device in this environment.

## 8. Unresolved questions

1. Exact view hierarchy of the YouTube 21.47.483 (the adopted primary target) top app bar and
   player controls.
2. Safe seekbar rendering approach that preserves geometry and touch.
3. Real cross-bundle application order and same-method injection behavior.
4. End-to-end add-on settings merge behavior.
5. Measured blur/refraction cost on Mali-G57 at 720×1600.
6. Target device Android version and One UI blur restrictions.
7. Whether a runtime class check for upstream glass is reliable after R8/extension merging.
8. Standalone vs add-on requirement for v1.
9. Primary target: the adopted 21.47.483 (experimental) is primary; 21.35.448 remains unverified
   and is not claimed.
10. Whether any Surfaces can be sampled safely on Android 14+ without visual artifacts.

## 9. Deliverables map

| Requested deliverable | Location |
|---|---|
| Existing repository summary | This document, section 1 |
| Morphe patch architecture explanation | [ARCHITECTURE.md](ARCHITECTURE.md), sections 1–3 |
| Nuvio Enhanced / BitChord findings | This document, sections 4–5 |
| Proposed implementation architecture | [ARCHITECTURE.md](ARCHITECTURE.md), sections 4–6 |
| Verified integration points | This document, section 7; [ARCHITECTURE.md](ARCHITECTURE.md#44-patch-map) |
| Unresolved questions | This document, section 8; [ARCHITECTURE.md](ARCHITECTURE.md#9-open-questions) |
| Staged roadmap | [ROADMAP.md](ROADMAP.md) |
| Documentation pushed | Yes; see section 10 |
| Final commit hash | `740fd01` for the main documentation and scaffold; status updates follow as doc-only commits |
| Passed / untested checks | This document, section 10 |

## 10. Status and checks

Passed:

- Repository and reference sources cloned and inspected.
- Licenses confirmed for all cited projects.
- Upstream YouTube target versions confirmed from source.
- Settings keys, feature flags, fingerprints, and add-on contracts confirmed from source.
- This documentation set written and internally cross-checked.
- Pushed to `origin/main`: `2b27020..740fd01`; the remote ref was read back and matches the
  local HEAD.
- CI workflow executed: [run 48970026887](https://github.com/zyperrISHERE/Morphe-Liquid-glass/actions/runs/48970026887)
  (`Build`, commit `740fd01`) finished successfully in 59 s. This covers
  `./gradlew :patches:buildAndroid` and the desugared Android-API signature check.

Note: the first push attempts failed with HTTP 403 because the supplied classic tokens had no
OAuth scopes (`X-OAuth-Scopes` empty; a write API call returned 404). A token with `repo` and
`workflow` scopes was required. A throwaway probe branch was created and deleted through the
API to confirm write access; no probe branch remains.

Not run:

- Patch application to a YouTube APK (the navigation patch has not been applied to an APK).
- Android app launch, playback, UI, accessibility, or performance test.
- Compatibility validation of any declared YouTube target.
- Local Gradle build in this environment (no JDK).
- The YouTube bottom-navigation patch and glass applier added after the CI run above have not been
  built or tested; see the implementation note in section 7.

Consequences:

- The CI build proves the scaffold compiles; it does not prove any visual or functional result.
- No performance or compatibility claim in these documents is a test result; they are design
  decisions based on source evidence.
