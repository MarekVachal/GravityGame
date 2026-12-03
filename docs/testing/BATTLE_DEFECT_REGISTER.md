# Battle defect register

These findings describe the Android reference implementation and risks for a desktop port. The production change in Phase 1C only allows a seeded Random for starting redistribution. Tests prefixed with `observed` assert the reproduced behavior. A changed observation fails visibly and should be reviewed alongside the corresponding fix.

| ID | Classification and severity | Source and reproduction | Observed and expected behavior | Platform and settlement impact | Proposed correction and owner decision |
|---|---|---|---|---|---|
| B-01 | Confirmed perspective defect, high | `CalculateBattle.kt` and `BattleEngine.kt`, CombatOracleTest.observedMutualWarperDestructionAwardsLocalSideOnEitherClient | Neutral Warpers both die with 1 firepower left. Early empty-target lookup returns local victory before both budgets are evaluated. Equivalent clients should agree on the physical victor and ownership. | Android peers can claim different node owners. A desktop peer would inherit the divergence. Future movement and a captured base can depend on that owner. Casualties are symmetric in the fixture, but subsequent scored outcomes can diverge. | Resolve exhausted fleets and simultaneous budgets consistently after the volley. Confirm the node ownership and draw rule locally before changing combat. The separately approved battle-level mutual-fleet draw is already implemented. |
| B-02 | Confirmed capacity defect, high | `BattleEngine.distributeStartingFleet`, FleetIdentityRegressionTest.observedRedistributionUsesRemoteOccupancyAndOverfillsLocalDestination | A destination with 4 friendly ships and no opponent becomes a stack of 11. Empty friendly destinations with 6 opposing units are excluded. Capacity 6 is checked against the wrong fleet. | Illegal opening formations are possible on Android and would carry into desktop. A peer can receive the overflow in setup or first-turn data. Scored ships risk fighting in illegal stacks. | Enforce local projected occupancy during redistribution. Decide what should happen when no legal destination exists and whether opposing occupancy should impose a separate rule. |
| B-03 | Suspected defect, medium | `BattleEngine.undoLastMove`, FleetIdentityRegressionTest.stablePersistentOrderSurvivesUndoAndWireReconstruction | Fleets, IDs, movement flags, ownership and record are restored. The destination keeps the new loss budget. | Both clients can retain an unintended combat threshold. The threshold is serialized and can alter later casualties and settlement. | Capture and restore the old budget if undo is meant to revert the whole command. Gameplay-owner decision required. |
| B-04 | Architectural risk, high | `BattleEngine.moveFleet`, `BattleViewModel.attack`, FleetIdentityRegressionTest.rawMoveRequiresValidIndicesAndCallerValidation plus coordinator terminal tests | Raw invalid indices throw. Direct calls can move an ordinary ship off-edge, while the selection layer blocks it. The coordinator gates turns by phase and session. | New desktop or network entry points may bypass validation. Unauthorized deployments can alter results and scored losses. | Centralize validation at the command boundary before adding callers. Decide and document the intended treatment of malformed remote moves. |
| B-05 | Test harness limitation, high for scored parity | `HeadlessBattleTest.kt`, compare FleetIdentityRegressionTest and CoordinatorTerminalRegressionTest.scoredSettlementUsesExactDestroyedPersistentId | AI decides per ID, but the harness applies local moves by type and count. Choosing an equivalent ship may substitute another persistent ID. Production scored selection is insertion-ordered and settlement keys off actual surviving IDs. | Aggregate simulation results support rule checking. They cannot establish ID-level parity on Android or desktop or prove scored settlement for the selected AI deployment. | Add an exact-ID replay path for test fixtures and verify both directions over the real wire adapter. Confirm whether user-facing SCORED movement should choose a specific ID or retain first-in-list behavior. |
| B-06 | Ambiguous gameplay rule, medium | `CalculateBattle.kt`, CombatOracleTest | Per-target damage carries during an encounter. Only surviving ship identity is persisted. Loss budgets are compared after a volley, so a budget of one can allow excess casualties from that volley. | Both clients need identical treatment. Different assumptions change retreat and casualty counts and can affect fleet settlement. | Approve whether damage persists beyond an encounter and whether budgets are thresholds or hard caps before changing behavior. |

## Phase 1D priorities

1. B-01 perspective consistency. Lock peer-equivalent node ownership and overall results with independent oracles.
2. B-02 capacity. Check projected local counts, test valid layouts for both roles and define exhaustion behavior.
3. B-03 undo contract. Restore the budget if the owner confirms the command is fully reversible.
4. B-04 command validation and B-05 exact-ID replay. Protect online and scored parity before switching Android to migrated code.

## Owner decisions

- Mutual destruction at one node, including whether prior ownership is retained. The final match already draws when both fleets are gone and neither base is captured.
- Starting layout when every valid neighbor is full and whether opposing occupancy independently constrains deployment.
- Destination loss budget on undo, hard caps versus post-volley loss thresholds, and per-encounter damage persistence.
- Type-count versus explicit persistent-ID selection and the reject/recovery policy for malformed peer commands.

Run observed fixtures explicitly with `--tests "*CombatOracleTest.observed*" --tests "*FleetIdentityRegressionTest.observed*" --tests "*FleetIdentityRegressionTest.stablePersistentOrderSurvivesUndoAndWireReconstruction" --tests "*FleetIdentityRegressionTest.rawMoveRequiresValidIndicesAndCallerValidation"` on `:app:testDebugUnitTest`. These passing reproductions characterize observations while the intended outcomes are under review.

## Android master dispositions

| Finding | Approved behavior and regression evidence |
|---|---|
| B-01 | Both volleys spend their committed firepower before elimination or retreat is decided. A draw retains the location owner. CombatOracleTest covers perspective, spillover and simultaneous thresholds. Both destroyed fleets draw the match when neither base was captured. |
| B-02 | The full opening fleet starts together. Manual placements survive. At turn submission only excess ships move to connected nodes with friendly capacity. Impossible placement rejects the entire attempt. BattleCommandRegressionTest and CoordinatorTerminalRegressionTest cover both roles, recovery and wire replay. |
| B-03 | Undo restores the previous destination threshold along with both ordered fleets and the record. A subsequent independent threshold edit survives. |
| B-03a | Both original map bases use 6 for both sides, the highest selectable Android threshold. The two selectors and command boundary enforce it. Ownership changes do not move the restriction. |
| B-04 | The coordinator gates planning by active session, role and READY phase. The engine validates a complete movement or deployment before publication. A malformed exchange halts the local battle. Peer-coordinated abort, turn identification and dispute-free settlement need protocol review. |
| B-05 | Ordered type-and-count selection remains the Android input. Ordered IDs identify wire participants and casualties. Exact-ID replay uses the production deployment validator. Mocked settlement verifies destroyed IDs. |
| B-06 | Encounter damage, targeting, modifiers and complete-volley loss thresholds retain their existing semantics. CombatOracleTest includes a second encounter after a damaged survivor wins. |

The observations above this section are historical reproduction evidence. Current tests assert the approved outcomes.
