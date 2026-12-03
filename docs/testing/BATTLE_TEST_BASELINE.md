# Android battle regression baseline

Reference revision `22ca43df7aa0386607ea947c1aa02ce97e61e49d` on `feature/steam-desktop`. The working tree was clean before changes. The reference implementation is the Android production battle stack. See the [battle testing strategy](BATTLE_TESTING_STRATEGY.md) for rule and test inventories.

## Executed validation

| Check | Result |
|---|---|
| Before changes, Android debug assembly and unit tests | Passed in Android Studio. 46 passed, 0 failed, 0 skipped. |
| Before changes, shared tests | 3 passed on desktop JVM and 3 passed on Android host, with 0 failures or skips. |
| First expanded run | 55 passed, 1 failed, 1 skipped. The new target-priority test assumed a second Ghost would be targeted without recomputing the surviving type counts. Corrected the new fixture from source and kept all existing expectations. |
| Final wrapper Android debug assembly and fast tests | 57 passed, 0 failed, 1 skipped. This includes 11 new fast cases. The extended JUnit case skips by default. |
| Final wrapper shared tests | 3 passed on desktop JVM and 3 passed on Android host. |
| Final wrapper Windows application image | `:desktopApp:createDistributable` succeeded, up to date. Combined wrapper run took 40 seconds. |
| Existing desktop artifact inspection | Passed. 192 files, 48 archives, 10,147 entries, one Skiko DLL, zero flagged paths or credential markers. |
| Opt-in extended suite | 1 passed, 0 failed, 0 skipped. JUnit suite took 1.35 seconds. Wrapper took 9 seconds. |

### Simulation results

100 Tiny AI-versus-AI battles, seeds 1000–1099, with identical mixed fleets and difficulty paired by seed. From Player 1's perspective, there were **13 wins, 7 losses and 80 draws**. No invariant violations, exceptions, timeouts or turn/action limit exits occurred. The longest game took 8 turns. The batch applied 1,475 ship moves and logged a total of 1,030 ms across scenarios in the wrapper run. A subsequent Studio rerun reproduced the outcome counts and logged 713 ms. The result distribution describes this fixture and seed set. [Raw CSV](../../app/build/reports/battle-simulation/results.csv)

### Line and branch coverage

AGP's optional JaCoCo report ran successfully with 57 passed, 1 skipped and 0 failed. Counts below are covered/total. Kotlin coroutine branches may include compiler-generated paths. TinyMap includes its unexecuted Compose renderer.

| Class | Lines | Branches |
|---|---:|---:|
| BattleEngine (including movement) | 157/207 | 95/154 |
| CalculateBattleKt | 91/92 | 56/64 |
| AiMovement entry point | 3/3 | n/a |
| AiMovement planner | 168/168 | 181/206 |
| TinyMap (topology and drawing) | 28/265 | n/a |
| BattleTurnCoordinator | 75/95 | 31/70 |
| TurnTimer | 0/35 | 0/8 |

Run `.\gradlew.bat :app:createDebugUnitTestCoverageReport -PbattleCoverage=true`. [Coverage report](../../app/build/reports/coverage/test/debug/index.html) · [AGP coverage documentation](https://developer.android.com/studio/test/coverage-report)

## Observed behavior and known risks

The scripted double warp captures both bases in the same turn and draws. The Phase 1B reference returned a local loss for simultaneous fleet elimination with neither base captured. The subsequent result fix returns a draw, as covered by the updated regression test. In isolated combat, two Warpers destroy each other with one firepower left each, yet the calculation returns the local player as winner. The new characterization passes because it records this observed asymmetry. This is a defect candidate for review before migrating combat. Destination loss budgets survive undo, raw move calls rely on prevalidated actions, and starting redistribution checks opposing fleet sizes. These last findings are source observations.

The test harness stops after a result or configured limit. It does not drive network callbacks, the coordinator's delayed next-turn phase, random setup redistribution or Android UI. Software coverage cannot establish the quality of tactical decisions or prove arbitrary combat states terminate. Bring the code review and gameplay owners into any decision to treat the observed asymmetry as intended behavior.

## Phase 2A acceptance

**Conditional readiness.** The rules and seeded AI fixtures provide a reference for reviewing individual pure-code extractions. Before migrating combat or switching Android to a migrated engine, require independent oracles for combat spillover and simultaneous resolution, a deterministic starting redistribution fixture, an identity-sensitive scored fleet replay and coordinator terminal tests for timeout, remote capitulation and rejected post-finish actions. Port pure fixtures to commonTest as dependencies move, run on both targets and compare normalized snapshots to this reference. Keep platform integration coverage on Android.
