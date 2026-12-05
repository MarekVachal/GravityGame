# Steam desktop port — Phase 1 build bridge

## Implementation and scope

The initial Gradle build included only `:app`. The bridge adds `:shared` (Android-KMP library and desktop JVM variants) and `:desktopApp` (Kotlin/JVM Compose launcher). Both clients consume the same GameType definition. The 960 × 540 resizable offline window displays Gravity Game, the enum entries and the result of parsing SCORED. Closing it exits the application. Android keeps its existing activities, Hilt/Firebase setup, application ID, release keystore configuration, version code 14 and version name 1.3.1.

At baseline Git reported branch `feature/steam-desktop` and only untracked `docs/`. The approved analysis on this branch is [docs/STEAM_PORT_ANALYSIS.md](../STEAM_PORT_ANALYSIS.md). Its contents matched the full previously approved plan. The compatibility finding was added in place.

## File inventory

| Action | Repository path |
|---|---|
| Modified | `.gitignore` — excludes generated build trees for the new modules |
| Modified | `settings.gradle.kts` — includes the two modules |
| Modified | `build.gradle.kts` — Android-KMP and Compose compiler plugin declarations |
| Modified | `app/build.gradle.kts` — shared dependency, inherited Compose compiler version and optional release signing properties during configuration |
| Moved intact | `app/src/main/java/com/marks2games/gravitygame/battle_game/data/model/enum_class/GameType.kt` → `shared/src/commonMain/kotlin/com/marks2games/gravitygame/battle_game/data/model/enum_class/GameType.kt` |
| Created | `shared/build.gradle.kts` |
| Created | `shared/src/commonTest/kotlin/com/marks2games/gravitygame/battle_game/data/model/enum_class/GameTypeTest.kt` |
| Created | `desktopApp/build.gradle.kts` |
| Created | `desktopApp/src/main/kotlin/com/marks2games/gravitygame/desktop/Main.kt` |
| Created | `docs/desktop/Inspect-DesktopImage.ps1` — read-only artifact inspection, including nested archives |
| Updated | `docs/STEAM_PORT_ANALYSIS.md` — distinguishes the supported plugin API from the tested vendor version range |
| Created | `docs/desktop/STEAM_PORT_PROGRESS.md` — this record |

## Toolchain and dependency decisions

| Component | Baseline and Phase 1 decision |
|---|---|
| Gradle, AGP | Wrapper 9.9.2, AGP 9.5.2. Use `com.android.kotlin.multiplatform.library` from the same AGP and its `kotlin.android` DSL with Android host tests enabled. |
| Kotlin | KGP, Compose compiler and existing Android serialization plugin 2.4.21. Reuse root KGP for both Kotlin plugins. Compile the bridge for Java 17 and keep Android minimum 29 / compile SDK 37. |
| Compose | Android BOM 2026.11.01, foundation/layout 1.13.0. Add JetBrains Compose Gradle plugin 1.12.2 and its Windows x64 Desktop runtime for the launcher. Android retains its existing BOM. |
| Annotation processing and DI | KSP root plugin 2.3.6, buildscript catalog dependency 2.3.14, Hilt 2.60.1. Preserve existing declarations. Shared and desktop require neither processor. |
| JDK and host | Windows 11 amd64. Studio launcher JBR 25.0.4. Gradle daemon criteria select Oracle 23, with Oracle 23.0.2+7-58 installed. jpackage and jlink require a full packaging JDK. |
| Testing | Common tests use Kotlin test. The three fixtures exercise FREE/SCORED order and parsing, rejection of unknown/empty/case/whitespace variants, and a missing field via a safe call. The original extension receiver is non-null String. Invalid input returns null. Callers still choose their own fallback. |

Google documents the Android-KMP plugin and host-test DSL. JetBrains lists Windows x64 and JDK 17+ packaging. Kotlin's published fully supported range for 2.4.21 ends at Gradle 9.7.0 and AGP 9.3.1. Local execution establishes what works here; it cannot extend vendor coverage. No toolchain downgrade or compatibility-check suppression was introduced. [Android-KMP library plugin](https://developer.android.com/kotlin/multiplatform/plugin) · [KMP version table](https://kotlinlang.org/docs/multiplatform/multiplatform-compatibility-guide.html) · [Compose compatibility](https://kotlinlang.org/docs/multiplatform/compose-compatibility-and-versioning.html)

The shared enum and parser need only common Kotlin. There is no JVM intermediate source set in this slice. The existing matchmaking caller retains its null handling. Release signing values are nullable during Gradle configuration, so configuring desktop tasks does not dereference absent Android passwords. Android release signing still uses the original PKCS12 configuration and property names.

## Validation record

| Check | Result |
|---|---|
| Baseline Android debug assembly | PASS via Android Studio Gradle. First plain-shell wrapper invocation could not start Java. |
| Baseline Android unit tests | PASS, 46 passed, 0 skipped, 0 failed. No pre-existing test failure observed. |
| Shared model inspection | PASS. Original and relocated IDE contents match, and the source index finds one production enum and extension. |
| Initial integrated build | A migration buildscript error passed a TaskProvider to Compose's dependsOn DSL. Corrected to the task name and reran validation. |
| Final Android debug assembly and Android unit tests | PASS via Windows wrapper, 46 tests across 14 XML suites, 0 failures, errors or skips. |
| Shared Android host tests | PASS, 3 tests, 0 failures, errors or skips. |
| Shared desktop JVM tests | PASS, 3 tests, 0 failures, errors or skips. |
| Windows createDistributable | PASS. Final combined wrapper invocation finished successfully (2m 21s). The package task was up to date following the preceding Studio build, whose tool connection timed out. Image verified present on disk. |

The image root contains `GravityGame.exe`, `app/` and `runtime/`. The app payload has 47 JARs, including the launcher and shared JVM artifact, and `skiko-windows-x64.dll`. The runtime release manifest identifies Java 23.0.2 and seven modules including java.desktop. Explicit package inputs are the desktop jar task output and runtimeClasspath. No Android assets or root project directory is a packaging input.

The workspace still lists `app/src/main/assets/service-account.json`. Its contents and validity were not examined. This inspection concerns the Windows image and nested archives. Runtime binaries and the jlink modules image come from the packaging JDK. Path and text-marker checks cannot certify arbitrary binary content.

**Artifact inspection — PASS.** The read-only scanner traversed 192 files, 48 archives and 10,147 archive entries. It found one Skiko DLL and flagged zero paths or credential markers. Windows PowerShell initially blocked direct script execution. The successful run used a process-local RemoteSigned policy, an explicit image path and the .NET compression assembly. No system execution policy was changed.

**Android launch — NOT RUN.** Android Studio returned “No running devices found.” The debug APK and 46 unit tests passed. Follow the offline emulator procedure below.

**Clean Windows VM — NOT RUN.** No clean test VM was available in this session. The no-Java VM procedure below is a separate acceptance gate.

**Packaged Windows host launch — PASS.** With JAVA_HOME and JDK_HOME cleared and PATH limited to Windows System32, the launcher started a child GravityGame process with the “Gravity Game” window. The child loaded `runtime\bin\server\jvm.dll` from the generated image. Closing that window normally returned exit code 0. The first probe timed out because it watched only the parent process. Visual label and resize checks remain part of the manual clean-VM procedure.

## Repeat the build and smoke checks

From the repository root in PowerShell, select the supported local packaging JDK. The path below uses the Oracle JDK provisioned by this project's daemon criteria on the development machine. On a different workstation set JAVA_HOME to its full x64 JDK path.

```powershell
$env:JAVA_HOME = Join-Path $env:USERPROFILE '.gradle\jdks\oracle_corporation-23-amd64-windows.2'
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest
.\gradlew.bat :shared:desktopTest :shared:testAndroidHostTest
.\gradlew.bat :desktopApp:createDistributable
powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File .\docs\desktop\Inspect-DesktopImage.ps1
```

**Windows image:** `C:\Projects\GravityGame\desktopApp\build\compose\binaries\main\app\GravityGame\`  
**Launcher:** `C:\Projects\GravityGame\desktopApp\build\compose\binaries\main\app\GravityGame\GravityGame.exe`

For the clean-VM gate, copy the **whole image directory** to a standard-user Windows x64 VM without Java installed, e.g. `C:\Games\Gravity Game\`. Disconnect networking. Check `where.exe java` returns no matches and JAVA_HOME is empty. Run `& 'C:\Games\Gravity Game\GravityGame.exe'`. Check the title, FREE and SCORED labels and parsed SCORED value, resize the window, and close it normally. In a second same-user PowerShell, while the window is open, run `(Get-Process GravityGame).Modules | Where-Object ModuleName -eq 'jvm.dll' | Select-Object FileName`. Expect the path under that copied image's runtime directory. After closing, verify the launched process exited. Building the project requires a JDK; players receive the bundled runtime.

For the Android launch gate, start a disposable API 29+ Android emulator with no player account and networking disabled before launch. From the project root run the following, substituting the emulator serial shown by the first command. Keep it offline for this smoke check.

```powershell
$adb = Join-Path $env:LOCALAPPDATA 'Android\Sdk\platform-tools\adb.exe'
& $adb devices
& $adb -s emulator-5554 install -r app/build/outputs/apk/debug/app-debug.apk
& $adb -s emulator-5554 shell am start -W -n com.marks2games.gravitygame/.MainActivity
```

Verify the existing landscape startup screen renders, the app responds to input and logcat shows no fatal startup error. Use a disposable device to avoid signing conflicts or touching an existing player's installation.

## Next review

Complete any open Phase 1 acceptance checks and review the vendor compatibility gap and artifact inspection before marking the bridge release-ready. The next **separate** implementation task after approval is the first offline battle slice, extracting map topology and deterministic engine fixtures while Android remains the behavioral reference.

## Phase 1B — Android battle regression baseline

The baseline is revision `22ca43df7aa0386607ea947c1aa02ce97e61e49d`. Added 11 fast Android regression cases and an opt-in seeded simulation case that runs the production map, engine, combat and planner without Firebase. Final wrapper validation passed 57 Android tests and skipped the opt-in case. Both shared targets passed three tests. The desktop image task and archive inspection passed. The extended batch completed 100 battles with zero invariant violations. The Phase 1 manual device and clean-VM checks above still apply.

Files added are `app/src/test/java/com/marks2games/gravitygame/battle_game/domain/BattleRulesRegressionTest.kt`, `app/src/test/java/com/marks2games/gravitygame/battle_game/domain/HeadlessBattleTest.kt`, `docs/testing/BATTLE_TESTING_STRATEGY.md` and `docs/testing/BATTLE_TEST_BASELINE.md`. This progress document and `app/build.gradle.kts` were updated. The build change forwards scenario count, seed and CSV path to the test process and enables AGP unit coverage on demand. No production Kotlin or gameplay was changed.

Review the reproduced simultaneous-Warper asymmetry and the open engine migration gates before approving Phase 2A. [Testing strategy](../testing/BATTLE_TESTING_STRATEGY.md) · [Baseline and results](../testing/BATTLE_TEST_BASELINE.md)

## Phase 1C — Critical battle regression coverage

Added independent combat and mirrored-perspective fixtures, deterministic starting-fleet redistribution tests, scored ship-ID and settlement checks, and virtual-time timer and coordinator tests. The expanded simulation remains opt-in. The production change is limited to a defaulted Random argument for opening deployment. Phase 1B's historical results and the Phase 1 manual acceptance checks remain recorded above.

The mirrored Warper result and local capacity overflow are reproduced and prioritized for review. The phase report lists execution results, coverage comparisons and the complete file inventory. [Phase 1C report](../testing/BATTLE_PHASE_1C_REPORT.md) · [Defect register](../testing/BATTLE_DEFECT_REGISTER.md)

## Integration of approved master battle corrections

Feature parent `ea600c5` and incoming master `b4f2b14` share the earlier Phase 1B/1C fixtures. The existing merge was started with `--no-ff --no-commit`. During validation HEAD advanced externally to merge commit `e6538f5` with these two parents. The final validation notes were staged separately.

| Overlap | Integration decision |
|---|---|
| app/build.gradle.kts | Retain the feature branch's shared dependency, inherited Compose compiler plugin and optional signing properties. Use the corrected simulation properties, separate exact/type-count outputs and opt-in coverage. The app has one coroutines-test dependency and the catalog has one matching entry. |
| BattleEngine.kt | Keep the seeded randomness seam and the approved mutual-elimination draw. Use master's atomic submission, capacity validation, immutable base budgets, undo and exact deployment reconstruction. Remove the duplicate Random import introduced by the automatic merge. |
| BattleRulesRegressionTest.kt, CombatOracleTest.kt | Keep the corrected mutual-destruction expectations and independent volley, perspective and damage-lifetime oracles. Historical observations remain in the Phase 1 reports. |
| FleetIdentityRegressionTest.kt, CoordinatorTerminalRegressionTest.kt | Keep the corrected budget and ordered-identity assertions, rejected-command checks, opening retry and terminal exchange tests. |
| HeadlessBattleTest.kt, ExpandedBattleSimulationTest.kt | Keep both seed schedules, the expanded watchdog, exact and comparison adapters, casualty counts and ID-substitution reporting. |

The incoming merge had also staged 818 generated files under `desktopApp/build/` and `shared/build/`, including the packaged runtime and compiler caches. Both paths are ignored by the desktop branch. They were removed from the merge index while preserving local artifacts and the module sources.

Other incoming Android files include BattleGameRepository.kt, MovementRecord.kt, CalculateBattle.kt, ToSimplifiedMove.kt, AiMovement.kt, BattleTurnCoordinator.kt, ArmyDialog.kt, BattleMapScreen.kt, BattleViewModel.kt, LocationInfoDialog.kt and values/strings.xml. BattleCommandRegressionTest.kt supplies the new command fixtures and BattleTurnCoordinatorTest.kt adapts the existing mock. The shared GameType enum and parser remain in commonMain. The Android app and desktop launcher consume the same declaration. Root module configuration, desktop packaging and the original Phase 1 reports remain available.

The opening fleet may exceed its base's normal capacity before the first turn is submitted. The coordinator tries redistribution at submission, including timer submission. Failure preserves the editable deployment. Both original base IDs enforce a loss budget of six on both sides. BattleCommandRegressionTest exercises those rules from both player roles. CoordinatorTerminalRegressionTest covers rejection and a successful retry.

### Integration validation

Android debug assembly succeeded. The full Android suite reported 92 tests, with 90 passed, zero failed and two opt-in batches skipped. Both shared targets passed all three tests each. The Windows distributable built successfully. Inspect-DesktopImage.ps1 passed with 192 files, 48 archives, 10,147 archive entries, one Skiko DLL and zero flagged paths or credential markers. The inspection used the documented process-scoped RemoteSigned invocation.

Each opt-in simulation ran separately and passed. Each CSV was compared by seed with its corrected master reference, including fleet IDs, ordered final board, result, moves, turns, casualties and violation fields. All 2,200 rows matched after excluding elapsed milliseconds.

| Seeds and adapter | P1 wins | P2 wins | Draws | Turn limit | P1/P2 casualties | Actions | ID substitutions |
|---|---:|---:|---:|---:|---:|---:|---:|
| 1000–1099, type/count | 16 | 7 | 77 | 0 | 188/188 | 1500 | 0 |
| 1000–1099, exact IDs | 16 | 7 | 77 | 0 | 188/188 | 1500 | 0 |
| 1000–1999, type/count | 305 | 284 | 385 | 26 | 2016/1980 | 19978 | 1282 |
| 1000–1999, exact IDs | 306 | 284 | 385 | 25 | 2016/1982 | 19961 | 0 |

All batches reported zero invalid deployments, invariant failures and watchdog timeouts. The 1,282 substitutions reproduce the historical adapter's type/count behavior. The exact adapter preserved every selected ID.

Git comparison of the resolved app/src tree against master showed one path difference, the Android copy of GameType relocated to commonMain. The resolved module sources and root build configuration matched the feature parent. The merge also incorporates master's removal of the empty LegacyBattleHistory.kt placeholder and the five files in docs/testing. A trailing space was removed from each of BATTLE_TESTING_STRATEGY.md and BATTLE_PHASE_1C_REPORT.md during the whitespace check. Historical results and prose were retained.

Mixed-version online play remains a rollout risk because existing rooms carry no battle rules version. Validation covered the Android engine, shared model targets and packaged desktop image. Live two-client settlement, a new packaged-launcher playthrough and desktop battle gameplay were outside this integration. The [master corrections report](../testing/BATTLE_CORRECTIONS_REPORT.md) records the release considerations.

## Phase 2A — shared model migration accepted

Android and desktop now use the same portable battle enums, ships, Tiny topology, fleet and battle state, and deployment models. Android debug assembly and 94 unit tests passed, with two opt-in skips in the normal suite. Both shared targets passed 18 tests each. The 100-case and expanded exact-ID runs passed separately, with every expanded seed matching the 2A.0 archive. The Windows artifact inspection and bundled JVM launch/close passed. [Phase 2A acceptance report](STEAM_PHASE_2A_REPORT.md)

## Phase 2B — shared battle engine migration accepted

Android and desktop now use the same BattleEngine. Android supplies AI and Hilt bindings, and the Windows demo runs one fixed offline Tiny encounter. Debug assembly passed, with 86 Android unit passes and two opt-in skips. Both shared targets passed 40 cases each, and 45 focused Android regressions passed. The two exact-ID batches passed separately. All 1,000 expanded seeds matched every deterministic field in the 2A.0 archive, with zero violations or ID substitutions.

Windows packaging and inspection passed. The scripted battle rendered a P1 loss with ordered P2 survivors `[-30, -10]`. The window loaded the bundled JVM and both the window process and launcher exited normally with code 0. Android device checks, clean Windows VM, live online exchange and minified release were NOT RUN. [Phase 2B acceptance report](STEAM_PHASE_2B_REPORT.md)
