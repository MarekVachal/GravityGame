# Battle testing strategy

## Architecture and rules

Paths below are relative to the Android Kotlin package. `battle_game/domain/BattleEngine.kt` publishes immutable board snapshots and movement records. `battle_game/data/model/Location.kt` stores ordered edges, ownership, local and remote fleets, loss budgets and battle history. Ship IDs are scoped to a fleet. Engine methods address locations by index, so the Tiny map's contiguous ordered IDs are a contract.

`battle_game/ui/maps/TinyMap.kt` is the only map. Its bases are 0 and 7, with six ships per position, eleven per fleet and an 80-second online turn. `SharedPlayerDataRepository` selects the map and roles. `SelectArmyViewModel` and `BattleViewModel` assemble free or scored fleets. A count-based free fleet appends one Warper. Cruiser, Destroyer, Ghost and Warper have HP 10/10/5/1 and firepower 1/2/1/2.

Ordinary moves follow edges and cannot connect two enemy-owned locations. A Warper can move between nonadjacent locations. Other ships in a Warper order still require legal routes. Reachability and selection are UI-facing gates. Moving updates origin, destination, moved flag and the undo record. Only unmoved ships are selected. Mixed fleets fight automatically after deployment. 

`battle_game/domain/CalculateBattle.kt` attacks the most numerous opposing type first, breaking ties by ship priority and removing the first ship of that type. HP is tracked locally during resolution. Ownership adds one firepower. Ghosts subtract Destroyer firepower and remaining Destroyer contribution is capped by target fleet size. Firepower spills to subsequent targets. Loss budgets are compared at the end of a firepower round. A contested node can draw, and an uncontested fleet claims its node. Both bases captured produces a draw. Simultaneous fleet elimination with neither base captured produces a draw. The remaining cases preserve the existing loss and win precedence.

`battle_game/domain/ai/AiMovement.kt` searches legal deployments, then scores projected production combat. EASY uses seeded random order, variation, selection and a loss budget of one. MEDIUM prioritizes ship value and considers multiple loss budgets. HARD also searches reverse priority and evaluates counterattack exposure. Difficulty tests characterize behavior and check legality. Tactical quality requires separate evaluation. `AiSelectArmy.kt` uses global randomness to compose a fleet. Starting fleet distribution also uses global randomness. The engine's live AI uses the default random provider. The test harness calls the actual planner with its existing Random constructor.

`BattleTurnCoordinator` handles setup, ready, opponent waiting or AI calculation, combat, next-turn delay and finish. `TurnTimer` uses coroutine delay on an injected scope. Online setup and turns exchange DTOs through `BattleGameRepository`. Timeout awards a win and capitulation ends the session. `FirebaseMatchmakingRepository` supplies room roles and readiness. `FirestoreBattleHistoryRepository` records results and settles scored fleet and territory. The coordinator uses UUID, wall clock, coroutine scheduling and external persistence. The harness avoids those dependencies and uses no real-time turn delay.

## Coverage inventory

| Area | Existing tests | Added checks and gaps |
|---|---|---|
| Setup and map | Existing engine tests construct fixture boards | Game rules suite pins actual Tiny ID, fallback, order, edges, bases, limits, timer configuration, role setup and ship attributes. Initial distribution and actual ViewModel selection remain gaps. |
| Movement | BattleEngineTest checks snapshots and undo. AiMovementTest checks warp, capacity and hostile edges. | Full target, null selection, unreachable routes, move flag, loss budget and turn reset. Invalid raw indices and production view gesture routing are untested. |
| Combat | BattleEngineTest checks input immutability and casualty tracking. | Draw, defense bonus, Ghost/Destroyer interaction, fragile Warper and target order. Independent spillover and remaining-firepower boundary oracles are still needed. |
| Termination | Existing dual-base draw. Coordinator covers capitulation, save retry and one expiry/manual race with mocks. | Local and opposing fleet elimination, simultaneous elimination precedence, capture, and full scripted dual warp. Remote capitulation, timeout race, post-finish actions and concrete timer scheduling remain gaps. |
| AI | AiMovementTest checks all levels for legality, undefended base objective, HARD home defense and hostile routes. | Seed replay, no units, movement identity/position/capacity, and matched-level AI simulations. No subjective strength assertion. |
| Online and persistence | FirebaseMatchmakingRepositoryTest checks contention, ready/full role assignment, membership and listener disposal. ResolveScoredTerritoryUseCaseTest checks win expansion, loss constraints and draws. SummarizeBattleHistoryTest checks history totals. | Firebase wire delivery, duplicate callbacks, matches interrupted by disconnect and scored settlement are outside the headless harness. |

## Fixtures and characterization

Expected map, movement, damage outcomes and scripted draw snapshots are declared in the tests. The harness uses the production map data, two deployment functions, one actual BattleEngine and production wire DTOs. Each planner sees the same pre-turn board from its own perspective. Local movement uses type-based engine selection and opponent movement uses the wire adapter. The harness applies the real combat and result methods. A deployment callback can be scripted or backed by seeded AiMovement, permitting all three pairings. Custom maps must honor the engine's contiguous index contract. Use fleets that already fit the position limit. Starting overflow redistribution and the live coordinator are outside this test layer. When same-type units are interchangeable, local type-based movement can assign different IDs than a planner would. A dedicated scored identity fixture remains necessary.

Invariants validate fleet identity and legal deployment, per-node capacity and casualty accounting. Limits cap turns and moved units. Planner timeout uses cooperative coroutine cancellation, so it cannot preempt a synchronous infinite loop inside combat. CSV records seed, fixture parameters, result, turns, actions, normalized final board, violation and elapsed time. Execution times are observational. A limit is an explicit outcome rather than a victory or draw. See the baseline for observed results.

## Run and reproduce

```powershell
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:testDebugUnitTest --tests "*HeadlessBattleTest.extendedBatch" -PbattleScenarios=100 -PbattleSeed=1000
```

The normal suite skips the extended test by JUnit assumption. The explicit invocation enables it and writes `app/build/reports/battle-simulation/results.csv`. Use 1000 for larger batches. Copy a failing row before running again. Run the same command with `-PbattleScenarios=1` and `-PbattleSeed=<seed from row>`. Difficulty is derived from seed modulo three. Opponent seed is seed XOR 91. Fleets are Cruiser, Destroyer, Ghost and Warper per side, on TINY. Limits are 24 turns and 300 moves per battle.

## Suspected existing defects and migration gates

`moveFleet` itself does not check adjacency, capacity, indexes or battle phase. Current callers rely on selection gates. Initial distribution checks destination enemy fleet size rather than destination local fleet size, so local overflow is possible. `undoLastMove` restores fleets and record but leaves destination loss budget in place. A characterization reproduces two Warpers destroying each other while both sides retain firepower. Combat returns the local player via an early return before checking both loss budgets. These are source findings. Balance and implementation remain as observed.

Move pure ship/movement/combat, map topology, AI contracts and scripted snapshots to commonTest as their production dependencies move. Keep Android ViewModel, SDK listener and real timer integration tests in the appropriate platform suites. Before broad migration, add independent combat spillover and asymmetric-loss oracles, verify starting distribution, add a ship-ID-sensitive fleet fixture and protect coordinator terminal transitions. Resolve or explicitly characterize confirmed defects before integrating migrated gameplay.

## Phase 1C regression and simulation commands

`CombatOracleTest` verifies hand-calculated volleys and swaps local and remote roles while keeping physical ownership and IDs. `FleetIdentityRegressionTest` verifies destination budgets, wire DTO reconstruction and persistent ID selection. `CoordinatorTerminalRegressionTest` drives the real engine and coordinator against repository boundary mocks. `TurnTimerRegressionTest` advances the existing coroutine timer using one virtual scheduler.

```powershell
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:createDebugUnitTestCoverageReport -PbattleCoverage=true
.\gradlew.bat :app:testDebugUnitTest --tests "*ExpandedBattleSimulationTest" -PbattleScenarios=1000 -PbattleSeed=1000
```

The expanded run writes `app/build/reports/battle-simulation/expanded.csv`. The legacy batch still writes `results.csv` with its original seed mapping. Reproduce a row with `-PbattleScenarios=1` and `-PbattleSeed=<row seed>` using the matching test filter. The expanded CSV records both deployed fleets with IDs, indexed opening positions, both difficulty levels, scenario orientation, outcome and casualties. The second planner uses seed XOR 91. Maximum-size fleets start in a pre-spread legal formation so the batch can test gameplay independently of the reproduced redistribution overflow. The harness supports arbitrary valid compositions and formations through its fixture API.

Each expanded scenario has a 20-second watchdog outside its coroutine. The test records the seed, fails the batch and returns control to the forked test JVM if simulation code stops responding to interruption. The simulation thread is a daemon and cannot keep that JVM alive. This bounds a synchronous loop as well as a suspended planner. Test workers still require ordinary Gradle process monitoring for failures outside the harness.

Known observations are executable assertions. Use the filters listed in the [defect register](BATTLE_DEFECT_REGISTER.md) to reproduce them in isolation. [Phase 1C validation](BATTLE_PHASE_1C_REPORT.md) records measured results and remaining gates.

## Android master regression procedure

Master uses Android JVM unit tests with JUnit 4, the existing MockK repository doubles and coroutines-test at the production coroutines version. The two large batches opt in through Gradle properties. The planner, command validation, wire reconstruction, combat and scored settlement are production code. External persistence is mocked. The concentrated opening is covered separately from the pre-spread maximum-size simulation fixture.

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest
.\gradlew.bat :app:testDebugUnitTest --tests "*HeadlessBattleTest.extendedBatch" -PbattleScenarios=100 -PbattleSeed=1000 -PbattleExactIds=false
.\gradlew.bat :app:testDebugUnitTest --tests "*ExpandedBattleSimulationTest" -PbattleScenarios=1000 -PbattleSeed=1000 -PbattleExactIds=false
.\gradlew.bat :app:testDebugUnitTest --tests "*HeadlessBattleTest.extendedBatch" -PbattleScenarios=100 -PbattleSeed=1000 -PbattleExactIds=true
.\gradlew.bat :app:testDebugUnitTest --tests "*ExpandedBattleSimulationTest" -PbattleScenarios=1000 -PbattleSeed=1000 -PbattleExactIds=true
.\gradlew.bat :app:createDebugUnitTestCoverageReport -PbattleCoverage=true
```

The corrected default replays the planner's full ordered list of IDs. The historical adapter resolves local moves by type and quantity for comparison. Each mode writes results.csv and expanded.csv below app/build/reports/battle-simulation/master/{type-count,exact}. The single-seed replay uses the same fixture selection as its parent batch. The dedicated second-Cruiser regression checks which persistent ID moved. See [the corrections report](BATTLE_CORRECTIONS_REPORT.md) for measured results. Earlier sections describe the Phase 1B and 1C reference.
