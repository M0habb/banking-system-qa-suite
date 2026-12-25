# Part 2 — Strict TDD: Credit Score Validation (`CreditScoreService`)

**Module Under Test:** `src/main/java/banking/CreditScoreService.java`  
**Automated Test Suite:** `src/test/java/banking/CreditScoreTddTest.java`  
**Branch:** `part2/tdd-integration`  
**Defect Addressed:** `DEF-05` (`docs/defect-log.md`)

---

## 1. Strict Red → Green → Refactor Commit Log

Every requirement was implemented test-first on `part2/tdd-integration`, committing the failing Red test before writing the minimal Green implementation:

| Cycle | Phase | Summary | Verification Outcome |
| :---: | :---: | :--- | :--- |
| **1** | **Red** | Added range validation tests (`< 300`, `> 850` throw `IllegalArgumentException`) against stub `validateScore()` | 6 failures (`IllegalArgumentException` not thrown) |
| **1** | **Green** | Implemented `[300, 850]` guard with exact message `"Invalid credit score. Score must be between 300 and 850."` | 13 / 13 passed |
| **2** | **Red** | Added high-value threshold & boundary tests (`> $500.00` with `< 600` denied) against stub `evaluate()` | 4 failures |
| **2** | **Green** | Implemented `evaluate(amount, creditScore)` and `isApproved(amount, creditScore)` with exact denial string | 22 / 22 passed |
| **3** | **Red** | Added `validateTransaction(amount, balance, status, creditScore)` tests covering `DEF-05` (`amount > balance`, `Unverified`/`Suspended`/`Closed`/`null` status, non-positive amount, invalid score) | 9 failures |
| **3** | **Green + Refactor** | Implemented full `validateTransaction()`, extracted `isHighValue()` helper and public constants | 34 / 34 passed |

---

## 2. Contract Rules & Exact Validation Messages

| Rule | Condition | Outcome / Exact Message |
| :--- | :--- | :--- |
| **Valid Range** | `300 <= creditScore <= 850` | Passes range validation |
| **Out-of-Range** | `creditScore < 300` or `creditScore > 850` | Throws `IllegalArgumentException("Invalid credit score. Score must be between 300 and 850.")` |
| **High-Value Denial** | `amount > 500.00` AND `creditScore < 600` | `approved = false`, `"Transaction denied: Credit score below 600 threshold for high-value requests."` |
| **Standard / Eligible** | `amount <= 500.00` OR `creditScore >= 600` | `approved = true`, `"Credit score check passed."` |

---

## 3. TDD Test Case Matrix (`TDD-01` – `TDD-23`)

| Test ID | Method | Inputs | Expected Outcome |
| :---: | :--- | :--- | :--- |
| `TDD-01` | `validateScore` | `-100, 0, 299, 851, 900, 1000` | Throws `IllegalArgumentException` (exact range message) |
| `TDD-02` | `validateScore` | `300, 301, 599, 600, 720, 849, 850` | Does not throw |
| `TDD-03` | `evaluate` | `amount = 500.01`, `score = 599` | Denied (exact threshold message) |
| `TDD-04` | `evaluate` | `amount = 1000.00`, `score = 300` | Denied |
| `TDD-05` | `evaluate` | `amount = 750.00`, `score = 550` | Denied |
| `TDD-06` | `evaluate` | `amount = 500.00`, `score = 599` | Approved (boundary: not `> 500`) |
| `TDD-07` | `evaluate` | `amount = 499.99`, `score = 300` | Approved |
| `TDD-08` | `evaluate` | `amount = 500.01`, `score = 600` | Approved (boundary: `>= 600`) |
| `TDD-09` | `evaluate` | `amount = 1000.00`, `score = 720` | Approved |
| `TDD-10` | `evaluate` | `amount = 500.01`, `score = 850` | Approved |
| `TDD-11` | `evaluate` | `score = 299`, `score = 851` | Throws `IllegalArgumentException` before threshold check |
| `TDD-12`–`TDD-22` | `validateTransaction` | Matrix of `amount`, `balance`, `status` (`Verified`/`Unverified`/`Suspended`/`Closed`/`null`), `creditScore` | Enforces `DEF-05` balance, status, and credit-score rules |
| `TDD-23` | `validateTransaction` | `score = 250` | Throws `IllegalArgumentException` |
