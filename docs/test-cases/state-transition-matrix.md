# Section D — State-Based Testing & Transition Matrix

**Owner:** Part 3 (`part3/gui-state-ui`)  
**Implementation:** `src/main/java/banking/AccountLifecycleManager.java`  
**Automated Test Suite:** `src/test/java/banking/StateTransitionTest.java`  
**Defects Resolved:** `DEF-01`, `DEF-02`, `DEF-06` (see `docs/defect-log.md`)

---

## 1. Account Lifecycle State Diagram

```mermaid
stateDiagram-v2
    [*] --> Unverified : Register (valid onboarding data)
    Unverified --> Verified : AdminVerify (KYC verified)
    Unverified --> Closed : AdminReject (invalid docs / timeout)
    Verified --> Suspended : Violation (suspicious activity / fraud)
    Verified --> Closed : AdminClose (client request / compliance)
    Suspended --> Verified : Appeal (appeal submitted & fee paid)
    Suspended --> Closed : AdminClose (unresolved violation / ban)
    Closed --> [*]
```

---

## 2. Complete State Transition Matrix (4 States × All Triggers)

| Current State | `Register` | `AdminVerify` | `AdminReject` | `Violation` | `Appeal` | `AdminClose` |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: |
| **`[Initial]`** | **`Unverified`** (valid) / Error (invalid) | N/A | N/A | N/A | N/A | N/A |
| **`Unverified`** | Blocked (`Unverified`) | **`Verified`** | **`Closed`** | Blocked (`Unverified`) | Blocked (`Unverified`) | Blocked (`Unverified`) |
| **`Verified`** | Blocked (`Verified`) | Blocked (`Verified`) | Blocked (`Verified`) | **`Suspended`** | Blocked (`Verified`) | **`Closed`** |
| **`Suspended`** | Blocked (`Suspended`) | Blocked (`Suspended`) | Blocked (`Suspended`) | Blocked (`Suspended`) | **`Verified`** | **`Closed`** |
| **`Closed`** *(Terminal)* | Blocked (`Closed`) | Blocked (`Closed`) | Blocked (`Closed`) | Blocked (`Closed`) | Blocked (`Closed`) | Blocked (`Closed`) |

---

## 3. State Transition Test Cases (`ST01`–`ST25`)

| Test ID | Initial State | Trigger / Input | Guard / Precondition | Expected Outcome | Expected End State | Automated In |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `ST01` | `[Initial]` | `Register` (`ACC-2001`, `0.0`) | Valid onboarding data | Account created | `Unverified` | `StateTransitionTest` |
| `ST02` | `[Initial]` | `Register` (`ACC-2002`, `0.0`) | Invalid onboarding data | Throws `IllegalArgumentException` | N/A | `StateTransitionTest` |
| `ST03` | `[Initial]` | `Register` (`USR-2002`, `0.0`) | Bad account format | Throws `IllegalArgumentException` | N/A | `StateTransitionTest` |
| `ST04` | `[Initial]` | `Register` (`ACC-2003`, `-10.0`) | Negative opening balance | Throws `IllegalArgumentException` | N/A | `StateTransitionTest` |
| `ST05` | `Unverified` | `AdminVerify` | KYC verified | Returns `true` | `Verified` | `StateTransitionTest` |
| `ST06` | `Unverified` | `AdminReject` | Invalid docs / timeout | Returns `true` | `Closed` | `StateTransitionTest` |
| `ST07` | `Verified` | `Violation` | Suspicious activity / fraud | Returns `true` | `Suspended` | `StateTransitionTest` |
| `ST08` | `Verified` | `AdminClose` | Client request / compliance | Returns `true` | `Closed` | `StateTransitionTest` |
| `ST09` | `Suspended` | `Appeal` | Appeal approved & fee paid | Returns `true` | `Verified` | `StateTransitionTest` |
| `ST10` | `Suspended` | `AdminClose` | Unresolved violation / ban | Returns `true` | `Closed` | `StateTransitionTest` |
| `ST11` | `Unverified` | `Violation` | Illegal transition | Returns `false` | `Unverified` | `StateTransitionTest` |
| `ST12` | `Unverified` | `Appeal` | Illegal transition | Returns `false` | `Unverified` | `StateTransitionTest` |
| `ST13` | `Unverified` | `AdminClose` | Illegal transition (must use `AdminReject`) | Returns `false` | `Unverified` | `StateTransitionTest` |
| `ST14` | `Verified` | `AdminVerify` | Illegal transition | Returns `false` | `Verified` | `StateTransitionTest` |
| `ST15` | `Verified` | `AdminReject` | Illegal transition | Returns `false` | `Verified` | `StateTransitionTest` |
| `ST16` | `Verified` | `Appeal` | Illegal transition | Returns `false` | `Verified` | `StateTransitionTest` |
| `ST17` | `Suspended` | `AdminVerify` | Illegal transition | Returns `false` | `Suspended` | `StateTransitionTest` |
| `ST18` | `Suspended` | `AdminReject` | Illegal transition | Returns `false` | `Suspended` | `StateTransitionTest` |
| `ST19` | `Suspended` | `Violation` | Illegal transition | Returns `false` | `Suspended` | `StateTransitionTest` |
| `ST20` | `Closed` | `AdminVerify` | Terminal state | Returns `false` | `Closed` | `StateTransitionTest` |
| `ST21` | `Closed` | `AdminReject` | Terminal state | Returns `false` | `Closed` | `StateTransitionTest` |
| `ST22` | `Closed` | `Violation` | Terminal state | Returns `false` | `Closed` | `StateTransitionTest` |
| `ST23` | `Closed` | `Appeal` | Terminal state | Returns `false` | `Closed` | `StateTransitionTest` |
| `ST24` | `Closed` | `AdminClose` | Terminal state | Returns `false` | `Closed` | `StateTransitionTest` |
| `ST25` | `Verified` | `UnknownTrigger` | Invalid trigger string | Returns `false` | `Verified` | `StateTransitionTest` |

---

## 4. State-Dependent Feature Access Matrix (16 Combinations)

| Account State | Deposit (`FA*`) | Withdraw (`FA*`) | Transfer (`FA*`) | View Statement (`FA*`) |
| :--- | :---: | :---: | :---: | :---: |
| **`Unverified`** | Blocked (`false`) | Blocked (`false`) | Blocked (`false`) | Blocked (`false`) |
| **`Verified`** | Allowed (`true`) | Allowed (`true`) | Allowed (`true`) | Allowed (`true`) |
| **`Suspended`** | Blocked (`false`) | Blocked (`false`) | Blocked (`false`) | Allowed (`true` — read-only) |
| **`Closed`** | Blocked (`false`) | Blocked (`false`) | Blocked (`false`) | Allowed (`true` — read-only) |

> **Note:** In `AccountLifecycleManager`, `Suspended` enforces strict view-only policy (`DEF-02`), while on the Client Dashboard UI (`dashboard.html`) `Withdraw` and `Transfer` are disabled for `Suspended` accounts and `Deposit`/`Withdraw`/`Transfer` are all disabled for `Closed` and `Unverified` accounts, matching the GUI specification.

---

## 5. Multi-Step Lifecycle Path Scenarios (`LS01`–`LS03`)

| Scenario ID | Transition & Operation Sequence | Verified Assertions |
| :--- | :--- | :--- |
| **`LS01`** | `Register` → `Deposit(blocked)` → `AdminVerify` → `Deposit($500)` → `Violation` → `Withdraw(blocked)` → `ViewStatement(allowed)` → `Appeal` → `Withdraw($100)` → `AdminClose` → `Deposit(blocked)` → `AdminVerify(blocked)` | Full happy + suspension + recovery + terminal closure lifecycle; final balance `$400.00`, final status `Closed`. |
| **`LS02`** | `Register` → `AdminReject` → Attempt all 5 admin triggers | Rejected onboarding enters terminal `Closed`; all subsequent triggers return `false`. |
| **`LS03`** | `Register` → `AdminVerify` → `Violation` → `AdminClose` → `Appeal(blocked)` | Unresolved violation transitions `Suspended → Closed`; appeal after close is rejected. |
