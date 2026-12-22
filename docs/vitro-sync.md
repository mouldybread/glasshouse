# Keeping Vitro in step with upstream

Vitro is upstream's native Lovelace renderer. This fork keeps it identical to the `main` branch of `GlassworksHQ/glassworks`, so an update is a copy rather than a merge, and every difference the fork needs lives outside Vitro.

## What is copied

- `engines/engine-vitro`
- `tools/vitro-parity`

Both were taken from upstream `main` in `77e51a2` (PR #2) and are unmodified. That replaced an earlier local edit to Vitro's `ParityShardTest` (`4fcbbc3`, a fixed shard count of 3).

## What the fork adds outside Vitro

| Where | What | Why |
|---|---|---|
| `core`: `HaThreadClient.websocketUrl` (`a05c968`) | Forwards to `HaWebSocket.url` | Upstream's Vitro calls it, so it compiles unchanged |
| `.github/workflows/pr.yml` (`8b95c30`) | `VITRO_GENERATED_SHARDS: 3` in the workflow's `env:` block, before `jobs:` | `ParityShardTest` looks for that line. The workflow runs no parity shards; the line keeps the test, and the copied Vitro, identical to upstream |

The rule: when something in Vitro doesn't build or pass against this fork, change the core shim or `pr.yml`. Never change Vitro.

## The plan

- **Cadence:** once a week. Upstream lands dozens of Vitro commits a day, so a weekly pass keeps each update small enough to review.
- **Method:** copy, never merge or cherry-pick. Vitro is a tightly coupled series of changes (layout fixes build on earlier ones), so taking the whole folder at one upstream commit is simpler than choosing commits. Upstream's right-to-left and parity-test changes come along with it.
- **One commit for the copy:** the Vitro copy goes in its own commit with the upstream SHA in the message. Core shim changes and `pr.yml` changes go in separate commits.
- **Skip quiet weeks:** if step 2 lists nothing, there is nothing to do.
- **Bookmark:** after each sync, push a tag `vitro-synced-YYYY-MM-DD` on the upstream commit that was copied. The first one, `vitro-synced-2026-12-20`, marks `a918e118`, where the fork branched. The tag is a bookmark only. Step 1 is the source of truth, because the copy in `77e51a2` may be newer than that tag.

## Weekly update, step by step

Run these from the repository root on a clean `main`. Use PowerShell or a shell; the commands are the same except step 1's loop.

1. **Find what upstream commit the folders match now.**

   ```powershell
   git remote add upstream https://github.com/GlassworksHQ/glassworks.git   # first time only
   git fetch upstream
   foreach ($c in (git log --format=%H a918e118..upstream/main -- engines/engine-vitro tools/vitro-parity)) {
     git diff --quiet $c HEAD -- engines/engine-vitro tools/vitro-parity
     if ($LASTEXITCODE -eq 0) { "synced at: $c"; break }
   }
   ```

   The first match is the last upstream commit already in the fork. No match means the copy is at `a918e118`, or a later commit that did not touch these folders.

2. **See what is new.** Replace `<synced>` with the SHA from step 1 (or `a918e118`):

   ```powershell
   git log --oneline --no-merges <synced>..upstream/main -- engines/engine-vitro tools/vitro-parity
   ```

   Read the titles. A change to the build script, to a shared API that `core` supplies, or to a file in `core` needs extra care in step 5.

3. **Branch and pin the upstream commit.**

   ```powershell
   $up = git rev-parse upstream/main
   git switch -c sync/vitro-$(Get-Date -Format yyyy-MM-dd)
   ```

4. **Copy Vitro and commit it alone.**

   ```powershell
   git rm -r -q engines/engine-vitro tools/vitro-parity
   git checkout $up -- engines/engine-vitro tools/vitro-parity
   git commit -m "Update Vitro to upstream $($up.Substring(0,10))"
   ```

5. **Build.** `./gradlew :generic-android:assembleDebug -Ps1Abi=arm64-v8a`. If upstream's Vitro needs something the core no longer has, add it to the core shim in a separate commit, as `HaThreadClient.websocketUrl` does. Do not edit Vitro.

6. **Check `VITRO_GENERATED_SHARDS`.** It in `pr.yml` must still match what `ParityShardTest` expects. If the test now wants another count, change `pr.yml`.

7. **Run the tests** ([Running the tests](testing.md)). Compare any failures with the known ones there before blaming the update.

8. **Open a pull request** from `sync/vitro-<date>`. Put the step 2 list in the description.

9. **After merge, bookmark it.**

   ```powershell
   git tag vitro-synced-YYYY-MM-DD $up
   git push origin vitro-synced-YYYY-MM-DD
   ```

10. **Release.** Vitro changes ship with the next release tag (see [Releasing](releasing.md)).

For what Vitro does on the panel, see [Try Vitro](vitro.md). For updating the Home Assistant frontend that Vitro is checked against, see the [frontend pin runbook](vitro-frontend-pin.md).
