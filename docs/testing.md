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

On Linux with `TZ=UTC` and a UTF-8 locale, the date, text and RTL failures seen on other machines pass. The `WebFontsTest` and network failures are specific to Windows and still fail there.

## Known failures

The last full run on this branch (at `144a884`) ran 7394 tests: 11 failed, 34 were skipped, and `generic-android-debug.apk` built. Ten of the failures also fail on upstream's `a918e1186`, the merge-base with upstream `main`, so they come from the Vitro copy and not from this fork:

| Test | Failing |
|---|---|
| `LogbookCardTest` | 4 |
| `CoreCardParityTest` | 2 |
| `WebFontsTest` | 2 |
| `NativeCardsAndRowsTest` | 1 |
| `ParityHarnessSelfTest` | 1 |

The eleventh, `IslandOriginAndBridgeTest.withoutMemoryEveryStartTakesAnEphemeralPort`, failed once and passed in three of three re-runs. A full run shows only these ten when nothing else is wrong. See [Keeping Vitro in step with upstream](vitro-sync.md) for how the Vitro copy relates to upstream.
