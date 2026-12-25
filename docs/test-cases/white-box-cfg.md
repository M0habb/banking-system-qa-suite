# Section B — White-Box Testing, Control Flow Graphs & Code Coverage

**Target Classes:** `Account`, `AccountService`, `ClientController`, `TransactionProcessor`  
**Automated Test Suite:** `src/test/java/banking/WhiteBoxTest.java`  
**Coverage Tool:** JaCoCo 0.8.16 (`docs/coverage-report/`)

---

## 1. Cyclomatic Complexity Summary

Using McCabe's Cyclomatic Complexity with short-circuit compound boolean predicates decomposed into atomic decision nodes ($V(G) = E - N + 2 = P_{\text{atomic}} + 1$):

| Class | Method | Nodes ($N$) | Edges ($E$) | Atomic Predicates ($P$) | Cyclomatic Complexity $V(G)$ | Basis Paths Required |
| :--- | :--- | :---: | :---: | :---: | :---: | :---: |
| `Account` | `deposit(double)` | 6 | 7 | 2 | **3** | 3 |
| `Account` | `withdraw(double)` | 8 | 11 | 4 | **5** | 5 |
| `Account` | `transfer(Account, double, double)` | 11 | 17 | 7 | **8** | 8 |
| `Account` | `updateStatus(String)` | 12 | 19 | 7 | **8** | 8 |
| `AccountService` | `findAccount(String)` | 6 | 7 | 2 | **3** | 3 |
| `TransactionProcessor` | `validateTransactionMetrics(...)` | 10 | 15 | 6 | **7** | 7 |

---

## 2. Control Flow Graphs (CFGs)

Exported vector diagrams for the presentation are stored in:
* `docs/test-cases/diagrams/cfg-deposit.svg`
* `docs/test-cases/diagrams/cfg-withdraw.svg`
* `docs/test-cases/diagrams/cfg-validate-transaction-metrics.svg`

### 2.1 `Account.deposit(double amount)` — $V(G) = 3$

![CFG for Account.deposit](diagrams/cfg-deposit.svg)

```mermaid
flowchart TD
    S(["Entry: deposit(amount)"]) --> D1{"N1: status.equals('Closed')?"}
    D1 -- "True" --> R1(["N4: return false"])
    D1 -- "False" --> D2{"N2: amount <= 0?"}
    D2 -- "True" --> R1
    D2 -- "False" --> A1["N3: balance += amount"]
    A1 --> R2(["N5: return true"])
```

* **Calculation:** $E = 7, N = 6 \Rightarrow V(G) = 7 - 6 + 2 = 3$ (equivalently $P = 2 \Rightarrow V(G) = 2 + 1 = 3$).
* **Basis Path Set:**
  * `P1`: `Entry → N1(T) → return false` (Closed account)
  * `P2`: `Entry → N1(F) → N2(T) → return false` (Non-positive amount `<= 0`)
  * `P3`: `Entry → N1(F) → N2(F) → N3 → return true` (Valid deposit)

---

### 2.2 `Account.withdraw(double amount)` — $V(G) = 5$

![CFG for Account.withdraw](diagrams/cfg-withdraw.svg)

```mermaid
flowchart TD
    S(["Entry: withdraw(amount)"]) --> D1{"N1: status.equals('Closed')?"}
    D1 -- "True" --> RF(["N6: return false"])
    D1 -- "False" --> D2{"N2: status.equals('Suspended')?"}
    D2 -- "True" --> RF
    D2 -- "False" --> D3{"N3: amount <= 0?"}
    D3 -- "True" --> RF
    D3 -- "False" --> D4{"N4: amount > balance?"}
    D4 -- "True" --> RF
    D4 -- "False" --> A1["N5: balance -= amount"]
    A1 --> RT(["N7: return true"])
```

* **Calculation:** $E = 11, N = 8 \Rightarrow V(G) = 11 - 8 + 2 = 5$ (equivalently $P = 4 \Rightarrow V(G) = 4 + 1 = 5$).
* **Basis Path Set:**
  * `P1`: `Entry → N1(T) → return false` (Closed account)
  * `P2`: `Entry → N1(F) → N2(T) → return false` (Suspended account)
  * `P3`: `Entry → N1(F) → N2(F) → N3(T) → return false` (Non-positive amount)
  * `P4`: `Entry → N1(F) → N2(F) → N3(F) → N4(T) → return false` (Overdraft: `amount > balance`)
  * `P5`: `Entry → N1(F) → N2(F) → N3(F) → N4(F) → N5 → return true` (Valid withdrawal)

---

### 2.3 `TransactionProcessor.validateTransactionMetrics(...)` — $V(G) = 7$

![CFG for TransactionProcessor.validateTransactionMetrics](diagrams/cfg-validate-transaction-metrics.svg)

```mermaid
flowchart TD
    S(["Entry: validateTransactionMetrics(amount, balance, status, creditScore)"]) --> D1{"N1: status.equals('Closed')?"}
    D1 -- "True" --> RF(["N8: return false"])
    D1 -- "False" --> D2{"N2: amount <= 0?"}
    D2 -- "True" --> RF
    D2 -- "False" --> D3{"N3: status.equals('Suspended')?"}
    D3 -- "True" --> D4{"N4: amount > 100.0?"}
    D4 -- "True" --> RF
    D4 -- "False" --> D5{"N5: creditScore < 600?"}
    D3 -- "False" --> D5
    D5 -- "True" --> D6{"N6: amount > 500.0?"}
    D6 -- "True" --> RF
    D6 -- "False" --> RT(["N7: return true"])
    D5 -- "False" --> RT
```

* **Calculation:** $E = 15, N = 10 \Rightarrow V(G) = 15 - 10 + 2 = 7$ (equivalently $P = 6 \Rightarrow V(G) = 6 + 1 = 7$).
* **Basis Path Set:**
  * `P1`: `N1(T) → false` (`status = "Closed"`)
  * `P2`: `N1(F) → N2(T) → false` (`status = "Verified"`, `amount = 0.0`)
  * `P3`: `N1(F) → N2(F) → N3(T) → N4(T) → false` (`status = "Suspended"`, `amount = 150.0`)
  * `P4`: `N1(F) → N2(F) → N3(T) → N4(F) → N5(F) → true` (`status = "Suspended"`, `amount = 100.0`, `creditScore = 700`)
  * `P5`: `N1(F) → N2(F) → N3(F) → N5(T) → N6(T) → false` (`status = "Verified"`, `creditScore = 550`, `amount = 600.0`)
  * `P6`: `N1(F) → N2(F) → N3(F) → N5(T) → N6(F) → true` (`status = "Verified"`, `creditScore = 550`, `amount = 500.0`)
  * `P7`: `N1(F) → N2(F) → N3(F) → N5(F) → true` (`status = "Verified"`, `creditScore = 600`, `amount = 600.0`)

> **Code Inspection Finding (`DEF-05`):** Notice that `balance` is accepted as a parameter in `validateTransactionMetrics()` but never referenced in any branch condition. This defect is logged in `docs/defect-log.md`.

---

## 3. White-Box Path & Branch Traceability Matrix (`WB01` – `WB36`)

| Test ID | Target Method | Path / Branch Covered | Inputs | Expected Result |
| :---: | :--- | :--- | :--- | :--- |
| `WB01` | `Account.deposit` | Path P1 (`Closed` = T) | `status="Closed", amt=50` | `false` |
| `WB02` | `Account.deposit` | Path P2 (`Closed` = F, `amount <= 0` = T) | `status="Verified", amt=0` | `false` |
| `WB03` | `Account.deposit` | Path P3 (`Closed` = F, `amount <= 0` = F) | `status="Verified", amt=100` | `true` |
| `WB04` | `Account.withdraw` | Path P1 (`Closed` = T) | `status="Closed", amt=50` | `false` |
| `WB05` | `Account.withdraw` | Path P2 (`Closed` = F, `Suspended` = T) | `status="Suspended", amt=50` | `false` |
| `WB06` | `Account.withdraw` | Path P3 (`amount <= 0` = T) | `status="Verified", amt=-10` | `false` |
| `WB07` | `Account.withdraw` | Path P4 (`amount > balance` = T) | `bal=100, amt=150` | `false` |
| `WB08` | `Account.withdraw` | Path P5 (all guards F → success) | `bal=100, amt=100` | `true` |
| `WB09` | `Account.transfer` | `source Closed` = T | `src="Closed"` | `false` |
| `WB10` | `Account.transfer` | `source Suspended` = T | `src="Suspended"` | `false` |
| `WB11` | `Account.transfer` | `amount <= 0` = T | `amt=0` | `false` |
| `WB12` | `Account.transfer` | `amount > transferLimit` = T | `amt=1200, limit=1000` | `false` |
| `WB13` | `Account.transfer` | `amount > balance` = T | `bal=200, amt=500` | `false` |
| `WB14` | `Account.transfer` | `targetAccount == null` = T | `target=null` | `false` |
| `WB15` | `Account.transfer` | `target Closed` = T | `target="Closed"` | `false` |
| `WB16` | `Account.transfer` | All guards F → transfer executes | `bal=500, amt=200` | `true` |
| `WB17` | `Account.updateStatus` | `Verify` guard T & F | `Unverified→Verified`; `Suspended→unchanged` | `Verified` / `Suspended` |
| `WB18` | `Account.updateStatus` | `Violation` guard T & F | `Verified→Suspended`; `Unverified→unchanged` | `Suspended` / `Unverified` |
| `WB19` | `Account.updateStatus` | `AdminAction` branch | `Verified→Closed` | `Closed` |
| `WB20` | `Account.updateStatus` | `Appeal` guard T & F | `Suspended→Verified`; `Closed→unchanged` | `Verified` / `Closed` |
| `WB21` | `Account.updateStatus` | `default` branch + `setStatus`/`getters` | `trigger="Unknown"` | Unchanged |
| `WB22` | `AccountService.findAccount` | Loop 0 iterations (empty list) | `[]`, find `"ACC-1001"` | `null` |
| `WB23` | `AccountService.findAccount` | Loop 1st-iteration match | `[1001, 1002]`, find `"ACC-1001"` | `ACC-1001` |
| `WB24` | `AccountService.findAccount` | Loop later-iteration match (if F → if T) | `[1001, 1002]`, find `"ACC-1002"` | `ACC-1002` |
| `WB25` | `AccountService.findAccount` | Loop full traversal, no match | `[1001, 1002]`, find `"ACC-9999"` | `null` |
| `WB26` | `AccountService.processDeposit` | `acc == null` (T & F) | Unknown & valid accounts | `false` / `true` |
| `WB27` | `AccountService.processWithdrawal` | `acc == null` (T & F) | Unknown & valid accounts | `false` / `true` |
| `WB28` | `ClientController.handleDeposit` | `success` T & F | Valid & invalid deposit | Success / Failure text |
| `WB29` | `ClientController.handleWithdrawal` | `success` T & F | Valid & invalid withdraw | Success / Failure text |
| `WB30` | `ClientController.handleTransfer` | `source==null`, `target==null`, `success` T & F | All 4 outcomes | Exact messages |
| `WB31` | `TransactionProcessor` | Path P1 (`Closed` = T) | `status="Closed", amt=100, cs=750` | `false` |
| `WB32` | `TransactionProcessor` | Path P2 (`amount <= 0` = T) | `status="Verified", amt=0, cs=750` | `false` |
| `WB33` | `TransactionProcessor` | Path P3 (`Suspended` = T && `amt > 100` = T) | `status="Suspended", amt=150, cs=750` | `false` |
| `WB34` | `TransactionProcessor` | Path P4 (`Suspended` = T && `amt > 100` = F) | `status="Suspended", amt=100, cs=750` | `true` |
| `WB35` | `TransactionProcessor` | Path P5 (`cs < 600` = T && `amt > 500` = T) | `status="Verified", amt=600, cs=550` | `false` |
| `WB36` | `TransactionProcessor` | Paths P6 & P7 (`cs < 600 && amt <= 500`; `cs >= 600 && amt > 500`) | `(500, 550)` & `(600, 600)` | `true` / `true` |

---

## 4. JaCoCo Coverage Results

Running `mvn clean test jacoco:report` verifies **100% instruction, 100% branch, 100% line, 100% complexity, and 100% method coverage** across all 4 production classes:

| Class | Instructions | Branches | Lines | Complexity | Methods |
| :--- | :---: | :---: | :---: | :---: | :---: |
| `Account` | `163 / 163` (100%) | `37 / 37` (100%) | `36 / 36` (100%) | `29 / 29` (100%) | `9 / 9` (100%) |
| `AccountService` | `59 / 59` (100%) | `8 / 8` (100%) | `15 / 15` (100%) | `9 / 9` (100%) | `5 / 5` (100%) |
| `ClientController` | `64 / 64` (100%) | `10 / 10` (100%) | `20 / 20` (100%) | `9 / 9` (100%) | `4 / 4` (100%) |
| `TransactionProcessor` | `36 / 36` (100%) | `12 / 12` (100%) | `10 / 10` (100%) | `8 / 8` (100%) | `2 / 2` (100%) |
| **Total (`banking`)** | **`322 / 322` (100%)** | **`67 / 67` (100%)** | **`81 / 81` (100%)** | **`55 / 55` (100%)** | **`20 / 20` (100%)** |

Full exported reports (HTML, PDF, CSV, XML, and text summary) are saved in `docs/coverage-report/`.
