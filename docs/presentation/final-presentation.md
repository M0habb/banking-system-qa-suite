# Banking System Software Testing — Final Presentation

**Course:** CSE341 / CSE338 / CSE225 — Fall 2026  
**Repository:** `banking-system-qa-suite`  
**Tech Stack:** Java 17+, Maven, JUnit 5, Mockito, JaCoCo 0.8.16, Selenium WebDriver 4, Embedded `HttpServer`, HTML5/CSS3/Vanilla JS

---

## Slide 1 — Executive Summary & Final Metrics

| Quality Metric | Result |
| :--- | :---: |
| **Total Automated Tests** | **219 tests** (`0` failures, `0` errors, `0` skipped) |
| **Core Baseline Code Coverage (JaCoCo)** | **100%** instructions, branches, lines & methods (`Account`, `AccountService`, `TransactionProcessor`, `CreditScoreService`) |
| **Mutation Score (Core M1–M6 & Full M1–M8)** | **100.0%** (6/6 core killed; 7/7 non-equivalent killed, 1 equivalent) |
| **State Transition & Feature Access Matrix** | **7/7** valid transitions + **15** illegal guards + **16/16** state×operation checks |
| **Automated UI Tests (Headless Chrome)** | **17/17** E2E UI tests passing + **6** visual screenshots captured |
| **Starter & UI Defects Caught & Resolved** | **6** starter-code defects (`DEF-01`–`DEF-06`) + **4** UI/integration defects (`UI-BUG-01`–`UI-BUG-04`) |

---

## Slide 2 — Architecture & 3-Part Team Division

```mermaid
flowchart LR
    P0["Phase 0: Shared Kickoff\nMaven + Split Starter Classes + API Contract"]
    P1["Part 1 (Core QA & Analysis)\nBlack-Box, White-Box, JaCoCo, Mutation"]
    P2["Part 2 (TDD & Integration)\nCreditScoreService TDD, Mockito/E2E, BankingServer"]
    P3["Part 3 (GUI, State & UI QA)\n3-Page Web UI, State Machine, Selenium"]
    PM["Final Sync & Submission\n219 Tests Passing + Merged Coverage + Docs"]

    P0 --> P1
    P0 --> P2
    P0 --> P3
    P1 --> PM
    P2 --> PM
    P3 --> PM
```

---

## Slide 3 — Part 1: Black-Box Testing (EP & BVA)

- **Suite:** `BlackBoxTest.java` (**52 tests**, `BB01`–`BB52`) | **Doc:** `docs/test-cases/black-box-ep-bva.md`
- **Covered Partitions & Boundaries:**
  - `Account.deposit()`: `-100.00`, `-0.01`, `0.00`, `0.01`, `500.00`, `Closed`, `Unverified` (`DEF-01`), `Suspended` (`DEF-02`).
  - `Account.withdraw()`: negative, zero, `< balance`, `== balance`, `balance + 0.01`, `Suspended`, `Closed`, `Unverified`.
  - `Account.transfer()` & `ClientController.handleTransfer()`: `0.00`, `0.01`, `500.00`, `500.01`, `1000.00`, `1000.01`, `> balance`, `null` target, `Closed` target, exact error string formatting (`DEF-03`).
  - Login field rules: Client ID (`^ACC-\d{4}$`), Password (`4..8` alphanumeric), Role (`Client` / `Administrator`).

---

## Slide 4 — Part 1: White-Box Testing, CFGs & JaCoCo Coverage

- **Suite:** `WhiteBoxTest.java` (**36 tests**) | **Doc:** `docs/test-cases/white-box-cfg.md`
- **Control Flow Graphs & Cyclomatic Complexity:**
  - `Account.deposit()` — $V(G) = 3$ (`docs/test-cases/diagrams/cfg-deposit.svg`)
  - `Account.withdraw()` — $V(G) = 5$ (`docs/test-cases/diagrams/cfg-withdraw.svg`)
  - `TransactionProcessor.validateTransactionMetrics()` — $V(G) = 7$ (`docs/test-cases/diagrams/cfg-validate-transaction-metrics.svg`)
  - `AccountService.findAccount()` — loop coverage (0 iterations, 1st match, later match, no match)
- **JaCoCo Results:** **100% branch coverage** across `Account`, `AccountService`, `ClientController`, `TransactionProcessor`, and `CreditScoreService`.

---

## Slide 5 — Part 1: Mutation Testing (Tasks 1–4)

- **Suites:** `MutationOriginalTest.java` (10 tests) & `MutationRunnerTest.java` | **Doc:** `docs/test-cases/mutation-testing-report.md`
- **Mutants Evaluated:**
  - `M1`: `amount <= 0` → `amount < 0` in `deposit()` — **KILLED** (`deposit(0.0)`)
  - `M2`: Removed `Closed` check in `deposit()` — **KILLED** (`Closed` deposit)
  - `M3`: `balance += amount` → `balance -= amount` — **KILLED** (balance assertion)
  - `M4`: `amount > balance` → `amount >= balance` in `withdraw()` — **KILLED** (`withdraw(balance)`)
  - `M5`: Removed `Suspended` check in `withdraw()` — **KILLED** (`Suspended` withdraw)
  - `M6`: `balance -= amount` → `balance += amount` — **KILLED** (balance assertion)
  - `M7` (bonus boundary): **KILLED** | `M8` (bonus equivalent): **EQUIVALENT**
- **Mutation Score:**
  $$\text{Mutation Score} = \frac{100 \times 6}{6 - 0} = 100.0\% \quad \left(\text{Full 8: } \frac{100 \times 7}{8 - 1} = 100.0\%\right)$$

---

## Slide 6 — Part 2: Strict TDD — Client Credit Score Check

- **Implementation:** `CreditScoreService.java` | **Suite:** `CreditScoreTddTest.java` | **Doc:** `docs/test-cases/tdd-credit-score.md`
- **Verified Red → Green → Refactor Git History:**
  1. `tdd(red)`: Stub + failing test plan covering range (`300..850`), `$500.00` high-value threshold, and `600` score cutoff.
  2. `tdd(green)`: Implemented range validation (`IllegalArgumentException`) and high-value approval rules.
  3. `tdd(refactor)`: Extracted constants, wired `CreditScoreService` into `ClientController` & `BankingServer`, achieved **100% coverage**.
- **Exact Spec Messages Verified:**
  - `'Invalid credit score. Score must be between 300 and 850.'`
  - `'Transaction denied: Credit score below 600 threshold for high-value requests.'`

---

## Slide 7 — Part 2: Integration Testing & Embedded `BankingServer`

- **Suites:**
  - `ClientControllerMockitoIntegrationTest.java` — Mockito verification of controller → service interactions & exact messages.
  - `BankingServiceIntegrationTest.java` — Real multi-component workflows (`ClientController` + `AccountService` + `Account` + `CreditScoreService`), cumulative `$1,000.00/day` transfer limit (`DEF-04`), and `$1,000.00` message formatting (`DEF-03`).
  - `BankingServerIntegrationTest.java` — Full HTTP/JSON E2E tests over all 8 REST endpoints in `docs/api-contract.md`.
- **Doc:** `docs/test-cases/integration-testing.md`

---

## Slide 8 — Part 3: State-Based Lifecycle Testing

- **Implementation:** `AccountLifecycleManager.java` | **Suite:** `StateTransitionTest.java` (**34 tests**) | **Doc:** `docs/test-cases/state-transition-matrix.md`
- **Resolved Defects:** `DEF-01` (`Unverified` guard), `DEF-02` (`Suspended` policy), `DEF-06` (exact triggers + terminal `Closed` enforcement).
- **Coverage:**
  - All 7 valid transitions (`Register`, `AdminVerify`, `AdminReject`, `Violation`, `AdminClose`, `Appeal`).
  - All 15 illegal transitions blocked without state mutation (terminal `Closed` rejects every trigger).
  - All 16 state × feature combinations (`Deposit`, `Withdraw`, `Transfer`, `View Statement`) verified.
  - 3 end-to-end multi-step lifecycle scenarios (`LS01`–`LS03`).

---

## Slide 9 — Part 3: 3-Page Web GUI & Selenium UI Automation

- **Web App (`src/main/resources/web/`):** `login.html`, `dashboard.html`, `admin.html`, `css/styles.css`, `js/{login,dashboard,admin}.js`
- **Selenium Suite:** `SeleniumUITest.java` (**17 tests**, Headless Chrome against live `BankingServer`)
  - Login: all 6 exact validation errors + Client/Admin routing.
  - Dashboard: Green/Orange/Red status badges, state-dependent button disabling, inline numeric validation, live deposit DOM update.
  - Admin Console: live `Suspend` transition → Audit Log entry → immediate client dashboard lockout; illegal action buttons disabled.
- **Docs & Evidence:** `docs/test-cases/ui-manual-checklist.md`, `docs/ui-bug-list.md`, and 6 screenshots in `docs/screenshots/`.

---

## Slide 10 — Defects Caught & Submission Checklist

- **Starter-Code Defects Logged (`docs/defect-log.md`):** `DEF-01` through `DEF-06` (all resolved cleanly while preserving `AccountMutantBase` for Part 1 mutation testing).
- **UI & Integration Defects Logged (`docs/ui-bug-list.md`):** `UI-BUG-01` through `UI-BUG-04` (all resolved with screenshot evidence).
- **All 6 Required Submission Artifacts Included:**
  1. Structured Test Case Documents (`docs/test-cases/*.md`)
  2. Merged JaCoCo Code Coverage Report (`docs/coverage-report/`)
  3. UI Bug List with Screenshots (`docs/ui-bug-list.md` + `docs/screenshots/`)
  4. TDD Summary (`docs/test-cases/tdd-credit-score.md`)
  5. Final Presentation (`docs/presentation/final-presentation.md`)
  6. Setup & Run Guide (`README.md`)
