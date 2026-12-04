# Steam Phase 2A progress

## 2A.0 complete — pre-migration baseline

Branch `feature/steam-desktop`, revision `e6538f5b18e3a985b04b57b41e62c21a761693de`. The first parent is `ea600c55f29161a0b0bc8cb5f87b6370a3adfa2e`. The second parent is corrected master `b4f2b147fcf7efeb38c61c7e38d4155d82bc27f2`. Git comparison of master against the current `app/src` found only the removal of the Android GameType file, previously moved into commonMain. The master correction implementations and regression fixtures therefore match at source level.

Reviewed [the port analysis](../STEAM_PORT_ANALYSIS.md), [integration history](STEAM_PORT_PROGRESS.md) and [master correction report](../testing/BATTLE_CORRECTIONS_REPORT.md). Checked the following approved behavior against the integrated source inventory and regression suite.

| Correction | Behavior present at the baseline |
|---|---|
| B-01 | Simultaneous volleys, elimination/retreat precedence and mutual-elimination draw |
| B-02 | Capacity-aware opening distribution and atomic rejection when distribution fails |
| B-03 / B-03a | Undo restores ordered fleet and destination loss setting. Original bases use the fixed maximum threshold of six. |
| B-04 | Session/phase command gating and atomic validation of moves and full deployments |
| B-05 | Ordered exact-ID replay through production deployment reconstruction |
| B-06 | Damage persists within one encounter. Survivors start later encounters at full HP. |

## Executed validation

Used Android Studio's bundled JBR as process-local JAVA_HOME and the Windows wrapper. The test tasks were explicitly rerun. Results below are from this checkout.

| Invocation | Observed result |
|---|---|
| `gradlew.bat :app:assembleDebug :app:testDebugUnitTest --rerun` | Exit 0. Debug assembled. 92 tests, 90 passed, 0 failures, 2 opt-in batches skipped. |
| `gradlew.bat :shared:desktopTest --rerun :shared:testAndroidHostTest --rerun` | Exit 0. Desktop 3/3 passed. Android host 3/3 passed. Zero skips or failures on either target. |
| `gradlew.bat :app:testDebugUnitTest --tests "*ExpandedBattleSimulationTest.expandedBatch" -PbattleScenarios=1000 -PbattleSeed=1000 -PbattleExactIds=true --rerun` | Exit 0. One batch test passed, zero skips. |

| Exact-ID metric | Corrected master | This run |
|---|---:|---:|
| P1 wins | 306 | 306 |
| P2 wins | 284 | 284 |
| Draws | 385 | 385 |
| Turn-limit exits | 25 | 25 |
| ID substitutions | 0 | 0 |
| Invalid deployments | 0 | 0 |
| Watchdog timeouts | 0 | 0 |

[Preserved reference CSV](reference/phase-2a0-e6538f5-exact-1000-1999.csv) — 1,000 data rows, one per seed 1000–1999 in order, all violation fields empty. Compared every row with the pre-existing local exact replay before replacing the build output. All deterministic fields matched, including ordered final board, casualties, turns and actions. The archived and newly generated CSVs compare equal ignoring CR at line endings. Archive SHA-256 at creation: `65AED8433F16336A56B72CB27D3EAE84C65D0AB5CA93E8F3C02F68BC17258950`. The harness reuses `app/build/reports/battle-simulation/master/exact/expanded.csv`; use the archive for future comparisons.

## Scope, open issues and next step

No baseline discrepancy is open. The [migration plan](STEAM_PHASE_2A_PLAN.md) records the Android resource/Sentry boundary in ships, the topology/rendering split, the snapshot's dependency on movement history, and the Android retention requirement for deployment DTOs. Live multiplayer settlement and mixed-version rollout remain outside this offline baseline.

Three documentation modifications were already staged when this task began: `docs/desktop/STEAM_PORT_PROGRESS.md`, `docs/testing/BATTLE_PHASE_1C_REPORT.md` and `docs/testing/BATTLE_TESTING_STRATEGY.md`. This slice adds only the new plan, this record and the reference CSV. No production edits, commit or push.

## 2A.1 — shared battle enums and ships

Worktree on feature/steam-desktop, based on `e6538f5b18e3a985b04b57b41e62c21a761693de`. Source paths below use the A, S and T roots defined in the [plan](STEAM_PHASE_2A_PLAN.md).

**2A.1.1 verified.** Moved A to S for `battle_game/data/model/enum_class/BattleMapEnum.kt`, `BattleResultEnum.kt`, `EndOfGameType.kt`, `Players.kt` in the same directory, and `battle_game/domain/ai/AiDifficulty.kt`. Moved the wire-name/parser assertions out of the Android BattleRulesRegressionTest into `T/battle_game/data/model/enum_class/BattleEnumsTest.kt`, with coverage for enum order. Android debug assembly passed. Of 92 Android cases, 90 passed and two opt-in batches skipped. Both shared targets passed 5/5.

**2A.1.2 verified.** Split `A/core/data/model/enum_class/ShipType.kt` into the enum at the same suffix in S and Android-only resource mapping and Sentry-reporting parser in A. Updated `A/building_game/ui/screen/DistrictDialog.kt` and `A/building_game/ui/utils/FleetStatsDialog.kt`. Android debug assembly passed. Android tests recorded 90 passes, two opt-in skips and zero failures. Both shared targets passed 5/5.

**2A.1.3 verified.** Moved ShipMovement, Ship, Cruiser, Destroyer, Ghost, Warper and mapOfShips from `A/core/data/model/Ship.kt` to `S/core/data/model/Ship.kt`. The original Android file exposes nameId, descriptionId and the legacy string name as resource extensions. Its distinct JVM facade avoids a collision with the shared catalog getter. Updated Android imports in `A/battle_game/ui/screens/battleMapScreen/ArmyDialog.kt`, `A/battle_game/ui/utils/BattleInfoDialog.kt` and `A/battle_game/ui/utils/ShipInfoDialog.kt`. Verified a single production declaration for each migrated type.

Moved the static HP, firepower and priority assertions from the Android BattleRulesRegressionTest to `T/core/data/model/ShipTest.kt`. The shared tests also exercise maintenance costs, ordered wire names and catalog entries, default positions and flags, signed persistent IDs, concrete types and equality after copying movement. Engine setup and position assertions still run in Android.

| Final worktree validation | Observed result |
|---|---|
| `:app:assembleDebug :app:testDebugUnitTest` | Debug assembled. 92 cases, 90 passed, 2 opt-in simulation batches skipped, 0 failures. |
| `:shared:desktopTest :shared:testAndroidHostTest` | 7 passed on each target, 0 failures or skips. |
| `:desktopApp:compileKotlin` | Desktop JVM app compilation passed. |

Ran the Windows Gradle wrapper with all listed final tasks in one invocation. Used `--rerun` for each test task and desktop compilation. Exit 0. The expanded seed replay remains recorded under 2A.0.

**Remaining dependencies and next step.** Android owns resource IDs and the Sentry-reporting ship-type parser. TinyMap still combines logical topology with rendering, and Battlefield is declared in the Android engine file. Phase 2A.1 is complete. The next planned slice is **2A.2.1: extract Battlefield**.
