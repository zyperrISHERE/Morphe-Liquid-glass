# Installation

How to build this patch bundle and install it with Morphe tools. The bundle currently
contains the build scaffold only: no patch has been applied to a YouTube APK yet, so
installing it changes nothing visually.

The build is verified in CI on every push:
[run 48970026887](https://github.com/zyperrISHERE/Morphe-Liquid-glass/actions/runs/48970026887).

## Prerequisites

- A writable copy of a matching YouTube APK (the compatibility declaration lists the
  accepted APK signatures; patch the matching original APK).
- JDK 21 for local builds; the CI build uses its own toolchain.
- Morphe tools for installation:
  - [Morphe Manager](https://github.com/MorpheApp/morphe-manager) on the phone, or
  - [Morphe Desktop](https://github.com/MorpheApp/morphe-desktop) on the computer.

## Build the bundle

From the repository root:

```bash
./gradlew :patches:buildAndroid
```

The bundle is written to `patches/build/libs/patches-*.mpp`. The CI workflow runs the
same command, so a green CI run is the validation path; local builds are not possible in
the research environment (no JDK).

## Install with Morphe Manager

1. On the phone, open Morphe Manager.
2. Add this repository as a patch source (Expert mode can combine several sources).
3. Select the `Liquid Glass Patches` patch and the YouTube target declared in
   [COMPATIBILITY.md](COMPATIBILITY.md).
4. Patch the matching YouTube APK. The patched APK must be installed over the original
   (a split/APKM bundle is not accepted by the compatibility declaration).

## Install with Morphe Desktop

```bash
cd morphe-desktop
./gradlew build
cd ..

cd Morphe-Liquid-glass
rm patches/build/libs/patches*.mpp
./gradlew :patches:buildAndroid
cd ..

java -Xms1024m -jar morphe-desktop/build/libs/morphe-desktop*-all.jar patch \
    --patches Morphe-Liquid-glass/patches/build/libs/patches*.mpp \
    --out liquid-glass.apk <input.apk> --install
```

## Navigation bar conflict guidance

The official Morphe **Navigation bar** patch already provides the target look for the
bottom navigation bar: its glass option `morphe_navigation_bar_glass` (off by default)
sets YouTube's own translucent/blurred navigation background and wraps the bar in a
floating capsule with tint, rim, shadow and a moving selection indicator, while reusing
the native blur. There is no second nav glass layer in this project.

Conflict guidance for any future version that adds its own nav glass layer:

- Do not enable this project's nav layer at the same time as the official
  `morphe_navigation_bar_glass` option; that would draw two glass layers on the same
  bar.
- A future version must detect the official implementation at runtime (for example by
  reading the `morphe_navigation_bar_glass` setting from the `morphe_prefs`
  SharedPreferences file) and no-op when it is enabled.
- The verified nav anchor fingerprints are recorded in
  [RESEARCH.md](RESEARCH.md) (section 3.6); a runtime hook that uses them has not been
  written because it cannot be verified without the target APK.

The other official glass surfaces (menus, miniplayer) are unaffected by this project.
