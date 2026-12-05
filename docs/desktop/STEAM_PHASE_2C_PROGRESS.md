# Steam Phase 2C progress

## 2C.0 complete

Preparation started on a clean `feature/steam-desktop` worktree at `7fb94cb2493c921686c61e47e3014a93e7b449a9`. The diff from the accepted Phase 2B validation revision `5631d4e` contains only the Phase 2B report and progress documentation. Phase 2C.0 adds this file and the [Phase 2C plan](STEAM_PHASE_2C_PLAN.md).

Both AI files already use common Kotlin and shared models. Fleet generation depends on Kotlin's default random source. The planner already accepts an explicit random source and uses the coroutine core dependency present in shared. The plan records the dependency inventory, order and identity constraints, Android handoff, fixture protocol and independently buildable slices.

### Executed baseline

Ran `:app:testDebugUnitTest --rerun :shared:desktopTest --rerun :shared:testAndroidHostTest --rerun --offline` through Android Studio Gradle.

| Task | Result |
|---|---|
| `:app:testDebugUnitTest` | PASS. 86 passed, 2 opt-in batch tests skipped, 0 failures. |
| `:shared:desktopTest` | PASS. 40 passed, 0 skips or failures. |
| `:shared:testAndroidHostTest` | PASS. 40 passed, 0 skips or failures. |

The [tracked 2A.0 archive](reference/phase-2a0-e6538f5-exact-1000-1999.csv) has one row for each of seeds 1000–1999. Counting the records yielded 306 P1 wins, 284 P2 wins, 385 draws and 25 turn limits. All violation fields were empty, ID substitutions summed to zero, and no row terminated with a watchdog timeout.

### Reused evidence and pending checks

The [Phase 2B report](STEAM_PHASE_2B_REPORT.md) records the exact 1,000-row replay match across all 18 deterministic CSV fields, the separate 100-scenario batch, Android debug assembly, Windows packaging, image inspection and packaged launch. The production and packaging inputs are unchanged from that revision. The tracked CSV has the same Git blob at both revisions (`7c160316917306063ddf7ba134f1f170961a6ae1`).

Fresh Android debug assembly, both opt-in simulation batches, Windows packaging, image inspection and packaged smoke were **NOT RUN** in 2C.0. Android device checks, clean Windows VM, live Firebase or two-client exchange, minified release and pre-migration planner fixture capture were **NOT RUN**. Both executed shared targets are JVM tests.

### Open issues and next step

The existing archive reflects fixed starting fleets and final battle state. It leaves seeded fleet generation and full ordered planner outputs to be verified by the new fixtures. Capture the planner reference in 2C.2a while the planner still runs from the Android source set. Confirm commonTest coroutine test dependency availability for 2C.3.

Next is **2C.1**, moving `AiSelectArmy.kt` with its existing unary callback and default randomness, adding the explicit seeded overload and verifying fleet ordering, identities, RNG calls and Android integration. Phase 2C.0 ends here.

## 2C.1 complete — shared fleet generation

Implemented on `feature/steam-desktop` at base revision `7fb94cb2493c921686c61e47e3014a93e7b449a9`. Moved `AiSelectArmy.kt` to `shared/commonMain` under the same package. The original unary factory delegates to the explicit `Random` overload using `Random.Default`. The two bounded calls retain their order and bounds. Fleet composition, count, order, persistent IDs and ship constructors are unchanged. Android's existing `::createAiArmy` callback resolves to the shared factory with the same BattleEngine supplier contract. `AiMovement.kt` stays in Android.

Added four common tests covering limits 4, 8 and 11, exact random draw bounds and consumption, ordered fleet types and IDs, ship attributes and initial movement fields, and repeatability across consecutive fleet generations on a seeded stream. The fast Android suite also covers the production factory and supplier path.

| Offline Gradle check | Result |
|---|---|
| `:app:assembleDebug` | PASS. Debug APK produced. |
| `:app:testDebugUnitTest --rerun` | PASS. 86 passed, 2 opt-in batches skipped, 0 failures. |
| `:shared:desktopTest --rerun` | PASS. 44 passed, 0 skips or failures. |
| `:shared:testAndroidHostTest --rerun` | PASS. 44 passed, 0 skips or failures. |
| `:app:testDebugUnitTest --rerun --tests com.marks2games.gravitygame.battle_game.domain.ExpandedBattleSimulationTest -PbattleSeed=1000 -PbattleScenarios=1000 -PbattleExactIds=true` | PASS. 1 passed, 0 skips or failures. |

Compared `app/build/reports/battle-simulation/master/exact/expanded.csv` with the [tracked reference](reference/phase-2a0-e6538f5-exact-1000-1999.csv). Both had one record per seed from 1000 through 1999. All 18 deterministic fields matched for every seed, excluding only `elapsedMs`. The replay recorded 306 P1 wins, 284 P2 wins, 385 draws and 25 turn limits, with 3,726 turns, 19,961 actions and 2,016/1,982 P1/P2 casualties. There were zero ID substitutions, invalid deployments, watchdog timeouts or other violations.

The separate legacy-size batch, Android device checks, desktop packaging and packaged smoke, and pre-migration planner fixture capture were **NOT RUN** in this slice. Next is **2C.2a**, capturing ordered deterministic outputs from the existing Android planner before moving it.

## 2C.2a complete — Android planner reference

Captured the Android planner on `feature/steam-desktop` at `f0b1cbc60e48d0bd40d8da84449941f96fc33b85` before moving production code. Two separate offline Gradle runs of `AiMovementTest` and `AiPlannerParityTest` each passed all five tests and produced identical reference text. A third run passed against the frozen Kotlin fixture. The 11 plans cover all difficulties, both player perspectives, an over-capacity opening, a directed tie with duplicate ship types, an empty fleet, Warper capture and defense, and hostile routes. The two consecutive Easy calls retain one RNG stream. Records include both ordered fleets, IDs and movement fields, ownership, loss budgets and the next random draw per sequence.

## 2C.2b complete — shared planner

Moved `AiMovement.kt` with its private planner and helpers from Android to the same package in shared/commonMain. Its Git blob matches the original (`2710f4a3ead78699196efed5ee5ac9c7d08ce8d9`). Android's coordinator supplies the shared suspend planner through the existing BattleEngine callback. The Android debug assembly passed. Before moving the tests, the fast Android suite passed 87 tests with two opt-in skips, and both shared targets passed 44 each.

Ran `:app:testDebugUnitTest --rerun --tests com.marks2games.gravitygame.battle_game.domain.ExpandedBattleSimulationTest -PbattleSeed=1000 -PbattleScenarios=1000 -PbattleExactIds=true --offline`. One batch passed, zero skips. Compared the generated expanded CSV with the [tracked reference](reference/phase-2a0-e6538f5-exact-1000-1999.csv) by seed. Each file contained one row per seed from 1000 through 1999. All 18 deterministic fields matched for every seed, excluding only `elapsedMs`. The full comparison includes the planned 100-seed prefix. Results were 306 P1 wins, 284 P2 wins, 385 draws and 25 turn limits across 3,726 turns and 19,961 actions. P1/P2 casualties were 2,016/1,982. Invalid deployments, ID substitutions, watchdog timeouts and other violations were zero.

### Final 2C.2 verification with common tests

Moved the four existing movement tests and the frozen planner reference test to commonTest. Both targets use the existing coroutine-test catalog dependency and `runTest`. A fifth movement test cancels Easy during its first candidate expansion and checks that the next unit is never searched. The Android coordinator and platform integration suites remain in the app module.

| Final offline check | Result |
|---|---|
| Android debug assembly | PASS |
| Android fast unit tests | 82 passed, 2 opt-in batches skipped, 0 failures |
| Shared desktop JVM tests | 50 passed, 0 skipped or failed |
| Shared Android host tests | 50 passed, 0 skipped or failed |
| Expanded exact-ID replay after relocating tests | 1 passed. All 1,000 records again matched the archive on all 18 deterministic fields. |

Both shared test reports include the cancellation case and the same pre-migration planner reference. The shared-test parity work listed under 2C.3 in the plan was included in this requested migration. The separate legacy-size batch, Android device checks, desktop gameplay, packaging and packaged smoke were **NOT RUN**. The next planned implementation slice is the offline desktop demonstration.

## 2C.3 complete — shared AI regression parity

Verified from `4bdd20f3afc150d996cc7d44d23560297ace2ee4` on `feature/steam-desktop`. Both shared targets passed the same 11 pre-migration planner records, covering all difficulties, ordered persistent IDs, empty and blocked movement, offensive and defensive play, and deterministic random consumption. Both also passed the existing search cancellation test.

Added three complete AI-versus-AI fixtures from the [tracked pre-migration archive](reference/phase-2a0-e6538f5-exact-1000-1999.csv). Both sides retain their seeded planners across turns and plan from the same pre-deployment board. Each turn uses the production deployment projection and BattleEngine validation, checks the applied ship IDs in order, and resolves combat through the engine. Both targets matched the archived termination, turns, actions, casualties and normalized final board ownership and fleet order.

| Seed | Opening | P1 / P2 difficulty | P1 result | Turns | Actions | P1 / P2 casualties |
|---|---|---|---|---:|---:|---:|
| 1001 | Pre-spread full fleets | Easy / Hard | Loss | 2 | 29 | 4 / 3 |
| 1013 | Mixed fleets | Medium / Hard | Draw | 3 | 14 | 2 / 2 |
| 1047 | Advanced Warper | Medium / Easy | Win | 2 | 11 | 1 / 1 |

A separate test checks the exact seeded opponent fleet at map limit six, including its type order, persistent IDs and base positions. The real planner runs through `playAiTurn`. An inactive session leaves the snapshot intact. An active session commits the same seeded plan and records its ordered moves.

| Offline Gradle check | Result |
|---|---|
| `:shared:desktopTest --rerun` | 54 passed |
| `:shared:testAndroidHostTest --rerun` | 54 passed |
| `:app:testDebugUnitTest --rerun` | 82 passed, 2 opt-in batches skipped |
| Expanded Android exact-ID replay for seeds 1000–1999 | 1 passed, 0 skips |

There were zero mismatches in the shared planner or battle fixtures. The expanded run matched all 18 deterministic CSV fields for all 1,000 seeds, excluding only `elapsedMs`. It recorded 306 P1 wins, 284 P2 wins, 385 draws and 25 turn limits, with zero ID substitutions, invalid deployments, watchdog timeouts or other violations.

The full extended harness remains opt-in in the app module. Moving it to common code would require porting the Gradle property inputs, JVM file output and threaded watchdog. The portable suite exercises the bounded archive sample through shared game code. The separate legacy-size batch and device or packaged desktop checks were **NOT RUN**. The next planned slice is the offline desktop demonstration.
