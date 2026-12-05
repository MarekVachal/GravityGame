# Steam Phase 2B acceptance report

Validation ran on `feature/steam-desktop` at `5631d4e`. Phase 2B moved the combat resolver, route and selection rules, outcome decision and stateful BattleEngine into shared code. Android supplies the AI fleet factory and turn planner and binds the engine in Hilt's ViewModel component. The desktop example uses the same engine for one fixed offline battle. This validation slice changed documentation only.

## Build and regression checks

| Offline Gradle check | Result |
|---|---|
| Android debug assembly and Hilt compilation | Passed. |
| Full Android debug unit suite | 88 discovered, 86 passed, 2 opt-in replay batches skipped, 0 failures. |
| Shared desktop and Android host tests | 40 passed on each target, 0 skips or failures. |
| Focused Android regressions | 45 passed, 0 skips or failures. The selection covered the combat oracle, battle rules, engine snapshots, ship identity, movement and undo, opening redistribution and retry, AI planning, coordinator guards, exact ship selection and deployment wire mapping. |
| Windows desktop distributable | Passed. |

The full build used `:app:assembleDebug :app:testDebugUnitTest --rerun :shared:desktopTest --rerun :shared:testAndroidHostTest --rerun :desktopApp:createDistributable --offline`.

The focused invocation used `:app:testDebugUnitTest --rerun --offline` with the following filters.

- `com.marks2games.gravitygame.battle_game.domain.CombatOracleTest`
- `com.marks2games.gravitygame.battle_game.domain.BattleRulesRegressionTest`
- `com.marks2games.gravitygame.battle_game.domain.BattleEngineTest`
- `com.marks2games.gravitygame.battle_game.domain.FleetIdentityRegressionTest`
- `com.marks2games.gravitygame.battle_game.domain.BattleCommandRegressionTest`
- `com.marks2games.gravitygame.battle_game.domain.AiMovementTest`
- `com.marks2games.gravitygame.battle_game.domain.turn.BattleTurnCoordinatorTest`
- `com.marks2games.gravitygame.battle_game.domain.turn.CoordinatorTerminalRegressionTest`
- `com.marks2games.gravitygame.battle_game.domain.HeadlessBattleTest.exactReplayMovesTheSecondOfTwoIdenticalTypes`
- `com.marks2games.gravitygame.battle_game.data.model.realtime_database.DeploymentWireTest`

## Exact-ID replay

Both batches ran separately with `:app:testDebugUnitTest --rerun --offline`, `-PbattleSeed=1000` and `-PbattleExactIds=true`. Each batch passed with zero skips, invariant violations, ID substitutions or watchdog exits.

| Gradle filter and scenario count | Seeds | P1 wins | P2 wins | Draws | Turn limits | Turns | Actions | P1/P2 casualties |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `HeadlessBattleTest.extendedBatch`, `-PbattleScenarios=100` | 1000–1099 | 16 | 7 | 77 | 0 | 321 | 1,500 | 188/188 |
| `ExpandedBattleSimulationTest`, `-PbattleScenarios=1000` | 1000–1999 | 306 | 284 | 385 | 25 | 3,726 | 19,961 | 2,016/1,982 |

The legacy-size totals match the corrected Phase 2A run. The expanded output and archive each contained exactly one row for every seed from 1000 through 1999. All 18 deterministic CSV fields matched by seed, including the fixture and inputs, ordered final board, result, turns, actions, casualties and violation and substitution fields. Only `elapsedMs` was excluded. There were zero mismatched seeds. [Phase 2A acceptance report](STEAM_PHASE_2A_REPORT.md) · [Tracked 2A.0 archive](reference/phase-2a0-e6538f5-exact-1000-1999.csv)

## Artifact and runtime checks

| Check | Result |
|---|---|
| Image inspection | `powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File .\docs\desktop\Inspect-DesktopImage.ps1` exited 0. Inspected 192 files, 48 archives, 10,230 entries and one Skiko DLL. Zero flagged paths or credential markers. |
| Windows packaged smoke | Passed. The launcher opened the Gravity Game window with Java overrides cleared and PATH limited to Windows System32. The window process loaded `runtime/bin/server/jvm.dll` from the generated image. Closing the window normally returned exit code 0 for both the window process and the launcher. |
| Scripted battle | Passed. The captured window showed P1 moving 0 → 1 and losing. The ordered fleets changed from P1 `[-12, -41]` and P2 `[-20, -30, -10]` to P1 `[]` and P2 `[-30, -10]`, corresponding to two P1 casualties and one P2 casualty. The screenshot crop ended above the casualty label. |
| Android device launch and gameplay | NOT RUN. Android Studio reported no running devices. |
| Clean Windows VM, live Firebase or two-client online exchange, and minified release | NOT RUN. |

## Acceptance

Phase 2B passed the planned build, regression, exact-ID replay and packaged Windows smoke checks. The Windows result closes the outstanding 2B.6 host check. The expanded run reported zero deterministic differences and matched the expected 306/284/385/25 outcome totals. Phase 2B stops at the fixed offline desktop demo. The next port slice is outside this acceptance run.
