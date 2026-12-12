# Architecture

This document describes how the project is intended to work. It separates **verified facts**
about Morphe and YouTube from **proposed design** and **open questions**. No code in this
repository implements the design yet.

Pinned source references are in [REFERENCES.md](REFERENCES.md). Upstream paths below are
relative to `MorpheApp/morphe-patches` at commit `c564212`.

## 1. How a Morphe patch bundle works

Verified from the Morphe patcher documentation and source:

- The patcher modifies an APK. Bytecode is edited with smali/DEX APIs; resources are decoded
  and encoded with ARSCLib. It returns the modified components for repackaging.
  ([patcher introduction](https://github.com/MorpheApp/morphe-patcher/blob/d5edee55b45cc041eaaef686b82e2d5d502fa6cc/docs/1_patcher_intro.md))
- A patch bundle is a `.mpp` file. Patches are Kotlin objects/functions built with `patch {}`,
  `bytecodePatch {}`, `resourcePatch {}`, and related builders.
- A patch can declare `compatibleWith(...)`, `dependsOn(...)`, user options, and an `execute`
  block. Patches without a name are internal and are not shown in the patch list.
- `extendWith("extensions/foo.mpe")` merges a precompiled extension DEX into the app **before**
  the patch's `execute` block runs, so injected code can call extension classes.
  ([patch anatomy](https://github.com/MorpheApp/morphe-patcher/blob/d5edee55b45cc041eaaef686b82e2d5d502fa6cc/docs/2_2_patch_anatomy.md))
- Fingerprints locate methods by class, name, access flags, return type, parameters, strings,
  literals, resource references, and instruction filters. Optional lookups use
  `matchOrNull()` / `classDefByOrNull()`; a missing optional target does not have to fail the
  patch.
  ([fingerprinting](https://github.com/MorpheApp/morphe-patcher/blob/d5edee55b45cc041eaaef686b82e2d5d502fa6cc/docs/2_2_1_fingerprinting.md))
- Patch bundles are loaded in **separate class loaders**. A patch cannot reference a class
  from another bundle at patch time. Cross-bundle integration must happen through the patched
  app, for example the documented `AddOnApi` contract.
  ([AddOnManager.java](https://github.com/MorpheApp/morphe-patches/blob/c564212082802fad67b60608d4615fbc3beea083/extensions/youtube/src/main/java/app/morphe/extension/youtube/addon/AddOnManager.java))
- Morphe Manager can apply several patch sources together in **Expert mode**. southstar21's
  public instructions use this to combine its Liquid Glass patches with the official Morphe
  patches and GmsCore support.
  ([southstar21 README](https://github.com/southstar21dev/southstar21-patches/blob/b5de90d960cf7bad0ee802950fa60186eb003a7c/README.md))

**Design consequence:** this project is a separate bundle. It cannot `dependsOn` a patch from
the official bundle. Interop is either a runtime contract or an optional bytecode check.

## 2. Integration options

| Option | What it means | Cost | Risk |
|---|---|---|---|
| A. Standalone bundle | Own app-init hook, own settings screen, own glass on every surface | High | Duplicates upstream, needs settings UI |
| B. Add-on bundle | Runs alongside official Morphe patches; reuses their glass surfaces and settings merge; adds new surfaces | Medium | Requires official bundle and its add-on contract |
| C. Hybrid | Standalone, but detects official extension classes at patch/runtime and yields to them | High | Ordering and detection edge cases |

**Decision for v1: B, with C as a later option.** The official bundle already solved the
hardest, most crash-prone surfaces. Reusing them is safer and gives a consistent visual
language. The project adds the missing surfaces and the shared performance contract.

Consequences that must be explicit to users:

- v1 requires the official Morphe patches to be applied in the same session.
- The official bundle's settings patch must be present for the add-on preferences merge.
- If the official bundle changes its add-on contract, this project must follow. The contract
  is documented as public and intentionally stable.

## 3. Existing upstream glass system (do not duplicate)

### 3.1 Inventory

| Component | Behavior | Evidence |
|---|---|---|
| Glass navigation bar | Sets YouTube's native translucent/blurred navigation bar; wraps the pivot bar in a floating capsule; keeps the app's blurred background and clips it | `NavigationBarPatch.java`, `YouTubeGlassNavigationBar.java`, `GlassCapsuleDrawable.java` |
| Glass menus | Blurs behind bottom sheets, dialogs, flyouts, list popups and Add-to-playlist; uses the system background blur drawable when available, otherwise records the activity window | `GlassMenusPatch.java`, `AppBackdropDrawable.java`, `BlurRegion.java` |
| Glass miniplayer | Floating glass capsule for the minimal miniplayer; reuses the navigation capsule and app blur | `MinimalMiniplayerPatch.java`, `GlassCapsuleDrawable.java` |
| YouTube native nav blur | YouTube itself draws a blurred, translucent navigation background using `frostedGlassRenderNode` and feature flag `45630927L`; upstream toggles/reuses it instead of adding another layer | `youtube/layout/buttons/navigation/Fingerprints.kt` |
| Reddit glass top/nav bar | Records the page/feed into render nodes and draws a blurred top bar; closest reference for a scrolling top bar | `extensions/reddit/.../GlassNavigationBarBlur.java` |

### 3.2 Reusable techniques

`GlassBackdrop` (shared YouTube extension) is the primary reference for the proposed engine:

- Records views into a `RenderNode` and draws it through `RenderEffect.createChainEffect(...)`.
- Applies a color matrix that raises saturation to 1.5 and brightness by 15, because a plain
  blur looks dull and gray.
- Skips `SurfaceView` and `TextureView` subtrees. A surface moves to wherever it is drawn, and
  Android 12/13 crash when two places move it at once; texture views share their layer.
- Guards against nested recording. If another backdrop is already recording, it reuses the
  cached blur or fills the base color instead of recording again.
- Tracks a hash of the copied state for subtrees containing surfaces, so they are redrawn only
  when their copied layout/alpha/background changes.
- Renews the render effect after recording on Android 12 only, because Android 12 can keep
  showing the old blur otherwise.

Evidence:
[GlassBackdrop.java](https://github.com/MorpheApp/morphe-patches/blob/c564212082802fad67b60608d4615fbc3beea083/extensions/shared-youtube/library/src/main/java/app/morphe/extension/shared/ui/glass/GlassBackdrop.java),
[NavigationBarPatch.java](https://github.com/MorpheApp/morphe-patches/blob/c564212082802fad67b60608d4615fbc3beea083/extensions/youtube/src/main/java/app/morphe/extension/youtube/patches/NavigationBarPatch.java).

`GlassCapsuleDrawable` explicitly documents that **no extra copy of the content behind the bar
is made**. If the app already gives the bar a blurred background, it keeps and clips it.
Otherwise the glass is a tinted fill, gradient, rim, inner line and shadow drawn by the
drawable.

`southstar21` adds techniques that are directly relevant to a full Liquid Glass look:

- `DOWNSAMPLE = 2` for refraction, `LIGHT_DOWNSAMPLE = 4` for the lightweight blur. Blurring a
  smaller recording looks the same after scaling, and a small blur is one cheap pass instead
  of several.
- Refraction runs in a **separate node** from blur; chaining the runtime shader after the blur
  breaks shader coordinates.
- `RenderEffect.createRuntimeShaderEffect(shader, "content")` binds the node's content to the
  shader's `content` uniform.
- The shader cuts the pill shape itself (anti-aliased), avoiding an extra clip node.
- Backdrop recording is limited to the pill area plus blur/refraction margin, not the whole
  page.
- Re-recording is gated on staleness, area, theme, blur, and effect version. Content is
  recorded small and scaled back up.
- `Siblings` draws around visible `SurfaceView`s instead of drawing them, with a 500 ms scan
  cache.
- Lightweight mode does **not** blur on Android 12/13 while the player can move, because a
  blur redrawn during player movement can crash the app. It blurs on Android 14+.

Evidence:
[LiquidGlassDrawable.java](https://github.com/southstar21dev/southstar21-patches/blob/b5de90d960cf7bad0ee802950fa60186eb003a7c/extensions/youtubemusic/src/main/java/app/southstar21/extension/youtubemusic/liquidglass/LiquidGlassDrawable.java),
[Siblings.java](https://github.com/southstar21dev/southstar21-patches/blob/b5de90d960cf7bad0ee802950fa60186eb003a7c/extensions/youtubemusic/src/main/java/app/southstar21/extension/youtubemusic/liquidglass/Siblings.java).

## 4. Proposed system

### 4.1 Modules

```text
patches/                         # Kotlin patch definitions and fingerprints
  src/main/kotlin/io/github/zyperrishere/liquidglass/
    shared/Constants.kt          # compatibility, target versions
    shared/Fingerprints.kt       # only fingerprints that are verified
    core/GlassCorePatch.kt       # internal: injects runtime init, settings keys
    header/GlassHeaderPatch.kt
    player/GlassPlayerPatch.kt
    shorts/GlassShortsPatch.kt
extensions/glass/                # Java runtime, merged as extensions/glass.mpe
  src/main/java/io/github/zyperrishere/liquidglass/
    GlassRuntime.java            # settings, capability detection, lifecycle
    GlassSurface.java            # one attached view: bounds, invalidation, draw
    BackdropRecorder.java        # bounded RenderNode recording
    GlassRenderer.java           # blur/refraction/tint/rim/shadow passes
    RefractionShader.java        # AGSL shader wrapper (API 33+)
    Settle.java                  # invalidation policy (scroll/touch/layout/time)
    Diagnostics.java             # opt-in counters, never on in release
```

The package namespace is `io.github.zyperrishere.liquidglass`; the extension namespace is
`io.github.zyperrishere.liquidglass.extension`. Nothing in the app's package namespace is used.

### 4.2 Layered rendering model

Every glass surface is a stack of cheap layers. Higher layers are optional and degradable.

| Layer | Content | Cost | API |
|---|---|---|---|
| L0 shape | Rounded rect / capsule path, outline | trivial | all |
| L1 fill | Theme-aware translucent fill, vertical sheen gradient | trivial | all |
| L2 rim | 1–1.5 dp outer highlight, 1 dp inner dark line, painted shadow | low | all |
| L3 blur | Downsampled backdrop through `RenderEffect` | medium | 31+ |
| L4 refraction | AGSL edge lens, chromatic fringe, directional glare | high, small areas only | 33+ |
| L5 motion | Press highlight, selection morph, appear/dismiss | low | all |

Fallback ladder:

```text
L0+L1+L2+L5              API < 31, battery saver, low RAM, reduce transparency, effect failure
L0..L3+L5                API 31–32, or L4 disabled/unsupported
L0..L5                   API 33+, full mode, supported device
```

This keeps the app usable and visually consistent even when the GPU path is unavailable.

### 4.3 Backdrop engine

The engine is deliberately conservative. It is not a general-purpose blur library.

**Recording**

1. Resolve the host view, its parent, and the glass bounds in parent coordinates.
2. Expand the bounds by the blur/refraction margin; clip to the parent. Reject empty areas.
3. Choose downsample factor: `2` when refraction is on, `4` for blur-only/lightweight.
4. Record only siblings drawn **below** the host, into a `RenderNode` of the downscaled size:
   - fill the node with the theme background color first, so blurred text has a base;
   - draw normal subtrees with `View.draw(RecordingCanvas)`, which reuses display lists;
   - for subtrees containing a visible `SurfaceView`/`TextureView`, traverse manually and skip
     the surface (see `Siblings`/`GlassBackdrop` for the verified technique);
   - skip fully transparent or `GONE` children; skip views outside the area.
5. Apply the effect only when its inputs change:
   - color matrix (saturation + brightness) then blur, via `createChainEffect`;
   - blur radius in pixels, `Shader.TileMode.CLAMP`;
   - no new effect object per frame.
6. Draw the node clipped to the shape, then L1/L2 on top.

**Invalidation**

Re-record only when one of these is true:

- the surface moved or resized, or the window insets changed;
- the host's subtree scrolled or a finger is down (the content behind is moving);
- a layout pass ran, or a child was added/removed;
- the theme (light/dark/over-video) changed;
- a low-frequency fallback interval elapsed (about 1 s) to catch image loads;
- an explicit invalidation from a hook (video change, tab change).

Do not invalidate every frame. Do not post a new frame from `onDraw`.

**Refraction (optional)**

- Only for small surfaces (navigation pill, miniplayer, seek pill, buttons), never fullscreen.
- Build a separate node; draw the blurred backdrop into it scaled up from the downsample;
  set `RenderEffect.createRuntimeShaderEffect(shader, "content")`.
- Shader uniforms: origin, size, radius, bezel width, strength, tint, dark, saturation, edge
  clarity/width, side glare. The shader performs the rounded-rect SDF coverage and edge lens.
- Cache the `RuntimeShader`; update uniforms only when inputs change.
- Disable on API < 33, when the effect is unsupported, or when the performance profile says so.

**Video and surfaces**

- Never record a playing video. Fill its hole with the base color, or leave it out.
- Painted glass over video is the default for fullscreen player controls and Shorts.
- `PixelCopy` snapshots are a possible future enhancement for static thumbnails, never for
  live frames. The primary device cannot afford a per-frame copy.

**Lifecycle**

- Attach one recorder per surface; hold weak references to views.
- On detach: remove pre-draw/scroll/attach listeners, clear effect, discard display lists,
  null shader/node references, cancel animations.
- If the host is not `isShown()`, alpha 0, or the window is not visible, skip all work.
- Cap active surfaces globally (4). When the cap is exceeded, degrade the least important
  surface to painted glass.

### 4.4 Patch map

Only anchors marked **verified** may be used directly. Others are discovery tasks.

| Surface | Verified anchor | Proposed hook | Backdrop | Phase |
|---|---|---|---|---|
| Runtime init | YouTube Application init via `Application.onCreate` / `Application creation` strings; `YouTubeActivityOnCreateFingerprint` exists upstream | Inject `GlassRuntime.initialize(context)` into the application/activity init | none | 1 |
| Bottom navigation | `PIVOT_BAR_CLASS = Lcom/google/android/libraries/youtube/rendering/ui/pivotbar/PivotBar;`; resource ids `bottom_bar_container` and `pivot_bar`; `PivotBar.setSelected(I, Z)`; `PivotBar.dispatchTouchEvent(MotionEvent)` | **Reuse upstream**; do not patch | native | 0 |
| Menus, sheets, dialogs | Upstream `GlassMenusPatch` + `AppBackdropDrawable` | **Reuse upstream**; do not patch | activity window | 0 |
| Miniplayer | Upstream `MINIPLAYER_GLASS`, `GlassCapsuleDrawable` | **Reuse upstream**; do not patch | app/native | 0 |
| Top app bar | `ToolBarButtonFingerprint` (`menu_item_view`, `setShowAsAction`) and `ToolbarHookPatch` expose the toolbar `ImageView` and its parent | Walk ancestors at runtime to the bar container; attach a glass background. **Container class not verified.** | page content | 2 |
| Fullscreen player buttons | `ExploderUIFullscreenButtonFingerprint` (`fullscreen_button`, `time_bar_live_label`); `playerOverlayButtonsHookPatch` | From the injected button/container, walk to the controls bar; glass background + per-button capsules | painted (video) | 3 |
| Seekbar | `SeekbarFingerprint` (`timed_markers_width`), `SeekbarOnDrawFingerprint` (`Math.round`, `drawCircle`) | Inject a draw call at the start of `onDraw`, or set a background on the seekbar's parent. **Not prototyped.** | none/painted | 3 |
| Shorts bottom bar | `ShortsBottomBarContainerFingerprint` (`r_pfvc`, `bottom_bar_container`) | Add a glass background to the container; keep existing buttons | painted (video) | 4 |
| Shorts action rail | No verified anchor in upstream | Discovery: decompile target APK, find rail container, add background | painted | 4 |
| Add-on settings | `morphe_addon_prefs.xml` merged by upstream `SettingsPatch` | Declare plain preference XML at APK root; upstream merges it | none | 1 |

Verified navigation anchors (upstream source, `patches/src/main/kotlin/app/morphe/patches/youtube/misc/navigation/Fingerprints.kt` and `.../youtube/layout/buttons/navigation/Fingerprints.kt`): the resource id `bottom_bar_container` in a method that calls `View.addOnLayoutChangeListener`, the resource id `pivot_bar`, `PivotBar.setSelected(int, boolean)` containing a `setSelected` call, and `PivotBar.dispatchTouchEvent(MotionEvent)`. These anchors were verified against upstream source; the runtime hook that would use them has not been written because the bytecode injection technique cannot be verified without the target APK.

Important limits:

- `ToolBarButtonFingerprint` exposes a menu button's parent, not necessarily the top app bar.
  Treat ancestor-walking as an experiment, not a verified integration.
- `ExploderUIFullscreenButtonFingerprint` is a button anchor, not a controls-container anchor.
- `SeekbarOnDrawFingerprint` finds `onDraw`; it does not prove that drawing behind the bar looks
  correct or that the canvas size is available at the injection point.
- No upstream anchor exists for the Shorts action rail. Do not guess one.

### 4.5 Interop with the official bundle

**Preferences.** The upstream settings patch reads `morphe_addon_prefs.xml` from the patched
APK, merges its `<Preference>` elements into the Morphe preference screens, then deletes the
file. Add-on bundles can therefore declare preferences without compiling against upstream
classes.
([SettingsPatch.kt](https://github.com/MorpheApp/morphe-patches/blob/c564212082802fad67b60608d4615fbc3beea083/patches/src/main/kotlin/app/morphe/patches/shared/misc/settings/SettingsPatch.kt),
[AddOnSupport.kt](https://github.com/MorpheApp/morphe-patches/blob/c564212082802fad67b60608d4615fbc3beea083/patches/src/main/kotlin/app/morphe/patches/youtube/misc/addon/AddOnSupport.kt))

The file must be added by the add-on patch at patch time, for example with
`resourceFile("morphe_addon_prefs.xml", copy = false)` and `writeText(...)`, then left for the
settings patch to consume. This is inferred from the settings patch and the add-on
documentation; it has **not been exercised by this project yet**.

**Hooks.** The documented `AddOnApi` exposes player overlay buttons, legacy control slots,
new-video, video-id, video-time, and video-state listeners. Add-ons subscribe from a static
registration method inserted into `AddOnManager.registerAddOns()`. The API is explicitly a
public contract; signatures must not change.
([AddOnApi.java](https://github.com/MorpheApp/morphe-patches/blob/c564212082802fad67b60608d4615fbc3beea083/extensions/youtube/src/main/java/app/morphe/extension/youtube/addon/AddOnApi.java))

Our surfaces do not need those hooks for v1, but the button hook is useful for a future
"glass all player buttons" feature.

**Avoiding double glass.** v1 does not patch navigation, menus, or the miniplayer. If a later
version replaces them, it must:

- be an explicitly named alternative patch,
- detect the official extension class with `classDefByOrNull` and/or a runtime class check,
- no-op with a logged warning when the official implementation is present,
- never draw two blurred layers on the same view.

**Ordering.** Do not rely on the order in which two independent bundles are applied. Only rely
on contracts designed for cross-bundle use. Any code that assumes "official runs first" is a
bug.

## 5. Performance model

The target device is fill-rate and memory constrained, not compute-rich.

- **Pixels matter more than radius.** A blur's cost is dominated by the number of pixels
  processed and the number of passes. Recording at 1/4 resolution reduces pixels by 16×.
- **Small surfaces only.** A 720×1600 fullscreen node is ~1.15 Mpx; a 720×160 top bar is
  ~115 kpx, and at 1/4 resolution ~7 kpx.
- **Fewer nodes.** Each extra render node is another offscreen buffer and pass. Cap at 4
  surfaces: 2 nodes per surface in lightweight mode, 3 with refraction.
- **No steady-state copies.** `PixelCopy` and bitmap uploads are disallowed in the steady
  state.
- **No perpetual invalidation.** A blur that requests a new frame from its own draw can keep
  the app rendering forever; southstar's controller explicitly avoids this by refreshing only
  while moving/layout changes and once per second otherwise.
- **Effect changes are expensive.** Set a new `RenderEffect` only when the blur/refraction
  inputs change. Reuse nodes and shaders.

These are design targets, not measurements. Phase 5 must record frame time, jank, memory, and
battery impact on the primary device before any performance claim is made.

## 6. Safety and correctness

- **Surface crash guard.** Android 12/13 can crash when a player surface is drawn into two
  places while it moves. The engine must always skip surfaces, not only when a flag says so.
- **Android 12 stale blur.** Renew the effect after each recording on API 31.
- **Nested recording.** A glass view inside another glass view's backdrop must not recursively
  record. Reuse the cached node or draw the base color.
- **Hidden APIs.** v1 does not use `ViewRootImpl.createBackgroundBlurDrawable()` or Samsung's
  `semSetBlurInfo`. The upstream menu path uses them with `HiddenApiBypass` and degrades to an
  almost-opaque menu when unavailable. Any future use here must be optional and guarded.
- **Battery saver / cross-window blur.** Android may turn cross-window blur off during
  tunneled video playback or battery saver. The UI must remain readable without it.
- **Theme changes.** Day/night and "over dark player" states need distinct tint recipes; do
  not sample the video to decide.
- **Window lifecycle.** Dialogs and popups have their own windows. Do not record a view from
  another window without verifying that it is attached and visible.

## 7. Accessibility and interaction

- Keep every existing click target, ripple, focus order, content description, and gesture.
- Glass is a background. It must not be focusable, clickable, or added to the accessibility
  tree.
- Ensure icon/text contrast against the effective tint; provide a high-contrast/opaque mode.
- Respect reduced motion (`ANIMATOR_DURATION_SCALE == 0`) and avoid parallax that can cause
  motion sickness.
- Do not reduce touch target sizes to make a shape look better.
- Test with TalkBack, large font, display size, and dark/light themes.

## 8. Risks

| Risk | Impact | Mitigation |
|---|---|---|
| No verified top-bar container | Header patch may not be implementable as planned | Static analysis of the exact APK; fall back to styling the toolbar button parent only |
| Seekbar drawing hook insufficient | Seekbar glass looks wrong or breaks thumb/track | Prototype alternative: background on parent, not `onDraw` |
| Same-method conflicts with upstream | Patch fails or double-draws | Avoid upstream surfaces in v1; runtime guards for future replacement |
| Android 12/13 surface crash | App crash during playback | Never record surfaces; painted glass over video |
| Low-end GPU | Jank, heat, battery drain | Downsample, cap surfaces, disable refraction, painted fallback |
| Official add-on contract changes | Settings/hook integration breaks | Pin upstream versions; document contract; optional detection |
| Hidden API restrictions | Menu blur unavailable on some devices | v1 does not depend on hidden APIs; upstream handles menus |
| License mistake | Legal/ethical problem | License audit per file, NOTICE, no unverified sources |

## 9. Open questions

1. What is the actual top app bar view hierarchy in YouTube 21.47.483 (the adopted primary
   target), and which ancestor of
   the toolbar `ImageView` is stable enough to style?
2. Can the seekbar glass be drawn without changing thumb/track geometry or touch handling?
3. Which player-control container is common to modern and legacy controls, and how does it
   change between normal, fullscreen, and Shorts?
4. Does the add-on preference merge work when the official settings patch runs before/after
   our patch in the same session?
5. Are there method-level conflicts when two bundles inject into the same class? What is the
   real application order in Morphe Manager?
6. What is the measured GPU cost of 1/2 vs 1/4 downsample and 8/16/24 dp blur on Mali-G57?
7. Is the target device on Android 15/16, and does One UI expose any blur restrictions?
8. Should v1 require the official bundle, or ship a standalone settings screen as well?
9. Is a runtime `Class.forName` check for upstream glass classes reliable across R8 and
   extension merging?
10. Which YouTube target should be primary: the adopted 21.47.483 (experimental), or a
    stable target after 21.35.448 is verified?

These are tracked in [RESEARCH.md](RESEARCH.md) and [ROADMAP.md](ROADMAP.md).

## 10. Future: unified replacement

A future major version could replace upstream navigation/menus/miniplayer with one engine and
one settings page. That requires:

- a stable detection contract for the official implementation,
- an explicit migration path for users,
- parity tests for every upstream behavior (capsule span, native blur reuse, menu dim/blur,
  miniplayer drag/snap, Android 12/13 guards),
- measured performance wins, not just visual preference.

Until then, "extend, do not duplicate" is the architecture.
