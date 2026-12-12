# Liquid Glass Patches

**Status: research and design (Phase 1). There is no usable patch or release yet.**

An independent [Morphe](https://morphe.software) patch project that aims to bring a coherent
iOS 26-style **Liquid Glass** language to YouTube for Android. It is designed to *complete*
YouTube's existing glass surfaces, not to paint a translucent layer over the app.

This project is not affiliated with, endorsed by, or sponsored by Google LLC or the Morphe
project. "Morphe" is used only to describe compatibility. See [NOTICE](NOTICE).

## Why this project exists

Morphe already ships a substantial glass system for YouTube:

| Surface | Where it lives upstream | Default |
|---|---|---|
| Navigation bar capsule (native YouTube blur reused) | `Navigation bar` patch → `morphe_navigation_bar_glass` | off |
| Glass menus (bottom sheets, dialogs, flyouts, popups) | `Glass menus` patch | on (Android 12+) |
| Glass minimal miniplayer | `Miniplayer` patch → `morphe_miniplayer_glass` | on |

Those surfaces are already researched and implemented, including the hard parts: no duplicate
backdrop, `SurfaceView`/`TextureView` exclusion, Android 12 blur renewal, and cross-window blur
fallbacks. Re-implementing them would add risk and visual inconsistency.

What is missing is the rest of the app: the top app bar, fullscreen player controls, the
seekbar, Shorts chrome, and a shared design/performance contract that keeps all glass surfaces
consistent on a low-end phone. That is the scope of this project.

The bottom navigation bar is already covered: the official **Navigation bar** patch (option
`morphe_navigation_bar_glass`, default off) sets YouTube's own translucent/blurred navigation
background and wraps the bar in a floating capsule with tint, rim, shadow and a moving
selection indicator, and reuses the native blur instead of adding a second layer. Enabling
that official option is the supported way to get the target look; this project does not add a
second nav glass layer. The verified nav anchor fingerprints are recorded in
[docs/RESEARCH.md](docs/RESEARCH.md) (section 3.6).

A second goal is to establish the engineering rules *before* code: evidence-backed integration
points, a frame and memory budget, explicit API-level fallbacks, and a staged rollout.

## Design principles

1. **Extend, do not duplicate.** Reuse Morphe's existing glass surfaces and visual tokens. Add
   glass only where the app has none.
2. **Never blur the video surface.** Playing video is a `SurfaceView`/`TextureView`; drawing it
   into a second place can crash Android 12/13 and costs a SurfaceFlinger transaction. Over
   video, use painted glass (tint, rim, sheen, shadow) instead of sampling.
3. **No full-screen blur passes.** Glass is limited to small, bounded surfaces and is recorded
   at reduced resolution. Fullscreen shader passes are out of scope.
4. **Cache and invalidate deliberately.** A backdrop is recorded again only when the content
   behind it can have changed, never every frame by default.
5. **Fail down, never break.** Every effect has a tinted fallback. API < 31, battery saver, low
   RAM, reduced transparency, and unsupported GPUs must all remain usable.
6. **Preserve the app.** Layouts, gestures, focus order, touch targets, accessibility labels,
   navigation, playback, and existing settings must not change semantically.
7. **Evidence over invention.** No class name, method, resource, fingerprint, or API is used
   without a source or a documented experiment. Unverified items are labelled as such.

## Target

| Item | Value | Status |
|---|---|---|
| App | YouTube for Android (`com.google.android.youtube`) | verified upstream |
| Primary development target | **21.47.483** (upstream experimental target; adopted deliberately) | verified upstream declaration only |
| Other upstream targets | 21.46.524, 21.45.90 (experimental), 21.35.448 (stable, not independently verified) | verified upstream declaration only |
| Blur | Android 12+ (`RenderEffect` / `RenderNode`) | verified Android API |
| Refraction | Android 13+ (AGSL `RuntimeShader`) | verified Android API |
| Painted-glass fallback | Android 10+ for the primary target (API 29); API 26+ only if older targets are added | derived from upstream targets |
| Primary test device | Samsung Galaxy A07 4G, Helio G99, 4 GB RAM, 720×1600 | user-provided |

The device is assumed to run Android 15 or newer, but that has **not** been verified. See
[docs/COMPATIBILITY.md](docs/COMPATIBILITY.md).

## Planned scope

- A shared **glass runtime** for YouTube Views: bounded backdrop recording, downsampled blur,
  optional AGSL refraction, painted rim/sheen/shadow, caching, and lifecycle cleanup.
- **Top app bar** glass on feed and watch pages.
- **Fullscreen player controls** and **seekbar** glass, with painted glass over video.
- **Shorts** chrome glass, using tint/rim only over the player surface.
- **Add-on interoperability** with the official Morphe bundle: reuse its glass navigation bar,
  menus, and miniplayer; merge settings through its documented add-on contract.
- **Performance profiles** and automatic fallbacks for low-end devices.

Navigation bar, menus, and miniplayer replacement are deliberately *not* in v1; the official
glass versions are reused. See
[docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) for the reasoning and the future path.

## Repository layout

```text
.
├── AGENTS.md                 # rules for contributors and AI agents
├── README.md                 # this file
├── NOTICE                    # attribution and GPLv3 section 7 notices
├── LICENSE                   # GPLv3
├── docs/
│   ├── ARCHITECTURE.md       # how the patch system will be built
│   ├── COMPATIBILITY.md      # app, Android, and device matrix
│   ├── INSTALLATION.md        # build and install with Morphe tools
│   ├── PLAN-SOUTHSTAR21-NAV.md # SouthStar21-style nav implementation plan
│   ├── REFERENCES.md         # pinned sources and licenses
│   ├── RESEARCH.md           # findings, evidence, open questions
│   └── ROADMAP.md            # staged plan with exit criteria
├── patches/                  # Kotlin patch definitions (scaffold only)
├── extensions/               # shared ProGuard rules; runtime module in Phase 1
└── .github/workflows/        # CI build workflow
```

The Gradle files are adapted from
[MorpheApp/morphe-patches-template](https://github.com/MorpheApp/morphe-patches-template)
(pinned in [docs/REFERENCES.md](docs/REFERENCES.md)). The build tooling copy
(`patches/src/main/kotlin/util/PatchListGenerator.kt`) keeps its upstream copyright header.
The SouthStar21 Instagram extension sources under `extensions/glass/src/main/java`
are copied from southstar21 commit `b5de90d960cf7bad0ee802950fa60186eb003a7c`
(GPLv3; copyright headers preserved, files marked as modified). See
[NOTICE](NOTICE).

## Building

Requirements: JDK 21, Android SDK not required for the patch bundle itself.

```bash
./gradlew :patches:buildAndroid
```

The bundle is written to `patches/build/libs/patches-*.mpp`.

The bundle build is verified in CI: [run 48970026887](https://github.com/zyperrISHERE/Morphe-Liquid-glass/actions/runs/48970026887)
built commit `740fd01` successfully on 2026-12-12, including the Android-API signature check.
That run produced an **empty** bundle: it proves the scaffold compiles, not that any patch
applies to YouTube. Local builds are not possible in the research environment (no JDK); CI is
the validation path.

## Documentation

- [Research findings](docs/RESEARCH.md) — what was inspected, what is verified, what is not.
- [Implementation plan: SouthStar21-style Liquid Glass navigation](docs/PLAN-SOUTHSTAR21-NAV.md) — reuse analysis and integration plan.
- [Architecture](docs/ARCHITECTURE.md) — proposed runtime, patch map, performance and safety rules.
- [Roadmap](docs/ROADMAP.md) — phases, deliverables, exit criteria.
- [Compatibility](docs/COMPATIBILITY.md) — YouTube versions, Android API levels, device matrix.
- [Installation](docs/INSTALLATION.md) — build and install with Morphe tools.
- [References](docs/REFERENCES.md) — pinned commits, licenses, primary sources.
- [AGENTS.md](AGENTS.md) — contribution and research rules.

## License

GNU General Public License v3.0. See [LICENSE](LICENSE) and [NOTICE](NOTICE).
