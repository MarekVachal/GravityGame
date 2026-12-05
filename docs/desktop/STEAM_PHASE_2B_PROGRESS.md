# Steam Phase 2B progress

## 2B.0 complete

Reference branch `feature/steam-desktop` at `99a8c066edd994be873e80b2ace4f37e0e1b59c8`. The worktree was clean before preparation.

Reviewed the Phase 2A plan, progress and acceptance report, the port progress, and the engine's direct combat, AI and coordinator dependencies. The Phase 2A shared inventory and topology are in place. The final Phase 2A commit adds the desktop demo and validation documents, with no change to the previously validated Android/shared sources. The Phase 2A report records the full per-seed match, artifact inspection, packaged JVM smoke and eventual emulator activity display. Hands-on Android battle/resize checks, clean Windows VM, live Firebase and minified release remain NOT RUN.

| Executed fast baseline | Result |
|---|---|
| `:app:testDebugUnitTest --rerun` | 94 passed, 2 opt-in batches skipped, 0 failures |
| `:shared:desktopTest --rerun` | 18 passed, 0 skips or failures |
| `:shared:testAndroidHostTest --rerun` | 18 passed, 0 skips or failures |

The tasks ran through Android Studio Gradle in offline mode. The [tracked exact-ID CSV](reference/phase-2a0-e6538f5-exact-1000-1999.csv) matches the file at the Phase 2A acceptance base revision and contains 1,000 data rows spanning seeds 1000–1999. Its recorded outcomes are 306 P1 wins, 284 P2 wins, 385 draws and 25 turn-limit exits. Phase 2A already compared the same configuration per seed, so 2B.0 reuses it and did not rerun the expanded simulation, coverage or packaging.

**Open issues.** The engine directly calls two app-owned AI functions and carries Android Hilt annotations. The dependency order and separate boundary slices are in the [Phase 2B plan](STEAM_PHASE_2B_PLAN.md). No gameplay discrepancy is open from the executed baseline. Production files were untouched.

**Next step.** 2B.1, move CalculateBattle and its private encounter helpers to commonMain and move pure combat oracle cases to commonTest.

## 2B.1 complete — shared combat

Moved `CalculateBattle.kt` verbatim from Android to shared/commonMain, including `EncounterFleet` and all private helpers. The package and both production callers are unchanged. Moved the nine pure `CombatOracleTest` cases to commonTest using `kotlin.test`. The draw and ownership case still exercises both Android engine perspectives.

| Offline Gradle validation | Observed result |
|---|---|
| `:app:assembleDebug :app:testDebugUnitTest --rerun :shared:desktopTest --rerun :shared:testAndroidHostTest --rerun --offline` | Debug assembly passed. Android had 85 passes and 2 opt-in skips, including passes for all 1 engine oracle, 9 battle rules and 4 battle engine cases. Shared desktop and Android host each passed all 27 tests, including the 9 pure combat cases. |
| `:app:testDebugUnitTest --rerun --tests com.marks2games.gravitygame.battle_game.domain.ExpandedBattleSimulationTest -PbattleSeed=1000 -PbattleScenarios=1000 -PbattleExactIds=true --offline` | Expanded exact-ID batch passed, with zero skips, violations, substitutions or watchdog exits. |

Compared the generated `app/build/reports/battle-simulation/master/exact/expanded.csv` with the [tracked 2A.0 reference](reference/phase-2a0-e6538f5-exact-1000-1999.csv) by seed. Each file contained exactly one row for every seed from 1000 through 1999. All 18 deterministic columns matched for every seed, excluding only `elapsedMs`. The run recorded 306 P1 wins, 284 P2 wins, 385 draws and 25 turn-limit exits, with 3,726 turns, 19,961 actions and 2,016/1,982 P1/P2 casualties.

**Remaining limitations.** Both shared test targets run on the JVM. The Android engine still owns battle orchestration and final ownership. The separate legacy-size opt-in batch was not run for this slice.

**Next step.** 2B.2a, extract route legality into shared movement rules.

## 2B.2a complete — route legality

Verified the 2B.1 combat migration at `14fd2a4` on `feature/steam-desktop`. Moved `canTravelBetween` and `legalRoute` into shared `BattleMovementRules.kt`. Both take explicit origin and destination locations and the hostile player. Ordinary ships follow the origin’s outgoing links and cannot travel between two hostile-owned locations. Warpers bypass both route restrictions. The engine retains index, selection and capacity checks, ordered destination iteration, and all state updates.

| Offline Gradle command | Result |
|---|---|
| `:app:assembleDebug :app:testDebugUnitTest --rerun :shared:desktopTest --rerun :shared:testAndroidHostTest --rerun --offline` | Debug assembly passed. Android had 85 passes, 2 opt-in skips and 0 failures. All 9 BattleCommandRegressionTest and 4 AiMovementTest cases passed. Each shared target had 30 passes, 0 skips and 0 failures, including the 3 new route cases covering direction and order, hostile ownership and Warper travel. |
| `:app:testDebugUnitTest --rerun --tests com.marks2games.gravitygame.battle_game.domain.ExpandedBattleSimulationTest -PbattleSeed=1000 -PbattleScenarios=1000 -PbattleExactIds=true --offline` | Expanded exact-ID batch passed, 1 test, 0 skips or failures. |

Compared the generated expanded CSV by seed against the [tracked 2A.0 archive](reference/phase-2a0-e6538f5-exact-1000-1999.csv). Both contained exactly one record for each seed from 1000 through 1999. All 18 deterministic fields matched in all 1,000 records, excluding only `elapsedMs`. Outcomes were 306 P1 wins, 284 P2 wins, 385 draws and 25 turn-limit exits. The run recorded 3,726 turns, 19,961 actions, 2,016 P1 casualties and 1,982 P2 casualties, with zero violations or ID substitutions.

**Limitations.** Shared validation ran on desktop JVM and Android host. Separate legacy-size replay and on-device gameplay checks were NOT RUN for this slice.

**Next step.** 2B.2b, extract ordered movable-ship selection and the original-base loss-budget clamp.

## 2B.2b complete — movable-ship selection and loss budgets

Verified the 2B.2a route extraction at `8aafdae` on `feature/steam-desktop`. Moved `battleLossRange` and `selectMovable` to shared `BattleMovementRules.kt` in the same package. The selector is public so the Android engine and replay harness can call it across the module boundary. It takes the first eligible ships of the requested type in fleet order and preserves their persistent IDs. The engine delegates its budget calculation to `Battlefield.lossBudget`, which returns six at either original base and the requested threshold elsewhere. The engine still owns `moveFleet`, `applyDeployment` and the nullable previous-loss fallback during undo.

| Offline Gradle command | Result |
|---|---|
| `:app:assembleDebug :app:testDebugUnitTest --rerun :shared:desktopTest --rerun :shared:testAndroidHostTest --rerun --offline` | Debug assembly passed. Android had 86 passes, 2 opt-in skips and 0 failures. Shared desktop and Android host each had 30 passes, 0 skips and 0 failures. |
| `:app:testDebugUnitTest --rerun --tests com.marks2games.gravitygame.battle_game.domain.ExpandedBattleSimulationTest -PbattleSeed=1000 -PbattleScenarios=1000 -PbattleExactIds=true --offline` | Expanded exact-ID batch passed, 1 test, 0 skips or failures. |

All 10 battle command and 6 fleet identity cases passed, as did the headless exact replay that moves the second of two ships of the same type. These cases cover ordered selection, moved-ship exclusion, restoration of the previous threshold on undo and retention of an intervening threshold edit. A new command regression captured both original bases, verified the ownership swap, reset enemy thresholds and checked that both sides still had a threshold of six at both bases.

Compared the generated expanded CSV by seed against the [tracked 2A.0 archive](reference/phase-2a0-e6538f5-exact-1000-1999.csv). Both files contained each seed from 1000 through 1999 exactly once. All 18 deterministic fields matched for every seed, excluding only `elapsedMs`. The run recorded 306 P1 wins, 284 P2 wins, 385 draws and 25 turn-limit exits, with 3,726 turns, 19,961 actions, 2,016/1,982 P1/P2 casualties, zero violations and zero ID substitutions.

**Limitations.** Shared tests ran on desktop JVM and Android host. Separate legacy-size replay and on-device gameplay checks were NOT RUN for this slice.

**Next step.** 2B.3a, verify local movement and undo contracts in the Android engine.

## 2B.3a complete — local movement and undo

Verified the 2B.2b selection and loss-budget extraction at `3b97fc1` on `feature/steam-desktop`. Inspected the Android engine’s movement, threshold edit, undo and snapshot publication methods. The only code change was one Android regression test in `BattleCommandRegressionTest`. It moves ships to two destinations, edits the first destination’s threshold to five, then undoes both moves. The second destination recovers its previous threshold of two and the explicit edit to the first survives both undos.

| Offline Gradle command | Result |
|---|---|
| `:app:assembleDebug :app:testDebugUnitTest --rerun :shared:desktopTest --rerun :shared:testAndroidHostTest --rerun --offline` | Debug assembly passed. Android had 87 passes, 2 opt-in skips and 0 failures. Shared desktop and Android host each had 30 passes, 0 skips and 0 failures. |

The full Android run included all 4 BattleEngineTest, 11 BattleCommandRegressionTest and 6 FleetIdentityRegressionTest cases. The snapshot fixture verified earlier snapshots and movement records survived later moves and undo. The command and identity fixtures verified rejected moves preserved the snapshot, consecutive undos restored original fleet order and destination thresholds, and wire reconstruction preserved exact ship IDs.

**Limitations.** Expanded exact-ID replay and the 2A.0 archive comparison were NOT RUN. This checkpoint changed only a test and documentation, so the plan’s production extraction or boundary-change replay condition did not apply. The legacy-size batch and on-device gameplay checks were also NOT RUN.

**Next step.** 2B.3b, validate opening redistribution and deployment retry.

## 2B.3b complete — opening redistribution

Verified the 2B.3a movement and undo checkpoint at `ca1197c` on `feature/steam-desktop`. The only code edits were assertions in the existing Android fleet identity tests. For both roles, `hasExceededBaseLimit` returned false at five and six ships, and redistribution succeeded with the snapshot intact. At seven and eleven ships, only the occupied original base reported overflow. The flag cleared after successful redistribution.

| Offline Gradle command | Result |
|---|---|
| `:app:assembleDebug :app:testDebugUnitTest --rerun :shared:desktopTest --rerun :shared:testAndroidHostTest --rerun --offline` | Debug assembly passed. Android had 87 passes, 2 opt-in skips and 0 failures. Shared desktop and Android host each had 30 passes, 0 skips and 0 failures. |

All six opening fixtures passed in the full Android run. Repeating seed 41 reproduced the same board for both roles at seven and eleven ships. The projected-capacity case checked friendly occupancy. The round-trip case started with all eleven ships at the original base, combined a manual move with seeded redistribution, and reconstructed the authority’s ordered ship IDs at each destination on the receiving client for both roles. An impossible opening preserved the full snapshot even when one assignment would fit. The coordinator stayed ready at turn zero after failure and accepted a corrected deployment on retry.

**Limitations.** The expanded exact-ID replay and 2A.0 archive comparison were NOT RUN. This test-only checkpoint made no production extraction or boundary change. The legacy-size batch and on-device gameplay checks were also NOT RUN.

**Next step.** 2B.4, extract and validate the battle result decision.

## 2B.4 complete — battle outcome

Verified the 2B.3b opening checkpoint at `d5c03ec` on `feature/steam-desktop`. Extracted the result decision to `shared/commonMain` in `BattleOutcome.kt`, using the locations, original battlefield bases and player perspective. The Android engine delegates the decision and retains its early return for `Players.NONE` so querying the result before map setup still returns null. Combat resolution, ownership updates and snapshot publication remain in the engine.

| Offline Gradle command | Result |
|---|---|
| `:app:assembleDebug :app:testDebugUnitTest --rerun :shared:desktopTest --rerun :shared:testAndroidHostTest --rerun --offline` | Debug assembly passed. Android had 88 passes, 2 opt-in skips and 0 failures. Both shared targets had 37 passes, 0 skips and 0 failures each. |
| `:app:testDebugUnitTest --rerun --tests com.marks2games.gravitygame.battle_game.domain.ExpandedBattleSimulationTest -PbattleSeed=1000 -PbattleScenarios=1000 -PbattleExactIds=true --offline` | Expanded exact-ID batch passed, 1 test, 0 skips or failures. |

The Android run included 10 battle rules, 4 engine and 1 combat oracle cases, including the new pre-map result check. Both shared targets passed all 7 direct outcome cases, 9 combat oracle cases and the snapshot immutability case. The outcome tests cover both player perspectives, an ongoing battle, dual capture with an eliminated fleet, mutual elimination, capture of either original base, and the existing loss-before-win order when capture and elimination overlap.

Compared the expanded CSV by seed against the [tracked 2A.0 archive](reference/phase-2a0-e6538f5-exact-1000-1999.csv). Both files contained every seed from 1000 through 1999 exactly once. All 18 deterministic fields matched on all 1,000 records, excluding only `elapsedMs`. The run recorded 306 P1 wins, 284 P2 wins, 385 draws and 25 turn-limit exits, with 3,726 turns, 19,961 actions, 2,016/1,982 P1/P2 casualties, zero violations and zero ID substitutions.

**Limitations.** The separate legacy-size batch and on-device gameplay checks were NOT RUN for this slice.

**Next step.** 2B.5a, pass the AI army supplier from the Android coordinator into the engine.

## 2B.5a complete — offline opponent fleet supplier

Verified the 2B.4 battle outcome extraction at `9f2dde0` on `feature/steam-desktop`. The Android coordinator now passes `::createAiArmy` into `BattleEngine.createOfflineOpponent` during offline setup. The engine checks the opponent’s original base first. If its enemy fleet is empty, the engine calls the supplier with `battlefield.shipLimitOnMap`, anchors the supplied ships’ current and starting positions at that base in list order, and publishes the update.

| Offline Gradle command | Result |
|---|---|
| `:app:assembleDebug :app:testDebugUnitTest --rerun :shared:desktopTest --rerun :shared:testAndroidHostTest --rerun --offline` | Debug assembly passed. Android had 89 passes, 2 opt-in skips and 0 failures. Both shared targets had 37 passes, 0 skips and 0 failures each. |
| `:app:testDebugUnitTest --rerun --tests com.marks2games.gravitygame.battle_game.domain.ExpandedBattleSimulationTest -PbattleSeed=1000 -PbattleScenarios=1000 -PbattleExactIds=true --offline` | Expanded exact-ID batch passed, 1 test, 0 skips or failures. |

The full Android run included all 12 battle command, 10 battle rules, 2 battle turn coordinator and 6 coordinator terminal regression cases. A new supplier test for both roles verified a custom map limit of eight, preservation of ship types and ordered IDs, and both initial position fields. Repeated setup kept the same snapshot and skipped the supplier. The existing factory test passed for Tiny’s eleven-ship limit.

Compared the expanded CSV by seed against the [tracked 2A.0 archive](reference/phase-2a0-e6538f5-exact-1000-1999.csv). Each file contained every seed from 1000 through 1999 exactly once. All 18 deterministic fields matched for every seed, excluding only `elapsedMs`. The run recorded 306 P1 wins, 284 P2 wins, 385 draws and 25 turn-limit exits, with 3,726 turns, 19,961 actions, 2,016/1,982 P1/P2 casualties, zero violations and zero ID substitutions.

**Limitations.** The separate legacy-size batch and on-device gameplay checks were NOT RUN for this slice.

**Next step.** 2B.5b, pass the suspend AI turn planner from the Android coordinator into the engine.

## 2B.5b complete — AI turn planner

Verified 2B.5a at `2c486c5` on `feature/steam-desktop`. The Android coordinator now supplies a suspend planner to `BattleEngine.playAiTurn`. Each callback invocation constructs a fresh `AiMovement`. The engine checks both roles before invoking the callback, then checks session activity after the planner returns and before projecting and atomically applying the ordered opponent deployment. Updated both direct Android test callers.

| Offline Gradle command | Result |
|---|---|
| `:app:assembleDebug :app:testDebugUnitTest --rerun :shared:desktopTest --rerun :shared:testAndroidHostTest --rerun --offline` | Debug assembly passed. Android had 89 passes, 2 opt-in skips and 0 failures. Shared desktop and Android host each had 37 passes, 0 skips and 0 failures. |
| `:app:testDebugUnitTest --rerun --tests com.marks2games.gravitygame.battle_game.domain.ExpandedBattleSimulationTest -PbattleSeed=1000 -PbattleScenarios=1000 -PbattleExactIds=true --offline` | Expanded exact-ID batch passed, 1 test, 0 skips or failures. |

The full Android run included all 4 AI movement, 4 engine, 12 battle command and 6 coordinator terminal regression cases. All 18 deterministic fields matched the [tracked 2A.0 archive](reference/phase-2a0-e6538f5-exact-1000-1999.csv) for each of the 1,000 seeds from 1000 through 1999, excluding only `elapsedMs`. The outcomes remained 306 P1 wins, 284 P2 wins, 385 draws and 25 turn-limit exits, with zero violations or ID substitutions.

**Limitations.** The separate legacy-size batch and on-device gameplay checks were NOT RUN.

**Next step.** 2B.5c, move Android injection into a ViewModel-scoped Hilt provider.

## 2B.5c complete — Android engine injection

Verified 2B.5b at `af67b41` on `feature/steam-desktop`. Replaced the engine’s injection annotations with an Android `BattleEngineModule`. Its `@Provides @ViewModelScoped` binding is installed in `ViewModelComponent`, preserving one engine per ViewModel component for the ViewModel and coordinator. The engine remains in app with a plain no-argument constructor.

| Offline Gradle command | Result |
|---|---|
| `:app:assembleDebug :app:testDebugUnitTest --rerun :shared:desktopTest --rerun :shared:testAndroidHostTest --rerun --offline` | Debug assembly and Hilt compilation passed. Android had 89 passes, 2 opt-in skips and 0 failures. Shared desktop and Android host each had 37 passes, 0 skips and 0 failures. |
| `:app:testDebugUnitTest --rerun --tests com.marks2games.gravitygame.battle_game.domain.ExpandedBattleSimulationTest -PbattleSeed=1000 -PbattleScenarios=1000 -PbattleExactIds=true --offline` | Expanded exact-ID batch passed, 1 test, 0 skips or failures. |

Compared each seed from 1000 through 1999 with the [tracked 2A.0 archive](reference/phase-2a0-e6538f5-exact-1000-1999.csv). All 18 deterministic fields matched in all 1,000 records, excluding only `elapsedMs`. The replay recorded 306 P1 wins, 284 P2 wins, 385 draws and 25 turn-limit exits, with zero violations or ID substitutions.

**Limitations.** The separate legacy-size batch and on-device gameplay and injection checks were NOT RUN.

**Next step.** 2B.5d, relocate BattleEngine into shared commonMain.

## 2B.5d complete — shared battle engine

Verified the Android Hilt binding checkpoint at `2991f11` on `feature/steam-desktop`. Relocated `BattleEngine.kt` to shared/commonMain in the original package. Its only source changes are public visibility for `applyOpponentMove`, `applyDeployment`, `moveFleet` and `setAcceptableLoss` so existing app callers and tests can use them across the module boundary. `selectMovable` was already public in shared. Added catalog coroutines-core as a common API dependency because the engine exposes `StateFlow`. The ViewModel-scoped provider remains in Android.

Moved three engine cases to commonTest using `kotlin.test`. They cover move and undo snapshot publication, dual-base capture and combat input immutability. The real AI case and Firebase and coordinator integration tests remain in Android.

| Offline Gradle command | Result |
|---|---|
| `:app:assembleDebug :app:testDebugUnitTest --rerun :shared:desktopTest --rerun :shared:testAndroidHostTest --rerun --offline` | Debug assembly and Hilt compilation passed. Android had 86 passes, 2 opt-in skips and 0 failures. Shared desktop and Android host each had 40 passes, 0 skips and 0 failures. |
| `:app:testDebugUnitTest --rerun --tests com.marks2games.gravitygame.battle_game.domain.ExpandedBattleSimulationTest -PbattleSeed=1000 -PbattleScenarios=1000 -PbattleExactIds=true --offline` | Expanded exact-ID batch passed, 1 test, 0 skips or failures. |

The full Android run included all 12 command, 6 fleet identity, 10 battle rules, 4 AI movement, 2 turn coordinator and 6 coordinator terminal cases, plus the Android engine AI case. Both shared targets passed all three relocated cases.

Compared all 1,000 seeds from 1000 through 1999 against the [tracked 2A.0 archive](reference/phase-2a0-e6538f5-exact-1000-1999.csv). All 18 deterministic fields matched for every seed, excluding only `elapsedMs`. Outcomes were 306 P1 wins, 284 P2 wins, 385 draws and 25 turn-limit exits, with zero violations or ID substitutions.

**Limitations.** The separate legacy-size batch, on-device gameplay and injection checks, and desktop packaging smoke were NOT RUN.

**Next step.** 2B.6, drive a scripted desktop battle through the shared engine.

## 2B.6 implemented — scripted desktop battle

Verified the shared engine relocation at `6f06242` on `feature/steam-desktop`. The desktop demo now sets up fixed fleets on Tiny, moves two P1 Cruisers from 0 to 1 through `BattleEngine.moveFleet`, and resolves combat through the shared engine. The window shows the ordered IDs before combat, ordered survivors, the P1 result and casualties for both sides. It retains the shared map, ship catalog and sample deployment display.

| Validation | Result |
|---|---|
| `:app:assembleDebug :app:testDebugUnitTest --rerun :shared:desktopTest --rerun :shared:testAndroidHostTest --rerun :desktopApp:createDistributable --offline` | Debug assembly and Windows image packaging passed. Android had 86 passes, 2 opt-in skips and 0 failures. Shared desktop and Android host each had 40 passes, 0 skips and 0 failures. |
| `powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File .\docs\desktop\Inspect-DesktopImage.ps1` | Exit 0. Inspected 192 files, 48 archives, 10,230 entries and 1 Skiko DLL. Zero flagged paths or credential markers. |
| `:app:testDebugUnitTest --rerun --tests com.marks2games.gravitygame.battle_game.domain.ExpandedBattleSimulationTest -PbattleSeed=1000 -PbattleScenarios=1000 -PbattleExactIds=true --offline` | Expanded exact-ID batch passed, 1 test, 0 skips or failures. All 18 deterministic fields in all 1,000 records matched the [tracked 2A.0 archive](reference/phase-2a0-e6538f5-exact-1000-1999.csv) by seed, excluding only `elapsedMs`. |
| Bundled JVM smoke | NOT RUN to completion. Three Android Studio launch requests timed out at the tool boundary without reporting a process, loaded JVM path, rendered result or exit codes. The launcher and bundled JVM files were verified in the image. |

**Limitations.** The separate legacy-size batch, Android on-device gameplay and clean Windows VM checks were NOT RUN.

**Next step.** Verify the packaged window, loaded bundled JVM and normal shutdown before closing this slice.

## 2B.7 complete — final acceptance

Verified the scripted battle commit at `5631d4e` on `feature/steam-desktop`. The Windows smoke succeeded in this slice and closed the open 2B.6 check. The launcher opened the Gravity Game window with Java overrides cleared and PATH limited to Windows System32. The window process loaded `runtime/bin/server/jvm.dll` from the generated image. Closing the window normally returned exit code 0 for both the window process and the launcher. The captured window showed P1 moving 0 → 1 and losing. The ordered fleets changed from P1 `[-12, -41]` and P2 `[-20, -30, -10]` to P1 `[]` and P2 `[-30, -10]`, corresponding to two P1 casualties and one P2 casualty.

| Validation | Result |
|---|---|
| `:app:assembleDebug :app:testDebugUnitTest --rerun :shared:desktopTest --rerun :shared:testAndroidHostTest --rerun :desktopApp:createDistributable --offline` | Debug assembly, Hilt compilation and Windows packaging passed. Android had 86 passes and 2 opt-in skips. Both shared targets had 40 passes each. Zero failures. |
| Focused Android regressions | 45 passed. The [acceptance report](STEAM_PHASE_2B_REPORT.md) lists the Gradle filters and runtime results. |
| `:app:testDebugUnitTest --rerun --tests com.marks2games.gravitygame.battle_game.domain.HeadlessBattleTest.extendedBatch -PbattleSeed=1000 -PbattleScenarios=100 -PbattleExactIds=true --offline` | Passed. Seeds 1000–1099 produced 16 P1 wins, 7 P2 wins, 77 draws and 0 turn-limit exits. |
| `:app:testDebugUnitTest --rerun --tests com.marks2games.gravitygame.battle_game.domain.ExpandedBattleSimulationTest -PbattleSeed=1000 -PbattleScenarios=1000 -PbattleExactIds=true --offline` | Passed. All 18 deterministic fields matched the tracked 2A.0 archive for seeds 1000–1999, excluding only `elapsedMs`. Outcomes were 306 P1 wins, 284 P2 wins, 385 draws and 25 turn-limit exits. Both batches had zero violations or ID substitutions. |
| `powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File .\docs\desktop\Inspect-DesktopImage.ps1` | Exit 0. 192 files, 48 archives, 10,230 entries, 1 Skiko DLL, zero flagged paths or credential markers. |

**Limitations.** Android device launch and gameplay, clean Windows VM, live Firebase and two-client exchange, and minified release were NOT RUN.

**Next step.** Phase 2B is accepted. The next port slice requires a separate scope decision.
