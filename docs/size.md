# APK size

<p>
  <a href="https://www.glassworks.dev/brand#parts">
    <picture>
      <source media="(prefers-color-scheme: dark)" srcset="https://www.glassworks.dev/brand/badge-core-on-dark.svg">
      <img alt="Glassworks Core" src="https://www.glassworks.dev/brand/badge-core-on-light.svg" height="30">
    </picture>
  </a>
</p>

`tools/size/apksize.py` splits a release APK into its parts (the engine, the core, and the libraries more than one of them use), and fails when the APK is over its size budget in `frames/generic-android/budgets.json`. No CI job runs it: `.github/workflows/pr.yml` builds only the debug APK. Run it by hand before a release, or after a dependency change. This is the size half of the frame's budgets; RAM is the other half, measured on the device by [Clarity](perf.md#ram).

## What it reports

`tools/size/apksize.py` reads each APK, and apkanalyzer's dex listing (`apkanalyzer dex packages
--defined-only`, from the Android SDK's command-line tools). For each ABI:

| Part | What is in it |
|---|---|
| Engine (GeckoView) | `org.mozilla.*` and `org.webrtc.*` classes, Gecko's native libraries (`libxul.so` and the rest) and `assets/omni.ja` |
| Engine (Vitro) | The native renderer an app ships beside GeckoView: `dev.glassworks.engine.vitro.*` and its bundled icon table, `assets/vitro-mdi.tsv` (from `vitro-mdi.tsv.gz` in the source, which the build stores decompressed) (`engines` in `parts.json`). Its locale tables (`dev/glassworks/engine/vitro/locale/`, Java resources) still count as Core's |
| Core | Everything else: the shell, `dev.glassworks.*`, the ESPHome libraries, Kotlin, AndroidX, resources, and the core's assets (`assets/extension/`, `assets/dexopt/`, `assets/licenses/`, `assets/blueprints.json`, and `assets/setup/`, the setup page the panel serves at `/setup`) |
| Shared library `<name>` | A library more than one part uses, counted once and in nobody's own total |
| Zip overhead | The APK's own headers and directory |

Each part is split into dex, native, assets and other, in bytes as stored in the APK, so the parts
add up to the file. A release APK built without a signing key is unsigned; a signed one is a few kB larger, by its signature block, which isn't any part's. The dex files' bytes are shared out by apkanalyzer's per-class sizes.

**Which classes and libraries are whose** is in `tools/size/parts.json`, read from
the module build files and the imports in each module's `src/main`. The
longest matching prefix wins; a class nothing matches is the core's. The libraries it names:

| Library | Used by | So |
|---|---|---|
| ZXing | the sign-in QR code | the core's |
| BouncyCastle | `libs/esphome-api` (Noise) and Sendspin | the core's |
| Media3 | Vitro's HLS cameras, and GeckoView ships the same version | shared |

There are no panes in this build, so `panes` in `parts.json` is empty. A new dependency is the core's until `parts.json` says otherwise.

## The assets lint

An asset that isn't the engine's, Vitro's or in `core_assets` (`parts.json`) fails the check.

## Budget

The budget is in `frames/generic-android/budgets.json`, next to its RAM budgets: `size.apk_max_bytes.<abi>`, the whole APK per ABI. Both are 120.00 MB, the maintainer's pick for every frame as of 2026-12-11. Going over exits with status 1 (the report is written either way); bad input, such as an APK whose native libraries aren't its ABI's, exits with 2. The same file has its RAM budgets, which Clarity checks on a device ([perf.md](perf.md#not-in-the-grade) says how they were set). These are project choices, so that growth is a decision, not a drift.

The release build has R8 off (`frames/generic-android/android/build.gradle.kts`, `isMinifyEnabled = false`), so the dex is
the unshrunk code. Turning R8 on would change these numbers and needs its own PR (GeckoView and the
reflection in the app need keep rules).

## Run it locally

```sh
./gradlew :generic-android:assembleRelease -Ps1Abi=arm64-v8a
python3 tools/size/apksize.py report --frame generic-android --apk arm64-v8a=<the release APK> --json size.json --md size.md
python3 -m unittest discover -s tools/size/test
```

The release APK is in `frames/generic-android/android/build/outputs/apk/release/`. Use `-Ps1Abi=armeabi-v7a` and `armeabi-v7a=<APK>` for the 32-bit build. `apkanalyzer` comes from `APKANALYZER`, the `PATH`, or `$ANDROID_HOME/cmdline-tools/latest/bin`.
