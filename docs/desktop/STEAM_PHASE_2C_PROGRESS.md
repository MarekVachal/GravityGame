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

