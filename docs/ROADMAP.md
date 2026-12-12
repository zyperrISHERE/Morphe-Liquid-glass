# Roadmap

Milestones are gated by evidence and tests, not dates. A phase is complete only when its
**exit criteria** are met and the results are recorded in this repository.

Status at the time of writing: **Phase 0 complete; Phase 1 scaffolded, pushed, and building in
CI.** No patch has been applied to a YouTube APK yet, and the bundle is still empty.

## Phase 0 — Research and evidence

**Goal:** know what exists, what is safe to reuse, and what must be proven before writing code.

Deliverables:

- [x] Inspect the official Morphe glass implementation (navigation, menus, miniplayer,
  Reddit top bar).
- [x] Inspect patcher, extension, fingerprint, and add-on contracts.
- [x] Inspect southstar21 Liquid Glass (AGSL refraction, lightweight mode, downsampling,
  surface exclusion).
- [x] Inspect Nuvio and BitChord as visual/design references; confirm their code is Compose
  and not directly reusable.
- [x] Record licenses and pinned commits.
- [x] Choose the target app baseline and device.
- [x] Write the research, architecture, compatibility, and reference documents.

Exit criteria:

- Every claimed integration point has a source.
- Unverified items are explicitly labelled.
- No invented class, method, resource, or fingerprint is present.

## Phase 1 — Bundle scaffold and runtime core

**Goal:** a buildable, installable (via Morphe) bundle that does nothing visible yet, plus the
runtime that later surfaces will use.

Deliverables:

1. Gradle scaffold adapted from `morphe-patches-template`:
   - `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, wrapper,
   - `patches/build.gradle.kts` with project metadata,
   - `extensions/glass` module and proguard rules,
   - CI workflow that runs `./gradlew :patches:buildAndroid`.
2. `GlassCorePatch` (internal, not user-visible):
   - injects `GlassRuntime.initialize(context)` at a verified app init point,
   - registers no UI yet.
3. `GlassRuntime`:
   - capability detection (API level, low-RAM, battery saver, hardware canvas),
   - settings keys (defaults: master off, lightweight profile),
   - no-op lifecycle and diagnostics hooks,
   - no render nodes allocated until a surface attaches.
4. Settings integration:
   - `morphe_addon_prefs.xml` with the master switch and profile selector,
   - confirmed merged by the official settings patch in a real patched build.

Exit criteria:

- CI builds the `.mpp` and the patch applies to YouTube 21.47.483 (the adopted primary
  target).
- The patched app launches and plays a video with no new crash, log error, or measurable
  startup regression.
- The settings page shows the new preferences and they persist.
- Turning the master switch off leaves the app visually identical to upstream.
- No render nodes or listeners exist while the feature is off (verified by inspection/log).

**Blocker:** a writable repository token (`contents: write`, plus `workflow` scope for CI) is
required to push and run the first CI build. The scaffold has not been built locally because
this environment has no JDK.

## Phase 2 — Top app bar (highest uncertainty, do first among visual work)

**Goal:** a glass top app bar on the feed and watch pages that survives scrolling, tab changes,
and day/night switching.

Why first: it is the largest new surface and the least verified. If the hierarchy cannot be
hooked safely, the rest of the visual plan must be adjusted early.

Deliverables:

- Static analysis of the exact target APK to identify the top bar container and its lifecycle.
- One verified fingerprint or a runtime ancestor strategy from the toolbar button hook.
- `GlassSurface` attached to the bar:
  - bounds follow the bar through scroll/collapse,
  - backdrop area excludes the player surface,
  - painted fallback when blur is unavailable,
  - no allocation in draw.
- Tests: feed scroll, tab switch, search open/close, rotation, day/night, back stack.

Exit criteria:

- No fingerprint failure on the declared target(s).
- 60 fps scrolling on the primary device with the bar visible (frame-time trace recorded).
- No visual gap, double blur, or flicker while the bar collapses/expands.
- Bar remains readable in both themes and with a light backdrop.
- Feature can be disabled without residue.

If no stable anchor exists: stop, document the failed experiment, and redesign the surface
(e.g. glass only on the toolbar buttons) rather than guessing.

## Phase 3 — Fullscreen player controls and seekbar

**Goal:** glass over video without sampling video.

Deliverables:

- A painted-glass recipe for over-video surfaces (tint, rim, sheen, shadow) with no backdrop
  recording.
- Player control bar background integration using a verified anchor.
- Seekbar treatment: prototype both `onDraw` injection and parent-background approaches; keep
  the one that preserves geometry and touch.
- Optional per-button press highlight (no per-frame shader).
- Tests: play/pause, seek, scrub, double-tap, fullscreen enter/exit, PiP, rotation, captions,
  live streams, Shorts transition.

Exit criteria:

- No surface is recorded; no Android 12/13 surface crash path exists.
- Seek/scrub remains pixel-accurate and touch targets are unchanged.
- Controls remain legible over bright and dark video.
- No measurable frame drop during playback or scrubbing on the primary device.
- Feature can be disabled independently.

## Phase 4 — Shorts and remaining chrome

**Goal:** consistent glass on Shorts without touching the player surface.

Deliverables:

- Glass background for the verified Shorts bottom bar container.
- Discovery and, if safe, glass for the action rail.
- Painted-glass treatment for over-video chips/buttons.
- Tests: swipe between Shorts, open comments, share, remix, rotate, background/return.

Exit criteria:

- No surface drawing, no crash, no gesture interference.
- Bottom bar remains readable over arbitrary video.
- Comment sheet and other upstream glass surfaces are unaffected.

## Phase 5 — Performance, fallbacks, and first release

**Goal:** prove the design on the target device and ship a signed, reproducible bundle.

Deliverables:

- Device performance report: frame time, jank, memory, battery, thermal behavior, with and
  without glass, light/dark, feed/player/Shorts.
- Automatic profiles:
  - `full` (API 33+, capable device),
  - `lightweight` (blur only, 1/4 resolution, no refraction),
  - `painted` (no blur).
- Forced-fallback tests (battery saver, low RAM, reduced transparency, API emulation).
- Release pipeline: semantic-release workflow, signed bundle, `patches-list.json`,
  changelog, install/upgrade test.
- User documentation: install, requirements, known issues, battery expectations.

Exit criteria:

- All checks in [AGENTS.md](../AGENTS.md#verification) pass on the primary device.
- No open crash or visual-corruption bug.
- Performance budget met or explicitly revised with data.
- Release artifacts and source are reproducible from CI.

## Phase 6 — Unified replacement (future, optional)

**Goal:** one engine and one settings page for every glass surface.

Only after v1 is stable. Requires explicit detection of upstream glass, migration, parity
tests, and a measured benefit. See [ARCHITECTURE.md](ARCHITECTURE.md#10-future-unified-replacement).

## Per-patch definition of done

A patch is done only when:

1. Its fingerprints are verified against every declared YouTube target.
2. It is idempotent with respect to re-application and other bundles (no double draw).
3. It has an off switch and a fallback.
4. It allocates nothing in `onDraw` and releases everything on detach.
5. Its behavior is documented, including known limits.
6. It has a manual test checklist and, where possible, an automated check.
7. Its license/attribution is correct.

## Release gates

- **Alpha:** build passes, core patch applies, feature off by default.
- **Beta:** at least header + player surfaces, fallbacks, no known crash; testers on multiple
  devices.
- **Stable:** all Phase 5 criteria, signed release, documented performance and limitations.

## Explicitly deferred

- Replacing upstream navigation/menus/miniplayer.
- Fullscreen blur or fullscreen AGSL.
- Live video sampling (`PixelCopy`) in the steady state.
- Non-YouTube apps.
- Any hidden-API dependency.
- Visual changes to system bars or gesture navigation.
