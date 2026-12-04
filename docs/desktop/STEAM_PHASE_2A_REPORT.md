# Steam Phase 2A acceptance report

Reviewed `feature/steam-desktop` at `12dd69666369d6d15a96a206730ab6b2d0e70ccf` with the existing 2A.5 desktop demo in the worktree.

## Migration and module boundaries

| Area | Production inventory in shared/commonMain |
|---|---|
| Enums and ships | BattleMapEnum and parser, BattleResultEnum, EndOfGameType, Players, AiDifficulty, ShipType, Ship, ShipMovement, Cruiser, Destroyer, Ghost, Warper and mapOfShips. GameType and its parser were already shared. |
| Map | Battlefield, TinyMapTopology, BattleMapNode and BattleMapRoute. Tiny keeps twelve bidirectional routes, ordered outgoing neighbors, original base IDs and logical positions. |
| Battle models | Location, FleetMove, MovementRecord, BattleSnapshot, BattleLosses, BattleResolution, BattleTurnPhase and BattleTurnState. |
| Deployment | SimplifiedMove, AcceptableLost, SimplifiedShip, toSimplifiedMove and opponentDeployment. |

The planned portable inventory is complete. The shared module builds Android and desktop JVM variants with common contract tests. Android and desktop depend on that module and read the same Tiny topology and ship definitions. Android also uses the shared snapshot, wire DTOs and deployment projection exercised by the desktop demo. The source inventory found no duplicate migrated declarations or Android, Firebase, Sentry or JVM imports in commonMain. The Android app retains resource mappings and ship parsing diagnostics, engine algorithms, combat, AI, coordinator, timers, rendering, room and player session models, Firebase and scored settlement. RoomStatus, tutorial Tasks, movement UI state and Firebase-backed PlayerData are outside the approved portable inventory.

The source diff against 2A.0 removes only moved data declarations from engine, combat and coordinator files. The AI source matches the baseline. The regression results support all approved B-01 through B-06 corrections, including the loss budget of six on both original bases, ordered persistent IDs, undo, atomic command rejection, opening redistribution and encounter resolution. Firebase mapper fixtures exercised the existing payload shape offline.

## Validation

| Check | Result |
|---|---|
| Wrapper debug assembly and full Android unit suite | Passed. 96 discovered, 94 passed, 2 opt-in batches skipped, zero failures. |
| Wrapper shared desktop and Android host tests | 18 passed on each target, zero failures or skips. These are two executions of the common suite. |
| Wrapper desktop distributable | Passed, up to date for the existing Phase 2A.5 demo. |
| Desktop image inspection | Passed. 192 files, 48 archives, 10,177 entries, one Skiko DLL, zero flagged paths or credential markers. |
| Focused Android regressions | 28 passed, zero failures or skips. Covered fleet identity and selected second same-type ship, undo, immutable base budgets, command rejection, opening deployment and retry, scored settlement and Firebase DTO mapping. |
| Android coverage | Existing createDebugUnitTestCoverageReport with battleCoverage enabled succeeded. Android reran 94 passes and two opt-in skips. JaCoCo reports 16% instructions and 17% branches across the app. |
| Windows packaged smoke | Passed. Gravity Game launched with Java environment overrides cleared and loaded the bundled runtime/bin/server/jvm.dll. The window process and launcher both returned 0 after normal close. The rendered values were inspected in 2A.5. |
| Android API 37 emulator | Offline APK installation and MainActivity display verified on retry. The activity wait command timed out, then ActivityTaskManager logged display at 21.199 s and the activity was confirmed top-resumed with a live process. The read-only emulator was stopped afterward. |
| Hands-on Android battle/resize checks, clean Windows VM, live Firebase and minified release | NOT RUN. |

The full wrapper invocation used `--offline` and explicitly reran the unit tasks. The filtered tests and coverage ran via Android Studio Gradle. Relative to 2A.0, Android gained four passing cases covering directed movement, the two mapper contracts and the atomic cross-move. Each shared target gained fifteen passing common cases. The focused run is a subset of the full Android suite, and the two opt-in batches each ran separately.

## Exact-ID replay comparison

| Existing harness and seed range | P1 wins | P2 wins | Draws | Turn limits | Turns | Actions | P1/P2 casualties |
|---|---:|---:|---:|---:|---:|---:|---:|
| Legacy-size HeadlessBattleTest, 1000–1099 | 16 | 7 | 77 | 0 | 321 | 1500 | 188/188 |
| ExpandedBattleSimulationTest, 1000–1999 | 306 | 284 | 385 | 25 | 3726 | 19961 | 2016/1982 |

Both used `battleSeed=1000` and `battleExactIds=true`, with 100 and 1000 scenarios respectively. Each test passed with zero substitutions, invalid deployments, invariant violations or watchdog exits. The 100-case result matches the documented corrected legacy-size totals. The preserved 2A.0 per-seed archive covers the expanded run.

All 1,000 seeds appeared exactly once in order. **Zero deterministic rows differed** from the archived expanded CSV. Comparison included the recorded outcomes, turns/actions, initial fleet IDs and positions, casualty counts, ordered survivor IDs and ownership in the final board, violation fields and substitution counts. Casualty identities are inferable per side from initial and surviving IDs. The CSV records substitution counts and the final board. Individual selections are exercised by the dedicated exact-ID test. Elapsed time was excluded.

No unexplained gameplay differences or migration blockers were found in the executed checks. [2A.0 reference CSV](reference/phase-2a0-e6538f5-exact-1000-1999.csv) · [Coverage report](../../app/build/reports/coverage/test/debug/index.html)

## Recommended Phase 2B slices

1. Extract pure encounter calculation with the existing combat oracle tests, preserving volley order and loss accounting.
2. Isolate portable movement and deployment validation with exact-ID, undo and base-budget fixtures. Keep existing wire and coordinator boundaries.
3. Extract deterministic offline turn orchestration in a separate slice. Run the existing expanded seed comparison at each checkpoint before adding desktop gameplay interaction.
