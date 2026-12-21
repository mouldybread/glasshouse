# Third-party notices

Glassworks' own code is MIT ([LICENSE](LICENSE)), except the Glassworks core, which is MPL-2.0
([its README](pane-api/src/main/java/dev/glassworks/README.md#licence)). This file lists the third-party code that the
project distributes: in the app's APK. For each part it gives the version, the licence
(as an SPDX identifier), where it comes from and where its source is. The libraries published to Maven
Central (`dev.glassworks:*`, [docs/releasing.md](docs/releasing.md#libraries)) contain only this
project's MIT code and the ported files named under [Code ported into the app](#code-ported-into-the-app); their
dependencies come from Maven Central under their own licences.

The full licence texts are in [`LICENSES/`](LICENSES), named by SPDX identifier. Those files are the
standard texts. The copyright holders are named under each component below. The app shows this file
and those texts under **Open source licences** in its hidden settings: tap the top-left corner five
times.

**Frames credit the work they stand on.** This file covers code we distribute. Some frames also rely
on other people's work: another project's Android image, an exploit, a tool or research. Each frame
names those people in its `frame.json` `credits`, and glassworks.dev and the frame's README
show them where that work is used ([frames/README.md](frames/README.md#credits)). A new frame that
uses someone else's work adds a credit, whether or not it is listed here.

Checked against the code on 2026-11-10. `checkThirdPartyNotices` in
`frames/generic-android/android/build.gradle.kts` fails a release build if a library in the APK is
missing from section 1.

## Contents

1. [The app APK](#1-the-app-apk)
2. [Not distributed by this project](#2-not-distributed-by-this-project)
3. [Corresponding source for GPL, LGPL and MPL parts](#3-corresponding-source-for-gpl-lgpl-and-mpl-parts)

---

## 1. The app APK

`com.tpn.glasshouse`, built from [`frames/generic-android/android`](frames/generic-android/android). These are the libraries in the APK: the release runtime classpath
of `:generic-android`, including transitive dependencies. The versions are the ones Gradle resolves.

### GeckoView (browser engine)

- Module: `org.mozilla.geckoview:geckoview-armeabi-v7a:159.0.20261102144711` (the armeabi-v7a APK),
  `org.mozilla.geckoview:geckoview-arm64-v8a:159.0.20261102144711` (the arm64-v8a APK)
- Licence: MPL-2.0. Some engine libraries are LGPL-2.1-or-later: `liblgpllibs.so`, and
  `libmozavcodec.so`/`libmozavutil.so` (parts of FFmpeg). Other parts are under other free licences.
- Copyright: Mozilla Foundation and contributors
- Upstream: https://geckoview.dev
- Source: mozilla-release revision `7b34a03a910d0385299f4a9f27aa585a786862d8`,
  https://hg.mozilla.org/releases/mozilla-release/rev/7b34a03a910d0385299f4a9f27aa585a786862d8
- GeckoView's own list of the third-party code it contains, with every licence text, is inside the
  APK (`about:license`, in `assets/omni.ja`). It is also at
  https://hg.mozilla.org/releases/mozilla-release/file/7b34a03a910d0385299f4a9f27aa585a786862d8/toolkit/content/license.html

### Libraries the app uses directly

- **Bouncy Castle** (provider) 1.80: `org.bouncycastle:bcprov-jdk18on:1.80`. MIT (the "Bouncy Castle
  Licence" is the MIT text). Copyright (c) 2000-2023 The Legion of the Bouncy Castle Inc.
  (https://www.bouncycastle.org). Source: https://github.com/bcgit/bc-java (tag `r1rv80`).
- **AndroidX Media3** 1.11.1 (ExoPlayer): Apache-2.0, Copyright The Android Open Source Project.
  https://github.com/androidx/media (tag `1.11.1`). Modules: `androidx.media3:media3-exoplayer:1.11.1`,
  `androidx.media3:media3-common:1.11.1`, `androidx.media3:media3-container:1.11.1`,
  `androidx.media3:media3-database:1.11.1`, `androidx.media3:media3-datasource:1.11.1`,
  `androidx.media3:media3-decoder:1.11.1`, `androidx.media3:media3-extractor:1.11.1`,
  `androidx.media3:media3-exoplayer-hls:1.11.1`.
- **ZXing** core 3.5.3: `com.google.zxing:core:3.5.3`. Apache-2.0, Copyright ZXing authors.
  https://github.com/zxing/zxing (tag `zxing-3.5.3`).
- **AndroidSVG** 1.4: `com.caverock:androidsvg-aar:1.4`. Apache-2.0, Copyright 2013 Paul LeBeau, Cave Rock Software
  Ltd. https://github.com/BigBadaboom/androidsvg (tag `v1.4`). Vitro draws SVG pictures by URL with it (#1804).

### Code ported into the app

- **button-card** (the card's config merging, its `state:` matching, its color rules and its stylesheet's grid
  layouts, for Vitro's native `custom:button-card`). MIT, Copyright (c) 2018, Alexandre Garcia. Ported from
  https://github.com/custom-cards/button-card at tag `v7.0.1` (`src/button-card.ts`, `src/helpers.ts`,
  `src/styles.ts`, `src/common/state_color.ts`) to Kotlin in
  `engines/engine-vitro/src/main/java/dev/glassworks/engine/vitro/cards/ButtonCardModel.kt`, `CustomButtonCard.kt`,
  `ButtonCardCss.kt` and `ButtonCardGrid.kt`, and to TypeScript in `site/src/lib/vitroButtonCard.ts`. Those files stay under MIT.
- **clock-weather-card** (its config resolution, forecast rows, temperature bars, number and temperature formatting
  and layout, and its own words in `locales/*.json`, for Vitro's native `custom:clock-weather-card`). MIT, Copyright
  (c) 2026 Patrick Kissling. Ported from https://github.com/pkissling/clock-weather-card at tag `v3.1.0` to Kotlin in
  `engines/engine-vitro/src/main/java/dev/glassworks/engine/vitro/cards/ClockWeatherCard.kt`,
  `ClockWeatherCardParts.kt`, `ClockWeatherListGrid.kt` and `ClockWeatherCardModel.kt`, which stay under MIT; its
  translations, flattened, in
  `dev/glassworks/engine/vitro/cwc/locales.json` (Java resources).
- **culori** (the OKLCH, OKLab and linear-sRGB conversions, `formatHex` and WCAG luminance, for the primary palette
  HA 2026.12 generates for a custom theme). MIT, Copyright (c) 2018 Dan Burzo. Ported from culori 4.0.2 (the version
  Home Assistant's frontend 20261125.1 bundles; `src/oklab/`, `src/lrgb/`, `src/lch/`, `src/formatter.js`,
  `src/wcag.js`), https://github.com/Evercoder/culori, to Kotlin in
  `engines/engine-vitro/src/main/java/dev/glassworks/engine/vitro/theme/HaPalette.kt`, with the Lab conversion and
  `labBrighten`/`labDarken` HA's `convert-color.ts` takes from **chroma.js** (BSD-3-Clause, Copyright (c) 2011-2019,
  Gregor Aisch, https://github.com/gka/chroma.js). That file's culori and chroma.js parts stay under their licenses.
- **weather-card** (its layout, units and icon names, for Vitro's native `custom:weather-card`). MIT, Copyright (c)
  2019 Bram Kragten. Ported from https://github.com/bramkragten/weather-card at tag `v1.5.0` in
  `engines/engine-vitro/src/main/java/dev/glassworks/engine/vitro/cards/LegacyWeatherCard.kt`. The card's icons are
  not in the app: Vitro loads them from the address the card names, as the browser does.
- **swipe-card** and the **Swiper** pagination it shows (the pager's sizing and its bullets, for Vitro's native
  `custom:swipe-card`). swipe-card: MIT (its `package.json`), Bram Kragten, https://github.com/bramkragten/swipe-card at
  tag `v5.0.0`. Swiper 6: MIT, Copyright (c) Vladimir Kharlampidi, https://github.com/nolimits4web/swiper. Ported in
  `engines/engine-vitro/src/main/java/dev/glassworks/engine/vitro/cards/SwipeCard.kt`, which stays under MIT.
- **Fuse.js** (its index of weighted keys and field-length norms, its bitap fuzzy match, its diacritics stripping,
  its scoring and its `$and`/`$or` logical search, for the pickers of Vitro's native pages: HA's History panel's
  add-target picker). Apache-2.0 (`LICENSES/Apache-2.0.txt`), Copyright (c) 2026 Kiro Risk (http://kiro.me). Ported
  from Fuse.js 7.5.0 (https://github.com/krisk/Fuse, the version Home Assistant's frontend 20261125.1 pins), with Home
  Assistant's own search on top of it (`src/resources/fuseMultiTerm.ts`, Apache-2.0, Home Assistant contributors,
  https://github.com/home-assistant/frontend tag `20261125.1`), to Kotlin in
  `engines/engine-vitro/src/main/java/dev/glassworks/engine/vitro/panels/search/FuseSearch.kt`, which stays under
  Apache-2.0 and says what it leaves out (extended and token search, string lists, match indices). Fuse.js ships no
  NOTICE file. `tools/vitro-parity/fuse-oracle.mjs` runs the original on the real Fuse.js to check the port; Fuse.js is
  a development dependency of that tool, not in the APK.

### Kotlin and AndroidX

Apache-2.0. Kotlin is Copyright JetBrains s.r.o. and Kotlin Programming Language contributors
(https://github.com/JetBrains/kotlin, https://github.com/Kotlin/kotlinx.coroutines). AndroidX is
Copyright The Android Open Source Project (https://cs.android.com/androidx/platform/frameworks/support,
https://developer.android.com/jetpack/androidx). Most of them come in through GeckoView and Media3.

- `org.jetbrains.kotlin:kotlin-stdlib:2.4.20`
- `org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0`
- `org.jetbrains.kotlinx:kotlinx-coroutines-core:1.9.0`
- `org.jetbrains.kotlinx:kotlinx-coroutines-core-jvm:1.9.0`
- `org.jetbrains.kotlinx:kotlinx-coroutines-bom:1.9.0` (version list only, no code)
- `org.jetbrains:annotations:23.0.0` (https://github.com/JetBrains/java-annotations)
- `androidx.annotation:annotation:1.11.0`
- `androidx.annotation:annotation-jvm:1.11.0`
- `androidx.annotation:annotation-experimental:1.6.0`
- `androidx.arch.core:core-common:2.2.0`
- `androidx.arch.core:core-runtime:2.2.0`
- `androidx.collection:collection:1.6.0`
- `androidx.collection:collection-jvm:1.6.0`
- `androidx.concurrent:concurrent-futures:1.2.0`
- `androidx.core:core:1.19.1`
- `androidx.core:core-viewtree:1.0.0`
- `androidx.exifinterface:exifinterface:1.3.6`
- `androidx.interpolator:interpolator:1.0.0`
- `androidx.lifecycle:lifecycle-common:2.11.0`
- `androidx.lifecycle:lifecycle-common-jvm:2.11.0`
- `androidx.lifecycle:lifecycle-process:2.11.0`
- `androidx.lifecycle:lifecycle-runtime:2.11.0`
- `androidx.lifecycle:lifecycle-runtime-android:2.11.0`
- `androidx.profileinstaller:profileinstaller:1.4.0`
- `androidx.startup:startup-runtime:1.1.1`
- `androidx.tracing:tracing:1.2.0`
- `androidx.versionedparcelable:versionedparcelable:1.1.1`

### Other open-source libraries pulled in by GeckoView or Media3

All Apache-2.0.

- **Guava** (Copyright The Guava Authors, https://github.com/google/guava):
  `com.google.guava:guava:33.3.1-android`, `com.google.guava:failureaccess:1.0.2`,
  `com.google.guava:listenablefuture:9999.0-empty-to-avoid-conflict-with-guava` (an empty placeholder).
- **SnakeYAML** 2.2: `org.yaml:snakeyaml:2.2`. Copyright (c) 2008, SnakeYAML.
  https://bitbucket.org/snakeyaml/snakeyaml
- **JSpecify** 1.0.0: `org.jspecify:jspecify:1.0.0`. Copyright The JSpecify Authors.
  https://github.com/jspecify/jspecify

### Not included: Google Play services client libraries

GeckoView depends on Google's proprietary Play services client libraries (`play-services-fido`,
`-base`, `-basement`, `-tasks`) for WebAuthn/passkeys. The app's build excludes them
(`engines/engine-gecko/build.gradle.kts`), as Firefox's F-Droid builds do: the panel has no Google Play services,
so they could never run. Passkey sign-in is therefore not available in the kiosk's browser.

### Assets in the APK

- `assets/extension/` (the built-in kiosk web extension): this project, MIT.
- `assets/licenses/`: this file and `LICENSES/`, copied at build time.
- `res/font/inter.ttf`: **Inter** 4.001, the variable font (weight and optical-size axes), unmodified.
  - Licence: OFL-1.1 (SIL Open Font License 1.1)
  - Copyright: 2020 The Inter Project Authors
  - Upstream: https://github.com/rsms/inter
  - Source: google/fonts, `ofl/inter/Inter[opsz,wght].ttf` at commit
    `e1d6480102fed30739fead0faee463101f892c8f` (SHA-256
    `29160a80ff49ddcab2c97711247e08b1fab27a484a329ce8b813d820dc559031`)
  - Used by the app's own screens: voice overlay, timers, settings menu, setup and loading screens.
- `assets/setup/`: the setup page the panel serves at `/setup` (#34), a build of Kiln's setup steps
  (`kiln/apps/kiln/lan/`). This project's code is MIT. It bundles:
  - **React** and **React DOM** 19.3.0, **scheduler** 0.28.0: MIT, "Copyright (c) Meta Platforms, Inc.
    and affiliates." https://github.com/facebook/react. Their `@license` headers stay in `setup.js`.
  - **Radix Primitives** `@radix-ui/react-radio-group` 1.5.1 and `@radix-ui/react-collapsible` 1.2.1,
    with the `@radix-ui/*` packages they use: MIT,
    "Copyright (c) 2022 WorkOS". https://github.com/radix-ui/primitives
  - The licence text: `LICENSES/MIT.txt`.
- `assets/vitro-mdi.tsv.gz` (in APKs that carry the Vitro engine, `engines/engine-vitro`): **Material Design
  Icons**, `@mdi/svg` 7.4.47, all 7,447 icons. Only the `d` path data of each SVG, unmodified, stored as a
  gzipped `name<TAB>pathData` table that `tools/vitro/update_mdi_icons.py` regenerates from the npm tarball.
  - Licence: Apache-2.0 (`LICENSES/Apache-2.0.txt`)
  - Copyright: Pictogrammers (Austin Andrews and contributors)
  - Upstream: https://pictogrammers.com/library/mdi/
  - Source: https://github.com/Templarian/MaterialDesign-SVG (npm `@mdi/svg` 7.4.47)
  - Used by Vitro to draw the same icons Home Assistant shows.
- `dev/glassworks/engine/vitro/meteocons.txt` (a Java resource, in APKs that carry the Vitro engine): **Meteocons**,
  `@meteocons/svg-static` 3.0.0-next.10 (the version clock-weather-card 3.1.0 bundles), the 22 weather icons
  clock-weather-card shows in each of its four styles (`fill`, `flat`, `line`, `monochrome`), 88 SVG files in one file
  (each after a `#meteocon <style>/<name>` line). Modified: the ids nothing references are dropped and the
  coordinates rounded to 2 decimals (a 128-unit canvas), to keep the APK small.
  - Licence: MIT (`LICENSES/MIT.txt`)
  - Copyright: (c) 2020-present Bas Milius
  - Upstream: https://github.com/basmilius/meteocons (npm `@meteocons/svg-static`)
  - Used by Vitro to draw clock-weather-card's icons as the card does.
- `dev/glassworks/engine/vitro/locale/*.json` (Java resources, in APKs that carry the Vitro engine): Vitro's
  **locale tables**, the number marks, plural rules, relative-time patterns, narrow unit amounts and lists, month,
  weekday and day-period names and week data it formats numbers, dates, times and durations with. They are **Unicode CLDR** data, captured by
  `tools/vitro-parity/locale-data.mjs` from the `Intl` of Chromium 141.0.7390.37, as `languages.json` records (ICU 74
  data with CLDR 44.1, read from that build's `icudtl.dat`), and, for the 16 languages whose tables say
  `"source":"node"`, from Node.js's ICU, whose version `languages.json` records (ICU 78.3 with CLDR 48.0 since the
  2026-12-18 capture; a `locale-data.mjs --duration-only` run records the Node.js ICU of their narrow unit amounts
  and list as `durationNode`).
  - Licence: Unicode-3.0 (`LICENSES/Unicode-3.0.txt`)
  - Copyright: © 1991-2025 Unicode, Inc.
  - Upstream: https://cldr.unicode.org
  - Source: https://github.com/unicode-org/cldr (through ICU, https://github.com/unicode-org/icu)
- `dev/glassworks/engine/vitro/calendar/fullcalendar-locales.json` (a Java resource, in APKs that carry the Vitro
  engine): **FullCalendar**'s locale strings for "All-day" (`allDayText`), "No events to display"
  (`noEventsText`), and overflow links (`moreLinkText`, including function-valued `pre + count + post` formatters
  recorded as `{n}` templates), from FullCalendar 7.1.5's `locales-all` as Home Assistant frontend 20261125.5 bundles
  it, recorded by `tools/vitro-parity/fullcalendar-locales.mjs`. Vitro's calendar card shows them in the profile's
  language, as Home Assistant's does.
  - Licence: MIT (`LICENSES/MIT.txt`)
  - Copyright: Copyright (c) 2026 Adam Shaw
  - Upstream: https://fullcalendar.io
  - Source: https://github.com/fullcalendar/fullcalendar (npm `fullcalendar` 7.1.5)
- `dev/glassworks/engine/vitro/theme/ha-root-vars.json` (a Java resource, in APKs that carry the Vitro engine): the
  **Home Assistant frontend**'s default CSS variables, the names and values its page defines on `:root` with its
  default theme in light and dark mode, as Home Assistant frontend 20261125.1 (HA 2026.12) declares them, recorded by
  `tools/vitro-parity/ha-root-vars.mjs`. Vitro's islands start their page from them, as a card in Home Assistant's
  page inherits them.
  - Licence: Apache-2.0 (`LICENSES/Apache-2.0.txt`)
  - Copyright: Home Assistant contributors
  - Upstream: https://github.com/home-assistant/frontend (tag `20261125.1`)
- `dev/glassworks/engine/vitro/ui/HaBrandIcons.kt` (in APKs that carry the Vitro engine): the **Home Assistant
  frontend**'s five icon paths that its `ha-icon` draws in place of Material Design Icons' (`home-assistant`,
  `music-assistant`, `esphome`, `matter`, `mqtt`), the path data of `src/resources/*-logo-svg.ts` at frontend
  20261125.1 (HA 2026.12), unmodified. Those paths stay under Apache-2.0.
  - Licence: Apache-2.0 (`LICENSES/Apache-2.0.txt`)
  - Copyright: Home Assistant contributors
  - Upstream: https://github.com/home-assistant/frontend (tag `20261125.1`)
- `dev.glassworks.platform.HttpsTrust` (in the code, as text): **ISRG Root X1**, Let's Encrypt's root CA
  certificate, unmodified, from https://letsencrypt.org/certs/isrgrootx1.pem (SHA-256
  `96bcec06264976f37460779acf28c5a7cfe8a3c0aae11a8ffcee05c0bddf08c6`, the same file as AOSP's
  `system/ca-certificates/files/6187b673.0`). A public certificate published for anyone to trust; its
  publisher attaches no licence terms, and every OS and browser CA store ships it. The app trusts it next to
  the system store on Android 6 and 7.0 only, which lack it (#456,
  [android-ca-roots.md](docs/research/android-ca-roots.md)).
- GeckoView's `omni.ja` has its own assets, such as the Liberation fonts used by its PDF viewer (SIL OFL 1.1). Those are listed in `about:license`.

### Not in the APK

- Vitro’s reference capture downloads **Noto Sans Thai** 1.04 Regular and Bold from
  [Android 10](https://android.googlesource.com/platform/external/noto-fonts/+/refs/tags/android-10.0.0_r47/other/).
  Copyright 2011 Google Inc. All Rights Reserved. SIL Open Font License 1.1 (`LICENSES/OFL-1.1.txt`).
  The capture uses both files unmodified.

- JUnit 4.13.2 (EPL-1.0) and org.json 20250517 (Public Domain) are used only by the unit tests.
- Bouncy Castle `bcpkix-jdk18on` 1.80 (Bouncy Castle Licence, MIT-style) makes made-up certificates in
  `HttpsTrustTest`, a unit test only. `pane-api/src/test/resources/dev/glassworks/platform/githubusercontent-chain-2026-11-16.pem`
  is the public certificate chain `raw.githubusercontent.com` served on 2026-11-16, a test fixture.
- `panes/assist/src/test/resources/mww_clip.wav` (a unit test fixture, not in the APK): speech
  synthesised with Piper's `en_US-kristin-medium` voice (https://huggingface.co/rhasspy/piper-voices,
  MIT; trained from scratch on public-domain LibriVox recordings) by `tools/voice/mww_reference.py`.
  No recording of a person.
- `engines/engine-vitro/src/test/ha-frontend/hass-types.ts` (Vitro's island contract test, not in the APK): the
  `HomeAssistant` interfaces of home-assistant/frontend's `src/types.ts` (commit
  `421f8b19861cacc162da79a0459f522db2c1ec30`) and the public members of home-assistant-js-websocket's `Connection`
  (commit `afcb55a4f76fa9855de52ea8fdb9717c314da267`), trimmed. Apache-2.0 (`LICENSES/Apache-2.0.txt`), Copyright
  Home Assistant contributors and Paulus Schoutsen and contributors.
- `engines/engine-vitro/src/test/parity/fixtures/fonts/` (Vitro's web-font tests and parity cases, not in the APK):
  three fonts from google/fonts at commit `83c62e30d87daa70216dab6b984d00d20d96d585`, subset to Latin with
  fontTools `pyftsubset` and saved as TTF, WOFF and WOFF2. None has a Reserved Font Name. Licence: OFL-1.1
  (`LICENSES/OFL-1.1.txt`; each font's own `OFL.txt` sits next to it).
  - **Bitter** (`ofl/bitter/Bitter[wght].ttf`, SHA-256 `ef2b9a711fb02f1e5823b34da1b7450e0fc76793b7d733a8b41006e24916d4a7`):
    Copyright 2011 The Bitter Project Authors.
  - **Pacifico** (`ofl/pacifico/Pacifico-Regular.ttf`, SHA-256 `5b6c0d5334a7bf77dea52b975c5a0c408878c0f7115ed5b6fb151f634b7bf701`):
    Copyright 2018 The Pacifico Project Authors.
  - **Comic Neue** (`ofl/comicneue/ComicNeue-Regular.ttf` and `-Bold.ttf`, SHA-256
    `a0ee5a37c8b27c4db0700137d928598b1e23b0089e1546a8961909176b779360` and
    `3e7e5fccfd7e0788f317b43312151c1bd5cf058c9697a8d83eac3939050bd61e`): Copyright 2014 The Comic Neue Project Authors.

---

## 2. Not distributed by this project

- **microWakeWord models** (Apache-2.0, Copyright Kevin Ahrendt): `okay_nabu`, `hey_jarvis`,
  `alexa`, `hey_mycroft` from https://github.com/esphome/micro-wake-word-models (`models/v2` at commit
  `40ff33f57f8fc6ad71a75ef085abbf742495b225`). The panel downloads them itself and checks their
  SHA-256.
- **Home Assistant frontend** (`home-assistant-frontend` 20261028.5, the build HA 2026.11 serves):
  Apache-2.0 ([`LICENSES/Apache-2.0.txt`](LICENSES/Apache-2.0.txt)), Copyright Home Assistant
  contributors, https://github.com/home-assistant/frontend (tag `20261028.5`). Clarity, the perf test
  in `tools/perf`, downloads the wheel from PyPI on the computer that runs the test, checks its
  SHA-256 (`df2af7a4…4258730`, `tools/perf/hafrontend.py`), and serves it to the panel under test,
  from that computer. Its files are served as they are, except its `index.html` template, which is
  filled in with the test's harness script added first (`tools/perf/fakeha.py`). The project neither
  ships nor hosts it.
  Vitro's parity harness pins its own build the same way: `home-assistant-frontend` 20261125.1, the build HA
  2026.12 serves (tag `20261125.1`, SHA-256 `56292fc5…72429df89`, `tools/vitro-parity/frontend_pin.py`), fetched
  and checked on the computer that captures the references and served there to a headless Chromium.
- **Vitro's parity references** (`engines/engine-vitro/src/test/parity/refs/*/*.png`, test data in the repo,
  #793): screenshots of the Home Assistant frontend (the build HA 2026.12 serves, 20261125.1, and for the `ha2611-*` cases HA 2026.11's 20261028.5; Apache-2.0, as above)
  drawing single cards, made by `tools/vitro-parity/capture.mjs` in a headless Chromium, with the Material
  Design Icons and Roboto it serves. One frontend file is kept as it is, for a card that shows it:
  `engines/engine-vitro/src/test/parity/assets/static/icons/favicon-192x192.png`, the frontend's app icon
  (Apache-2.0, Copyright Home Assistant contributors, [`LICENSES/Apache-2.0.txt`](LICENSES/Apache-2.0.txt)).
  Unlike the rest of this section, both **are distributed, in the source tree**, under Apache-2.0 with this
  notice. Neither is in an APK, the bundle or a web page.
  Since the references come from the parity harness's fake Home Assistant (`tools/vitro-parity/fakehome.py`),
  they draw made-up fixtures: the album art and person picture they show
  (`engines/engine-vitro/src/test/parity/fixtures/images/`) are drawn by `tools/vitro-parity/fixture_images.py`
  (this project's, MIT).
- **Home Assistant core's entity texts and icons** (`tools/vitro-parity/hacore-2026.12.2.json`, and for the cases
  that keep HA 2026.11's references `hacore-2026.11.3.json`, test data in the repo): the `entity_component`, `entity`
  and `title` parts of each integration's `translations/en.json`, and of its German, French, Hebrew and Russian
  translations, and the `entity_component`/`entity` parts of its `icons.json`, unmodified, cut by
  `tools/vitro-parity/hacore.py` from the `homeassistant` 2026.12.2 wheel on PyPI (SHA-256 `ba1da4da…870ef6e6`) and
  the 2026.11.3 wheel (SHA-256 `1812e29d…fd97348d`).
  Apache-2.0 ([`LICENSES/Apache-2.0.txt`](LICENSES/Apache-2.0.txt)), Copyright Home Assistant contributors,
  https://github.com/home-assistant/core (tags `2026.12.2` and `2026.11.3`). **Distributed in the source tree** under
  Apache-2.0 with this notice; not in an APK, the bundle or a web page. The parity harness's fake HA answers the
  frontend's `frontend/get_translations` and `frontend/get_icons` with it.
- **Home Assistant frontend's English, German, French and Russian UI strings**
  (`engines/engine-vitro/src/test/resources/dev/glassworks/engine/vitro/locale/strings-{en,de,fr,ru}.json`, test data
  in the repo): the values, unmodified, of the frontend keys Vitro's code names, copied from the pinned frontend
  20261125.1's `static/translations` by `tools/vitro-parity/locale-data.mjs`. Apache-2.0
  ([`LICENSES/Apache-2.0.txt`](LICENSES/Apache-2.0.txt)), Copyright Home Assistant contributors,
  https://github.com/home-assistant/frontend (tag `20261125.1`). **Distributed in the source tree** under
  Apache-2.0 with this notice; not in an APK, the bundle or a web page. Vitro's tests read them; on a panel, Vitro
  reads HA's strings from the signed-in Home Assistant.
- **Community Lovelace cards** (host only, test inputs of the parity harness): `tools/vitro-parity/cards.py`
  downloads each from its GitHub release (or its repo at the tag, as HACS does), pinned by release and by the
  SHA-256 of every file in `tools/vitro-parity/cards.json`, into a cache on the computer that captures the
  references, and the fake Home Assistant serves them to a headless Chromium there. None is in the repo, an APK
  or a web page; only the screenshots of what they draw are kept (with the references). Licences, read from each
  repository on 2026-11-24: Mushroom v5.3.0 (Apache-2.0, Paul Bottein), card-mod v4.2.1,
  layout-card v2.4.7 and auto-entities v1.16.1 (MIT, Copyright Thomas Lovén), stack-in-card 0.2.0 and
  bar-card 3.2.0 (MIT, Copyright Custom cards for Home Assistant), mini-graph-card v0.13.0 and mini-media-player v1.16.12 (MIT, Copyright
  Karl Kihlström), Bubble Card v3.4.3 (MIT, Copyright Cloos), vertical-stack-in-card v1.1.4 (MIT, Copyright
  Ofek Ashery), clock-weather-card v3.1.0 (MIT, Copyright Patrick Kissling; its weather icons are Meteocons,
  MIT, Copyright Bas Milius) modern-circular-gauge v0.15.0 (MIT, Copyright Stanisław Krzeptowski), and, for the island checks only, battery-state-card v4.3.0
  (MIT, Copyright Max Chodorowski), scheduler-card v4.0.20 (Apache-2.0, Niels Faber) and calendar-card-pro v6.0.0 (MIT, Copyright Alex Pfau), read 2026-11-25;
  button-card v7.1.1 (MIT, Copyright Alexandre Garcia; its bundled dependencies are MIT, BSD-3-Clause, ISC and
  Apache-2.0), read 2026-12-02; apexcharts-card v2.2.3 (MIT, Copyright Jérôme Wiedemann), read 2026-12-02. Its
  bundle includes ApexCharts 5.3.3, which is not MIT: ApexCharts 5 is dual-licensed, under a free community licence
  for organizations with less than 2 million USD of annual revenue (the tier this project uses) or a paid commercial
  licence. It is used only to draw test references, in CI and on developers' machines, and is never redistributed:
  not committed, not in an APK, the bundle or a web page.
- **Jinja2** (BSD-3-Clause, Copyright Pallets, host only): the parity harness's fake HA renders templates with
  the jinja2 already installed on the computer that captures the references. Nothing of it is in the repo.
- **Home Assistant core's icon data** (the `icons.json` of the integrations Clarity's fake Home
  Assistant loads, from `home-assistant/core` 2026.11.0, commit `74cf5a49…`): Apache-2.0
  ([`LICENSES/Apache-2.0.txt`](LICENSES/Apache-2.0.txt)), Copyright Home Assistant contributors,
  https://github.com/home-assistant/core. Kept as data in `tools/perf/haicons.json`, with each file's
  SHA-256, written and checked against that commit by `tools/perf/haicons.py`. The fake serves it to
  the panel under test as HA core's `frontend/get_icons` answer. It names icons only; no code, and
  nothing from anyone's install. Nothing from it ships in an app.
- **FFmpeg with libx264** (GPL-2.0-or-later as built with libx264). Clarity's camera streams
  (`tools/perf/camera.py`) run the ffmpeg already on the computer that runs the test, to encode its
  built-in test pattern into the test's HLS segments. Those segments are test data, served to the panel
  under test from that computer. Nothing from ffmpeg or libx264, and none of the segments, ships in
  the app, the bundle or the repo.
- **aiortc and the Python packages it needs** (host only, #202). Clarity's fake Home Assistant answers
  the frontend's WebRTC offers with aiortc (`tools/perf/webrtc.py`), in a venv that
  `tools/perf/webrtcenv.py` makes on the computer that runs the test, from PyPI wheels pinned and
  hash-checked in `tools/perf/webrtc-requirements.txt`. Versions and licences (from each package's
  metadata, 2026-11-13): aiortc 1.16.0, aioice 0.13.0, PyAV (`av`) 18.1.0, pylibsrtp 1.0.0 and
  pycparser 3.12 (BSD-3-Clause); cryptography 50.0.2 (Apache-2.0 OR BSD-3-Clause); pyOpenSSL 26.4.0
  and google-crc32c 1.9.0 (Apache-2.0); pyee 13.0.1 and ifaddr 0.2.0 (MIT); cffi 2.1.1 (MIT-0);
  dnspython 2.9.2 (ISC); typing-extensions 4.16.0 (PSF-2.0). PyAV's wheel bundles FFmpeg built with libx264 and libx265
  (GPL-2.0-or-later), so that FFmpeg is effectively GPL-2.0-or-later, though its build metadata says
  LGPL-3.0-or-later. It is downloaded to the tester's computer only, into a venv of about 93 MB; the
  peer only packs the H.264 that ffmpeg made, and decodes nothing. None of these ships in the app, the bundle or the repo,
  and the project doesn't host them.

---

## 3. Corresponding source for GPL, LGPL and MPL parts

| Component | Licence | Where it ships | Corresponding source |
|---|---|---|---|
| GeckoView | MPL-2.0 (some parts LGPL-2.1-or-later) | APK | https://hg.mozilla.org/releases/mozilla-release/rev/7b34a03a910d0385299f4a9f27aa585a786862d8 |

Questions about source: open an issue at https://github.com/GlassworksHQ/glassworks/issues.
