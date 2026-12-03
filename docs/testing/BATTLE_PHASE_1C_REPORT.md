# Battle Phase 1C report

## Reference and scope

The branch is `feature/steam-desktop` at reference revision `22ca43df7aa0386607ea947c1aa02ce97e61e49d`. The working reference included the Phase 1B regression work and the approved match-level rule that mutual fleet elimination with neither base captured draws. The original [Phase 1B baseline](BATTLE_TEST_BASELINE.md) remains the historical record.

The baseline command was submitted before the edits. Android Studio delayed starting that shell invocation, and it picked up Phase 1C changes. A filtered pre-production-change run of the existing battle suites passed 28 tests with one opt-in skip. The full wrapper result included Phase 1C and also confirmed the pre-existing Android cases passed. The two shared targets each passed three tests. This distinction matters because a revision hash alone cannot reproduce uncommitted Phase 1B work.

## Test evidence

- Combat oracles use ship HP, per-volley firepower, targeting order and loss-budget timing to derive expected survivors. The mirror swaps relative fleets and budgets while keeping player identifiers at their physical nodes.
- Flow tests use real engine and coordinator instances behind mocked network, history, clock and settlement boundaries. Virtual time covers timer start, expiry, cancellation and restart, queued duplicate starts and the delayed transition back to READY. The original timeout/manual overlap and local capitulation retry cases remain in place.
- Persistent negative IDs survive production wire DTO construction and opponent reconstruction. The engine selects from the ordered fleet by type and quantity. Combat removes the leading matching ID. The scored repository receives the exact destroyed ID, without accessing Firestore.
- Seeded redistribution includes 5, 6, 7 and 11 ships for both roles and a synthetic destination occupancy witness. The maximum fleet simulation starts pre-spread to isolate valid deployment from the known overflow.
- The expanded test writes one reproducible CSV row per battle with both difficulty levels, fleets, initial positions and normalized final state. A per-scenario watchdog outside the simulation coroutine fails the forked test on timeout.

## File inventory

| Action | File |
|---|---|
| Production testability | `app/src/main/java/com/marks2games/gravitygame/battle_game/domain/BattleEngine.kt` adds a defaulted Random argument to starting fleet redistribution. Shuffling and destination selection use that source, which defaults to the same global Random. |
| Test dependency | `gradle/libs.versions.toml`, `app/build.gradle.kts` add coroutines-test at the existing coroutines version and include the expanded CSV among opt-in outputs. |
| Added test | `app/src/test/java/com/marks2games/gravitygame/battle_game/domain/CombatOracleTest.kt` |
| Added test | `app/src/test/java/com/marks2games/gravitygame/battle_game/domain/FleetIdentityRegressionTest.kt` |
| Added test | `app/src/test/java/com/marks2games/gravitygame/battle_game/domain/ExpandedBattleSimulationTest.kt` |
| Added test | `app/src/test/java/com/marks2games/gravitygame/battle_game/domain/turn/CoordinatorTerminalRegressionTest.kt` |
| Added test | `app/src/test/java/com/marks2games/gravitygame/battle_game/domain/turn/TurnTimerRegressionTest.kt` |
| Extended test harness | `app/src/test/java/com/marks2games/gravitygame/battle_game/domain/HeadlessBattleTest.kt` adds optional opening positions and casualty totals while preserving the original fixture and legacy CSV. |
| Documentation | This report and `BATTLE_DEFECT_REGISTER.md` added. `BATTLE_TESTING_STRATEGY.md` and `docs/desktop/STEAM_PORT_PROGRESS.md` appended. |

## Validation results

The final Studio Gradle run passed Android debug assembly, both shared targets, and Windows image creation. The normal Android suite discovered **81 cases**, with **79 passed, 2 opt-in skips and 0 failures**. Phase 1B had 57 passed and one opt-in skip. Phase 1C adds 22 passing fast cases and one opt-in simulation case. The coverage run repeated the same 79 passes. Its XML suite times total 10.171 seconds, including 0.291 seconds across the four new fast suites. The expanded simulation ran one test with 0 failures and 0 skips. 

### JaCoCo comparison

Covered/total counts from the normal Android suite. The engine's denominator includes the approved earlier draw change and the Phase 1C test seam. TinyMap includes its renderer. The extended batch is intentionally excluded from coverage.

| Class | 1B lines | 1C lines | 1B branches | 1C branches |
|---|---:|---:|---:|---:|
| BattleEngine | 157/207 | 199/212 | 95/154 | 127/162 |
| CalculateBattleKt | 91/92 | 91/92 | 56/64 | 56/64 |
| AiMovement entry | 3/3 | 3/3 | n/a | n/a |
| AiMovement planner | 168/168 | 168/168 | 181/206 | 181/206 |
| TinyMap | 28/265 | 28/265 | n/a | n/a |
| BattleTurnCoordinator | 75/95 | 85/95 | 31/70 | 49/70 |
| TurnTimer | 0/35 | 32/35 | 0/8 | 7/8 |

[JaCoCo report](../../app/build/reports/coverage/test/debug/index.html)

### Expanded simulation

The 1,000 Tiny fixtures used seeds 1000–1999. There were 302 Player 1 wins, 273 Player 2 wins, 398 draws and 27 turn-limit exits. The batch logged 3,766 turns, 20,029 moves and 6.954 seconds of scenario time. There were zero invalid actions or other invariant violations reported, zero action-limit exits and zero watchdog timeouts. Per-scenario details include role and fleet composition. These compared fields measure the selected fixtures and seed schedule. [Expanded CSV](../../app/build/reports/battle-simulation/expanded.csv)

### Fleet composition

| Group | Battles | P1 wins | P2 wins | Draws | Draw % | Mean turns | P1/P2 casualties | Limit exits |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| cruiser-heavy | 144 | 26 | 29 | 88 | 61.1 | 3.56 | 339/306 | 1 |
| destroyer-heavy | 144 | 43 | 17 | 83 | 57.6 | 3.42 | 289/294 | 1 |
| ghost-heavy | 144 | 45 | 23 | 76 | 52.8 | 3.33 | 269/292 | 0 |
| max-prespread | 143 | 43 | 50 | 50 | 35.0 | 2.83 | 476/466 | 0 |
| mixed | 144 | 23 | 27 | 94 | 65.3 | 3.20 | 252/241 | 0 |
| unequal | 137 | 47 | 61 | 5 | 3.6 | 7.12 | 253/228 | 24 |
| warper-flank | 144 | 75 | 66 | 2 | 1.4 | 3.05 | 131/149 | 1 |

### Difficulty by role (Player 1 / Player 2)

| Group | Battles | P1 wins | P2 wins | Draws | Draw % | Mean turns | P1/P2 casualties | Limit exits |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| EASY / EASY | 111 | 42 | 36 | 33 | 29.7 | 3.23 | 188/198 | 0 |
| EASY / HARD | 111 | 12 | 66 | 30 | 27.0 | 3.86 | 194/194 | 3 |
| EASY / MEDIUM | 112 | 29 | 63 | 20 | 17.9 | 3.26 | 159/237 | 0 |
| HARD / EASY | 111 | 64 | 11 | 34 | 30.6 | 3.74 | 215/185 | 2 |
| HARD / HARD | 111 | 15 | 16 | 80 | 72.1 | 3.28 | 278/269 | 0 |
| HARD / MEDIUM | 111 | 40 | 8 | 48 | 43.2 | 5.84 | 231/263 | 15 |
| MEDIUM / EASY | 111 | 61 | 25 | 25 | 22.5 | 3.30 | 227/162 | 0 |
| MEDIUM / HARD | 111 | 15 | 32 | 64 | 57.7 | 3.06 | 278/237 | 0 |
| MEDIUM / MEDIUM | 111 | 24 | 16 | 64 | 57.7 | 4.32 | 239/231 | 7 |

### Fixture side assignment

| Group | Battles | P1 wins | P2 wins | Draws | Draw % | Mean turns | P1/P2 casualties | Limit exits |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| As listed | 504 | 101 | 171 | 220 | 43.7 | 3.69 | 1112/947 | 12 |
| Flipped fixture | 496 | 201 | 102 | 178 | 35.9 | 3.84 | 897/1029 | 15 |

The desktop inspection script passed with 192 files, 48 archives, 10,147 archive entries and one Skiko DLL. It flagged zero paths or credential markers. The Gradle wrapper repeated Android assembly and tests, both shared targets, and Windows image creation in 42 seconds. The filtered legacy batch passed in 6 seconds and reproduced all Phase 1B outcome totals for seeds 1000–1099, with 13 Player 1 wins, 7 Player 2 wins, 80 draws and 1,475 moves. Git diff --check passed.

## Readiness

**Block migration of battle production code pending review.** Pure fixtures now provide a reference for later commonTest ports. The reproduced Warper perspective mismatch and illegal redistribution remain regressions in the source implementation. Tests cover the ordered persistent-ID path and repository settlement inputs. They do not establish parity for the aggregate simulation harness, whose type-count adapter can choose a different same-type ID. True parallel timer invocations, a real Firebase DTO mapping round trip, and end-to-end online settlement remain unverified. Keep platform boundary tests on Android and move the combat oracles, topology, deterministic deployment and normalized fixtures as their production dependencies eventually move.

Follow the prioritized Phase 1D corrections and separate owner decisions in the [defect register](BATTLE_DEFECT_REGISTER.md).
