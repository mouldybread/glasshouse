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

## Updating

1. Replace both folders with upstream's current `main`:

   ```sh
   git fetch https://github.com/GlassworksHQ/glassworks main
   git rm -r -q engines/engine-vitro tools/vitro-parity
   git checkout FETCH_HEAD -- engines/engine-vitro tools/vitro-parity
   ```

2. Build the app (`./gradlew :generic-android:assembleDebug -Ps1Abi=arm64-v8a`). If upstream's Vitro needs something the core no longer has, add it to the core shim, as `HaThreadClient.websocketUrl` does.
3. Check that `VITRO_GENERATED_SHARDS` in `pr.yml` still matches what `ParityShardTest` expects.
4. Run the tests ([Running the tests](testing.md)). Compare any failures with the known ones there before blaming the update.
5. Open a pull request. Keep the Vitro copy in its own commit, apart from any core shim change.

## Reference point

The cleanup branched from upstream `a918e118`, the merge-base with upstream `main`. The plan is to tag that commit `upstream-base` once `slim` is merged into `main`, so a later update can list what upstream changed since then.

For what Vitro does on the panel, see [Try Vitro](vitro.md). For updating the Home Assistant frontend that Vitro is checked against, see the [frontend pin runbook](vitro-frontend-pin.md).
