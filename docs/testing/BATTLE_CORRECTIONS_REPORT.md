# Android master battle corrections

## Pre-correction evidence

At master 9b60a26, Android Studio assembled debug and ran all 46 existing tests successfully. Adding the seven suites from ea600c5, coroutines-test, simulation and coverage properties, and a defaulted Random argument produced 81 cases on master. The wrapper reported 77 passed, 2 failed and 2 opt-in skips. Both failures expected a match-level draw for mutual elimination. The observed Warper perspective, capacity overflow, incomplete undo and unchecked move fixtures passed their historical defect expectations. No production rule had been changed for either run.

The four historical testing documents were untracked in this checkout and absent from the feature commit. The desktop progress report and seven tests were inspected from Git.

## Corrections and implementation decisions

| ID | Root cause, change and rule |
|---|---|
| B-01 | Empty-target lookup used local-first early returns and could discard the other side's remaining damage. Both sides now compute firepower before taking damage. Each side spends the entire volley in priority order, carrying a surviving target's HP into the next volley. Elimination takes precedence over retreat. Two empty fleets draw the encounter and retain prior ownership. A sole survivor captures. Both budgets reached with survivors draws. The match preserves dual-base-capture precedence and draws when neither base was captured and both fleets are gone. |
| B-02 | The old routine shuffled the whole army, considered enemy counts and published oversized stacks. The Android end-turn button also blocked overloaded bases before the coordinator could help. The button and timer now use the same end-turn command. It samples movable excess ships without replacement, then samples connected destinations with projected friendly room. Opposing presence can lead to battle and consumes no friendly slots. Setup retains the whole army, even above six. Only the authority chooses its moves. Its concrete positions and IDs travel in the existing turn payload. Failure leaves the planning snapshot, turn and undo history intact. The timed online game restarts its planning timer so the player can rearrange before retrying. |
| B-03 | FleetMove lacked the previous destination threshold. It now stores that value alongside the original ordered fleet. Undo removes the moved IDs from the target and restores the original ships, flags and order. Moving does not change ownership. A subsequent explicit threshold change on that node supersedes outstanding movement threshold changes. |
| B-03a | Both Android sliders previously offered integers 1 through 6. The maximum is fixed at six, including on maps with different node capacities. Both sides of both map-defined starting nodes receive this value. It applies at initialization, reset, undo, local selection, AI evaluation and remote reconstruction. The original base ID stays fixed through capture. Other nodes remain independently editable. |
| B-04 | UI checks and a permissive partial remote reconstruction allowed invalid commands. The coordinator gates interactive commands on session and READY phase. The engine resolves type and quantity in order and validates availability, movement flags, connectivity, hostile routes, Warper exceptions, budgets and final capacity. Received full deployments must account for each expected ID and type exactly once, with valid source, destination and final occupancy. Full deployments are validated as one operation so ships may cross between two initially full nodes. Setup alone permits over-capacity at the sending player's base. Original positions are anchored again before planning the following turn. Callback guards track the local session, turn and phase. A malformed exchange freezes local play and prevents local settlement. |
| B-05 | The simulation formerly substituted the first movable same-type ship for an AI-selected ID. Exact mode replays the full ordered deployment through production reconstruction, preserving casualty order even at destinations with multiple arrivals. The historical adapter remains available for comparisons. SCORED selection by type, DTO fields and settlement repository inputs retain their existing contract. |
| B-06 | Damage belongs to one encounter. Retreat thresholds are checked after a complete volley. Surviving units enter later encounters at full HP. Ship attributes, target priority and combat modifiers retain their master values. |

The full-deployment wire has no turn number or rules identifier. A valid-looking payload from another turn with identical positions cannot be distinguished reliably. On invalid input the client offers exit without local settlement. The current protocol cannot guarantee that the peer also aborts or that its existing disconnect timeout never awards a win. Coordinated abort, authoritative recovery and idempotent settlement require a separately reviewed protocol. Client validation cannot authorize a remote user's database writes.

## Compatibility and rollout

Matchmaking searches waiting rooms by a parameter string comprising map and FREE/SCORED mode, then rechecks it in the room-claim transaction. Room restore and activation check membership and status. Room and move DTOs carry no battle rules version. An identical wire layout alone permits different simulations.

| Change | Mixed-version impact |
|---|---|
| B-01 | Peers can disagree on ownership, next legal moves, the final result and scored casualties. |
| B-02 | The sender transmits a concrete deployment, so the receiver need not choose random destinations. Older senders can still transmit an oversized destination that a corrected peer rejects. |
| B-03 | Undo happens locally before transmission. The destination threshold sent to the peer can change. |
| B-03a | An older peer may simulate a lower base threshold and diverge even with identical ships. |
| B-04 | Invalid, partial or stale-origin deployments accepted by older clients can halt a corrected client. |
| B-05 | Persistent IDs were already on the wire. Exact order matters when identifying the first same-type casualty. The corrected harness itself does not change the wire format. |
| B-06 | No additional compatibility impact. |

Before online rollout, isolate corrected clients in a versioned matchmaking pool using a distinct parameter string that old clients already compare. Validate the rules version again on invitations, restore, activation and initial exchange. Keep active rooms on their original rules through completion. Stage FREE play between matched versions before enabling SCORED, and verify both directions, disconnects, abort and settlement on a disposable backend. Backend authorization and agreement on turn identity need separate review. This work changes no deployed policy.

## Inventory

Paths under the production battle package are relative to app/src/main/java/com/marks2games/gravitygame/battle_game/.

| Files | Change |
|---|---|
| domain/CalculateBattle.kt, domain/BattleEngine.kt | Volley resolution, match results, opening distribution, identity, atomic command checks, base thresholds and turn anchors |
| data/model/MovementRecord.kt | Reversible threshold metadata |
| domain/ToSimplifiedMove.kt | Shared ordered AI fleet projection for the production DTO serializer and the replay harness |
| domain/ai/AiMovement.kt | Fixed allowable threshold at original bases during planning and simulated defense |
| domain/turn/BattleTurnCoordinator.kt | Command gating, submission, timer and rejected-exchange handling |
| data/BattleGameRepository.kt | Controlled deserialization and callback failure paths |
| ui/screens/battleMapScreen/BattleViewModel.kt, BattleMapScreen.kt, ArmyDialog.kt and ui/utils/LocationInfoDialog.kt | Route commands to coordinator, enable automatic opening distribution, display rejection feedback, restrict sliders |
| app/src/main/res/values/strings.xml | Opening deployment and synchronization feedback |
| app/build.gradle.kts, gradle/libs.versions.toml | Coroutine testing, opt-in coverage and replay parameters |
| app/src/test/java/com/marks2games/gravitygame/battle_game/domain/ | Transferred BattleRulesRegressionTest.kt, CombatOracleTest.kt, ExpandedBattleSimulationTest.kt, FleetIdentityRegressionTest.kt and HeadlessBattleTest.kt. Added BattleCommandRegressionTest.kt. |
| Same test package under turn/ | Transferred CoordinatorTerminalRegressionTest.kt and TurnTimerRegressionTest.kt. Adapted the existing BattleTurnCoordinatorTest.kt mock for the deployment result. |
| docs/testing/ | Updated BATTLE_TESTING_STRATEGY.md and BATTLE_DEFECT_REGISTER.md. Added BATTLE_CORRECTIONS_REPORT.md. Historical BATTLE_TEST_BASELINE.md and BATTLE_PHASE_1C_REPORT.md are retained. |

## Subsequent feature integration

After reviewing and committing master, the maintainer can merge that reviewed revision into feature/steam-desktop. Preserve any untracked historical documents before switching branches. Expect add/add conflicts in the seven Phase 1B/1C test files and overlapping edits in BattleEngine.kt, app/build.gradle.kts, the version catalog and testing documentation. Keep corrected expectations, seed support and the match draw from master once each. Retain the feature branch's shared dependency, module configuration and GameType relocation. Rerun Android tests, coverage and both replay modes on the merged branch before resuming desktop extraction.

## Validation results

The Android debug build and final unit suite passed. Both Android Studio Gradle and the Windows wrapper ran the Android tasks. The normal suite discovered 92 cases, with 90 passed, 0 failed and the two opt-in batches skipped. Running the four filtered batch invocations separately produced one pass, zero failures and zero skips per invocation. Coverage repeated 90 passes and two opt-in skips. The repository and history tests use test doubles. No external player persistence was exercised.

### Simulation comparison

P1 and P2 identify physical players. The casualty columns count ships lost by that player. The historical 100-case CSV has no casualty column, so its counts are derived from the two four-ship initial fleets and surviving IDs in each final board.

| Seed range and replay | P1 wins | P2 wins | Draws | Draw rate | Turn limit | P1/P2 casualties | Turns | Actions | Selected-ID substitutions |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1000–1099 historical | 13 | 7 | 80 | 80% | 0 | 188/186 | 313 | 1475 | Unmeasured |
| 1000–1099 corrected type/count | 16 | 7 | 77 | 77% | 0 | 188/188 | 321 | 1500 | 0 |
| 1000–1099 corrected exact IDs | 16 | 7 | 77 | 77% | 0 | 188/188 | 321 | 1500 | 0 |
| 1000–1999 historical | 302 | 273 | 398 | 39.8% | 27 | 2009/1976 | 3766 | 20029 | Unmeasured |
| 1000–1999 corrected type/count | 305 | 284 | 385 | 38.5% | 26 | 2016/1980 | 3733 | 19978 | 1282 |
| 1000–1999 corrected exact IDs | 306 | 284 | 385 | 38.5% | 25 | 2016/1982 | 3726 | 19961 | 0 |

All four final batches recorded zero invalid deployments, invariant failures, action-limit exits and decision/watchdog timeouts. In exact mode, each submitted fleet was checked against its planner's ordered IDs before combat. The historical selection adapter substituted 1,282 IDs in 209 expanded battles. The fleet still conserved IDs. Exact replay changed 201 expanded final-board strings and one terminal outcome compared with that adapter. Seed 1523 (cruiser-heavy, EASY/HARD) changed from a 24-turn limit to a P1 win on turn 17. The smaller fixtures have a single ship of each type and produced identical final boards in both modes.

Against the historical rows, 15 of 100 and 67 of 1,000 terminal outcomes changed under the corrected rules with type/count selection retained. Combat resolution and base thresholds feed both planning and combat. These batches use pre-spread maximum-size formations and do not exercise random opening deployment. The per-seed share of the historical differences attributable to each individual rule remains unmeasured. No balance or strategy parameters were tuned.

An intermediate run rejected 100 maximum-size simulations in the comparison adapter. Replaying a full simultaneous formation as sequential UI clicks can encounter a full destination before its planned departure. The adapter now resolves historical type/count intent with the production insertion-order selector and submits a complete projected deployment. Both replay modes share the production DTO serializer and deployment validator. The interactive Android move continues to enforce capacity at the time of each individual command.

### JaCoCo

Counts are covered/total from the final debug JVM test report. Named rows refer to individual compiled classes. The coordinator row excludes generated coroutine classes.

| Scope | Lines | Branches |
|---|---:|---:|
| Android app | 2639/15064 | 1299/7251 |
| BattleEngine | 248/253 | 267/341 |
| CalculateBattleKt | 41/41 | 42/50 |
| EncounterFleet | 19/19 | 10/10 |
| AiMovement planner | 169/169 | 187/214 |
| BattleTurnCoordinator | 111/121 | 76/112 |

[Android unit test report](../../app/build/reports/tests/testDebugUnitTest/index.html) · [JaCoCo HTML](../../app/build/reports/coverage/test/debug/index.html) · [Exact expanded rows](../../app/build/reports/battle-simulation/master/exact/expanded.csv) · [Type/count expanded rows](../../app/build/reports/battle-simulation/master/type-count/expanded.csv)

Offline tests exercise DTO reconstruction and mocked SCORED settlement. A real two-client disconnect or malformed exchange, backend authorization, and mixed-version scoring remain rollout checks.

### Emulator and manual checks

A read-only API 37 emulator with temporary user data booted successfully. Before installing the debug APK, the validation enabled airplane mode, verified it, and disabled Wi-Fi and mobile data. Installation succeeded. Activity Manager reported a successful cold start of MainActivity in 12,677 ms. Android Studio inspected the immersive-mode and notification prompts. After dismissing the notification prompt the UI inspection timed out, and a second screenshot request did not return before it was stopped. Manual opening redistribution, slider restrictions and a complete battle on-device remain unverified. The emulator session was stopped. Final Git checks confirmed master and a clean tracked-file whitespace check. Changes remain in the working tree for review.
