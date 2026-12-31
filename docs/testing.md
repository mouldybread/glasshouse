# Running the tests

## Commands

The whole unit-test suite, then the debug APK:

```sh
./gradlew testDebugUnitTest assembleDebug
```

The core and the app only, which is what most changes need:

```sh
./gradlew :glassworks-core:testDebugUnitTest :generic-android:testDebugUnitTest
```

A release build first runs `:generic-android:checkThirdPartyNotices`, which fails when a library in the release APK isn't listed, with its version, in `THIRD-PARTY-NOTICES.md`. You can run it alone.

The Python tests under `tools/` run with `python3 -m unittest discover -s tools/<tool>/test` (for example `tools/size/test`).

## Time zone and locale

Some tests depend on the machine's time zone and locale: dates, text and right-to-left layout. Run them in UTC with a UTF-8 locale:

```sh
TZ=UTC LC_ALL=C.UTF-8 ./gradlew testDebugUnitTest
```

On Windows, PowerShell, set the same through the JVM:

```powershell
$env:JAVA_TOOL_OPTIONS = "-Duser.timezone=UTC -Dfile.encoding=UTF-8"
./gradlew testDebugUnitTest assembleDebug --continue
```

On Linux with `TZ=UTC` and a UTF-8 locale, the date, text and RTL failures seen on other machines pass. The `WebFontsTest` and network failures are specific to Windows and still fail there.

## Small machines

Vitro's build runs up to three test JVMs of 2 GB each, on top of the Gradle daemon. On a machine with 8 GB or less, cap it from the command line:

```
TZ=UTC LC_ALL=C.UTF-8 ./gradlew --max-workers=1 -PtestForks=1 :engine-vitro:testDebugUnitTest
```

With one JVM the run takes about 50 minutes, and a few late classes can run out of heap (`WarmedLayersTest`, `WeatherCardTest`, `WebFallbackTest`). They pass when run on their own with `--tests`.

## Known failures

After the sync with upstream `a4cf0858b9`, a full `engine-vitro` run on Linux (UTC, UTF-8) Every module outside `engine-vitro` passes. These five Vitro tests fail by design, because each one tests an upstream feature Glasshouse removed:

| Test | Why |
|---|---|
| `VitroEngineTest.aPageKnowsTheWebContextItOpenedWith` | Upstream rotates a web context per Pocket home on sign-out. Glasshouse has one home, and `WebContexts` is a stub. |
| `TodoPanelTest.aListPickedAfterTheSignOutIsNotTheNextSignInsChoice` | The same web context rotation. |
| `VitroSignInTest.readingHaAuthSignInGenerationDoesNotBlockOnHomeLock` | Reaches into Pocket's `HaAuth.homeLock`, which Glasshouse doesn't have. The lock-free read it guards is covered by `LockOrderTest`, which passes. |
| `VitroFallbackReturnTest.mutedHeaderTapShowsOneTranslatedMessageAndStartsNeitherRoute` | Expects upstream's on-screen panel message and a German translation. Glasshouse has no Assist pane, so the microphone is never muted, and it ships English only. |
| `CalendarPanelTest.anEventWithoutATitleSortsFirstAndHasAWordInTheUsersLanguage` | Its English half passes. Its German half expects a German translation, and Glasshouse ships English only. |

`MainActivitySignInTest` and `MainActivityDefaultDashboardTest` are not compiled at all (root `build.gradle.kts`): they drive upstream's OAuth sign-in app. A full run shows only failures from this list when nothing else is wrong. See [Keeping Vitro in step with upstream](vitro-sync.md) for how the Vitro copy relates to upstream.
