# AGENTS.md

Rules for anyone (human or AI) working in this repository. Read this file and
[docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) before changing code.

## Mission

Build a **coherent Liquid Glass layer for YouTube** as a third-party Morphe patch bundle,
without regressing playback, layout, input, accessibility, or battery life. Research and
evidence come before implementation.

Non-goals for v1:

- Replacing Morphe's existing glass navigation bar, glass menus, or glass miniplayer.
- Full-screen blur, full-screen shader passes, or per-frame backdrop sampling.
- Patching YouTube Music, Instagram, or other apps.
- Modifying the user's device, installing APKs, or shipping a repackaged YouTube.
- Paid services, accounts, APIs, or cloud dependencies.

## Source-of-truth order

When sources disagree, use this order:

1. The **patched app's actual bytecode/resources** for the exact target version.
2. Morphe patcher and Gradle-plugin documentation/source.
3. `morphe-patches` source for the same app target.
4. Android platform documentation/source.
5. Other patch projects and UI reference apps (research only).

Never promote a lower-priority claim to "verified" without a test or a primary source.

## Evidence rules

- Every integration point must cite a file path, a documentation URL, or a reproducible
  experiment.
- Mark claims **verified** only when they are observed in source or documentation.
- Mark inferences **assumption** and say what would falsify them.
- Never invent:
  - class or method names,
  - resource names or IDs,
  - fingerprints or filters,
  - settings keys,
  - extension APIs,
  - patch ordering guarantees.
- If a fingerprint cannot be derived, leave the surface unimplemented and record it in
  [docs/RESEARCH.md](docs/RESEARCH.md) as an open question.
- Prefer `matchOrNull()` / `classDefByOrNull()` for optional interop. A missing optional hook
  must not fail the whole patch.
- Do not hard-code an upstream extension class as a patch-time dependency. Cross-bundle
  classes are loaded in separate class loaders. Use runtime contracts (for example the
  documented `AddOnApi`) or optional bytecode checks.

## Target and performance budget

Primary device: **Samsung Galaxy A07 4G**, Helio G99, 4 GB RAM, 720×1600, assumed Android 15.
Primary app target: **YouTube 21.47.483** (upstream experimental target; adopted deliberately
and documented). 21.35.448 remains unverified and is not claimed as supported.

- Target package: `com.google.android.youtube`
- Extension package: `io.github.zyperrishere.extension.youtube.liquidglass`

Budget (design targets, not measurements yet):

- ≤ 4 active glass surfaces at once.
- ≤ 2 render nodes per surface in lightweight mode, ≤ 3 with refraction; released on detach.
- Backdrop recorded at 1/2 resolution for refraction and 1/4 for lightweight blur.
- No full-screen render nodes or shaders.
- No steady-state `PixelCopy`, no bitmap allocation in `onDraw`.
- No per-frame work when the surface is hidden, static, or the window is not visible.
- No new frame scheduling loops. Use invalidation on scroll/layout/touch/animation and a
  low-frequency fallback only.
- Target under ~4 ms of GPU time for all glass on the primary device; verify before claiming.

Hard rules:

- Never draw a `SurfaceView` or `TextureView`, or a subtree containing one, into a backdrop.
- Never sample a playing video for blur. Use painted glass over video.
- Skip recording while another recorder is recording (nested recording guard).
- Renew the blur effect after recording on Android 12 only, as upstream does.
- Release listeners, render nodes, and effects in `onDetachedFromWindow`.
- Respect `Settings.Global.ANIMATOR_DURATION_SCALE`; no perpetual animation.
- Keep text/icon contrast and touch targets. Backgrounds are decorative and must not become
  focusable or intercept touches.
- Keep all v1 glass changes scoped to named patch classes. Do not add unscoped hooks or
  anonymous integrations.
- Do not guess opcodes or bytecode details; only use verified bytecode/fingerprints and record
  unverified surfaces in `docs/RESEARCH.md`.
- Always include a safe fallback when `RenderEffect`/blur is unsupported on older APIs. The
  fallback must degrade to a usable painted glass surface, never a broken or transparent one.

## Compatibility rules

- API 26–30: painted glass only (tint, rim, sheen, shadow).
- API 31–32: blur allowed; no AGSL; Android 12 renewal; conservative surface handling.
- API 33+: blur plus optional refraction on small surfaces only.
- Battery saver, low-RAM devices, reduced transparency, or a failed effect: fall back to a
  more opaque painted surface, never to a broken/transparent surface.
- Do not depend on hidden APIs in new code. If a hidden API is ever used, it must be optional,
  guarded, and documented with its failure mode.
- Test on the primary device before claiming a performance result. Emulator results are not
  sufficient for GPU/blur claims.

## Licensing and attribution

- This project is GPLv3. New files must carry the GPLv3 header or be covered by the repository
  LICENSE/NOTICE.
- Morphe code is GPLv3 **with GPLv3 section 7 terms**. If any is copied or adapted:
  - preserve the copyright header,
  - preserve [NOTICE](NOTICE),
  - mark the file as modified,
  - keep the original source URL and commit.
- Reference projects:
  - `southstar21-patches`: GPLv3; some files are Apache-2.0 adaptations. Check each header
    and `LICENSES/`.
  - `Kyant0/AndroidLiquidGlass`: Apache-2.0. Attribution is required.
  - Nuvio and BitChord: GPLv3. Their Compose code is **not** directly reusable in a
    smali/Java patch; use them for design evidence only unless a port is deliberately made
    and attributed.
- Never copy code from a repository whose license has not been confirmed.
- Do not use "Morphe" as the product name or imply Morphe authorship.

## Change and commit rules

- Work on `main` unless a feature branch is technically necessary.
- Small, logical commits. Inspect `git diff` before committing.
- Conventional commit messages:
  - `feat:` user-visible feature,
  - `fix:` bug fix,
  - `docs:` documentation,
  - `chore:` maintenance.
- Do not force-push, reset, or overwrite unrelated work.
- Do not edit generated files (`patches-list.json`, `patches-bundle.json`, `CHANGELOG.md`)
  by hand. `patches-list.json` is regenerated by CI and committed by the release workflow.
- Update the docs in the same commit as the decision they describe.
- Record the commit hash after a verified push.

## Verification

Before opening a pull request or claiming a milestone:

1. The GitHub Actions workflow (`.github/workflows/build.yml`) passes, including
   `:patches:buildAndroid`, `:patches:generatePatchesList`, bundle verification, and artifact
   upload. This is the required build and verify path; builds are CI-only and must not be run
   locally.
2. The patch applies to the declared YouTube target(s) without fingerprints failing.
3. The app launches, plays a video, scrolls a feed, opens Shorts, rotates, backgrounds, and
   returns without crash or visual corruption.
4. The performance profile on the primary device is recorded (frame time, jank, memory).
5. Fallback paths are exercised by forcing API/feature flags or battery saver.
6. The diff contains no unrelated formatting or generated noise.

If a check was not run, say **not run** and why. Never describe an untested build as passing.

## Current known constraints

- Pushing requires a token with `contents: write`; pushing workflow files additionally requires
  the `workflow` scope. The credentials used for Phase 1 have both.
- CI-only: builds run in GitHub Actions, not locally. A local JDK or Android SDK is not
  required.
- `.github/workflows/build.yml` builds the `.mpp` with `:patches:buildAndroid` and
  `:patches:generatePatchesList` in one invocation, verifies the bundle, uploads the artifact,
  and for pushes/dispatches on `main` publishes a prerelease tagged
  `experimental-<run_number>`.
- The pinned toolchain targets Morphe patcher `2.9.2-dev.1` (latest experimental) with Morphe
  Gradle plugin `2.3.1`.
- The bundle currently contains the `YouTube Liquid Glass extension` and
  `Liquid Glass navigation bar` patches, but no patch has been applied to a YouTube APK on a
  device, so nothing is device-validated.
- The exact YouTube top-bar and player-control view hierarchies are not yet verified. Do not
  invent hooks for them.
