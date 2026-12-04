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

## 2A.2 — logical map topology

Base revision `154760626da4d242d3344080430ef8acb100212a` on `feature/steam-desktop`.

**2A.2.1 verified.** Relocated the Battlefield data class from `A/battle_game/domain/BattleEngine.kt` to `S/battle_game/domain/Battlefield.kt` with its existing package, constructor and base lookup. The full Android suite, including engine and AI fixtures with non-Tiny fields, recorded 90 passes, two opt-in skips and no failures. Debug assembled. Both shared targets passed 7/7.

**2A.2.2 verified.** `S/battle_game/domain/TinyMapTopology.kt` defines the TINY identifier, eight ordered nodes, logical centers in start/top percentages, ordered neighbors, twelve oriented routes in draw order, original bases (0/7), capacities (6 per position, 11 per fleet) and the 80-second turn. The Android adapter in `A/battle_game/ui/maps/TinyMap.kt` derives fresh Location records from those nodes. Its layout reads the shared centers, node IDs and route endpoints while retaining the Android constraints, assets, modifiers and hit targets. The existing map selection and nullable parser still determine default and unknown-map behavior. Opening deployment continues to allow an initially over-capacity base.

Moved the fixed topology assertions from the Android BattleRulesRegressionTest into `T/battle_game/domain/TinyMapTopologyTest.kt`, including separate coverage for traversal order, draw order/orientation, and coordinates. The Android test compares the selected map adapter with the shared definition. A source comparison with the pre-extraction renderer resolved the shared coordinates and endpoints and found identical node, route and overlay calls. Visual geometry and hit testing were checked at source level; on-device interaction was outside this run.

| Windows wrapper validation | Observed result |
|---|---|
| `:app:assembleDebug :app:testDebugUnitTest` | Debug assembled. 90 passed, 2 opt-in simulations skipped, 0 failed. |
| `:shared:desktopTest :shared:testAndroidHostTest` | 11 passed on each target, 0 failed or skipped. |
| Filtered Android topology and opening tests | 8/8 passed. Covered map selection, role-specific setup, manual/automatic deployment round-trip, atomic failure, below/at capacity, maximum fleet with exact IDs, projected occupancy and coordinator retry. |
| Filtered `TinyMapTopologyTest` | 4/4 passed on each shared target. |

**2A.2 follow-up verified.** Extracted the node and route data classes from TinyMapTopology to `S/battle_game/domain/BattleMapNode.kt` and `S/battle_game/domain/BattleMapRoute.kt` so other maps can use them directly. Debug assembly passed. The Android suite recorded 90 passes and two opt-in skips. Both shared targets passed 11/11.

**Directed routes verified.** Shared BattleMapRoute accepts `oneWay = true` for travel from its source to its destination. BattleMapNode derives ordered outgoing connections from incident routes. Tiny keeps all twelve routes bidirectional. Shared tests cover mixed directions and neighbor order. An Android command test verifies cruiser reachability, forward movement and atomic rejection of reverse movement. Debug assembled, Android recorded 91 passes and two opt-in skips, and both shared targets passed 12/12.

Each test task was explicitly rerun. No open regression from this slice. Location and the Android BattleMap rendering contract remain in the app. **Next planned slice: 2A.3.1, move Location into commonMain.**

## 2A.3 — location, fleet history and battle state

Base revision `ddf26be08ea3d10e6726ecb89d4030aeffe842cf` on feature/steam-desktop. Each checkpoint uses `:app:assembleDebug :app:testDebugUnitTest :shared:desktopTest :shared:testAndroidHostTest` with the test tasks explicitly rerun.

**2A.3.1 verified.** Moved `data/model/Location.kt` from A to S with the same package and contents. Added common coverage for the two fleet perspectives, movement flags, ordered connections, copy defaults and capacity boundaries. Debug assembled, Android recorded 91 passes and two opt-in skips, and both shared targets passed 13/13.

**2A.3.2 verified.** Moved `data/model/MovementRecord.kt` from A to S, including FleetMove. Common tests cover ordered persistent IDs, movement flags, remote history, default previousLoss and explicit null after a superseding threshold edit. Android undo and fleet identity regressions ran with the normal suite. Debug assembled, Android recorded 91 passes and two opt-in skips, and both shared targets passed 14/14.

**2A.3.3 verified.** Moved BattleSnapshot in `data/model/LocationList.kt` from A to S. Extracted only the data declarations BattleLosses and BattleResolution from the Android engine and combat files into `S/battle_game/domain/BattleLosses.kt` and `S/battle_game/domain/BattleResolution.kt` (paths use the plan's S root). Common tests exercise empty/populated snapshots, copied ownership, ordered survivors, local/remote loss totals and independent thresholds. Debug assembled, Android recorded 91 passes and two opt-in skips, and both shared targets passed 15/15.

**2A.3.4 verified.** Extracted BattleTurnPhase and BattleTurnState from the Android coordinator into `S/battle_game/domain/turn/BattleTurnState.kt`. Shared coverage checks turn zero, SETUP, flags, nullable fields and independent copies. The existing identity, ownership, snapshot publication and phase-transition fixtures exercise the Android engine or coordinator and were retained there. Portable model contract coverage is in `T/battle_game/data/model/LocationTest.kt`, `T/battle_game/data/model/MovementRecordTest.kt`, `T/battle_game/domain/BattleSnapshotTest.kt` and `T/battle_game/domain/turn/BattleTurnStateTest.kt`.

| Final worktree validation | Observed result |
|---|---|
| Android debug assembly and full debug unit suite | Debug assembled. 91 passed, 0 failed, two opt-in simulations skipped. |
| Shared desktop JVM and Android host | 16 passed on each target, 0 failed or skipped. |
| Separate Android regression run | 48 passed, 0 failed or skipped. Included FleetIdentityRegressionTest, BattleEngineTest, BattleRulesRegressionTest, BattleCommandRegressionTest, CombatOracleTest, BattleTurnCoordinatorTest, CoordinatorTerminalRegressionTest, TurnTimerRegressionTest. |

The targeted run includes exact ordered fleet IDs on undo and remote reconstruction, ownership on mutual destruction, initial 11-ship concentration, and fixed loss budgets of six on both sides at both original bases. Source comparison against the starting revision confirmed that each relocated model retained its declaration and the only edits to engine, combat and coordinator files removed those declarations. All four slices are complete. **Next planned step: 2A.4, movement command and deployment models.**

## 2A.4 — deployment DTOs and projection

Base revision `6e7886574d68c4ffce859f17827d5fbc193e4148` on feature/steam-desktop. MovementRecord and FleetMove, including originFleetBeforeMove and previousLoss, already reside in commonMain from 2A.3.

**2A.4.1 verified.** Relocated `data/model/realtime_database/MoveForDatabase.kt` from A to S. SimplifiedMove, AcceptableLost and SimplifiedShip retain their original packages, public no-arg construction, mutable properties, names, ordered list types and defaults. Replaced AndroidX @Keep with three exact class-and-member rules in `app/proguard-rules.pro`. The minified release build type includes this file and it retains generic Signature attributes. Verified rule coverage by inspection. Debug JVM tests in DeploymentWireTest used the Firebase Realtime Database mapper offline to read/write the original nested fields and restore absent-field defaults. Android Studio Gradle assembled debug and reran the full Android suite (93 passed, two opt-in skips) and both shared targets (16 passed each).

**2A.4.2 verified.** Relocated `domain/ToSimplifiedMove.kt` from A to S and made opponentDeployment public for Android callers. The projection bodies are identical to the starting revision. The ordered-ID assertion from FleetIdentityRegressionTest is now covered in `T/battle_game/domain/DeploymentProjectionTest.kt` together with both fleet perspectives, independent thresholds, repeated types, wire names and nullable positions. The Android test still checks engine selection, undo and receiver reconstruction. Added a command fixture for simultaneous exchange of persistent IDs between two full nodes.

| Final worktree validation | Observed result |
|---|---|
| `:app:assembleDebug :app:testDebugUnitTest` | Debug assembled. 94 passed, 2 opt-in simulations skipped, 0 failed. |
| `:shared:desktopTest :shared:testAndroidHostTest` | 18 passed on each target, 0 skipped or failed. |
| Dedicated Android regressions | 28/28 passed across the Firebase mapper, engine, command, fleet identity and coordinator terminal suites and the selected-second-ship exact replay. Includes ordered undo, threshold overrides, opening deployment, malformed DTO rejection and atomic cross-moves. |
| Expanded exact-ID replay, seeds 1000–1999 | 1/1 batch passed. All 1,000 deterministic CSV rows matched the [2A.0 reference](reference/phase-2a0-e6538f5-exact-1000-1999.csv), with elapsedMs excluded. 306 P1 wins, 284 P2 wins, 385 draws and 25 turn-limit exits. Zero ID substitutions, violations or watchdog exits. |

Validation used Android Studio Gradle with explicit test reruns. The repository retains Firebase SDK I/O. Engine and coordinator retain command validation, type/count selection, deployment application and undo. Wire compatibility was exercised offline in debug and release retention rules were inspected. A minified release build and live network exchange were outside this run. **Next planned step: 2A.5, desktop demonstration.**

## 2A.5 — packaged desktop demonstration

Base revision `12dd69666369d6d15a96a206730ab6b2d0e70ccf` on `feature/steam-desktop`. Extended `desktopApp/src/main/kotlin/com/marks2games/gravitygame/desktop/Main.kt` to read TinyMapTopology, Battlefield and the shared ship catalog directly. The sample supplies two persistent cruiser IDs to a BattleSnapshot and displays the output of the production deployment projection. The window uses local model data throughout.

| Check | Observed result |
|---|---|
| Offline Windows wrapper build | `:app:assembleDebug :app:testDebugUnitTest --rerun :shared:desktopTest --rerun :shared:testAndroidHostTest --rerun :desktopApp:createDistributable --offline` succeeded. Android recorded 94 passes and two opt-in skips. Both shared targets passed 18/18. |
| Desktop image inspection | `docs/desktop/Inspect-DesktopImage.ps1` exited 0. Inspected 192 files, 48 archives, 10,177 entries and one Skiko DLL. Zero flagged paths or credential markers. |
| Packaged window | Launched `desktopApp/build/compose/binaries/main/app/GravityGame/GravityGame.exe`. Inspected the rendered window: Gravity Game, FREE/SCORED, map TINY, eight locations, bases 0 and 7, capacity 6, fleet limit 11 and 80 seconds. Ordered neighbors included 1 → 0, 5, 4. All four ship rows showed HP, firepower, priority and maintenance. The sample displayed cruiser IDs −12 and −41 in order, both moving 0 → 1. |
| Bundled JVM and shutdown | With JAVA_HOME and JDK_HOME cleared and PATH limited to Windows System32, the window process loaded `runtime/bin/server/jvm.dll` from the generated image. The first probe captured the window but returned an empty child exit-code property. A second launch retained process handles across normal window closure and confirmed exit code 0 for both the window process and the launcher. |

Phase 2A.5 is complete. **Next planned step: 2A.6, final regression validation.**

## 2A.6 — final acceptance

The full wrapper build passed, with 94 Android unit passes and two opt-in skips, 18 passes on each shared target, and a successful desktop distributable and artifact inspection. The 28 focused Android regressions and existing coverage report also passed. Both exact-ID batches ran separately. All 1,000 expanded seeds matched the preserved 2A.0 archive across deterministic fields, with zero ID substitutions or violations. The 100-seed harness matched its documented corrected totals. Windows loaded the packaged JVM and both processes exited normally. Android emulator: Offline APK installation and MainActivity display verified on retry. The activity wait command timed out, then ActivityTaskManager logged display at 21.199 s and the activity was confirmed top-resumed with a live process. The read-only emulator was stopped afterward.

The shared inventory is complete. [Phase 2A acceptance report](STEAM_PHASE_2A_REPORT.md) records remaining platform dependencies, manual checks and proposed Phase 2B slices.
