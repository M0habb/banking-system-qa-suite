# Mutation Testing Report (Tasks 1–4)

**Target Baseline:** Untouched original `Account.deposit()` and `Account.withdraw()` (`AccountMutantBase.java`, matching `BankingSystemCodePackage.java` verbatim)  
**Test Suite:** `src/test/java/banking/MutationOriginalTest.java`  
**Mutants:** `src/test/java/banking/mutants/MutantM1.java` – `MutantM8.java`  
**Automated Kill Matrix Runner:** `src/test/java/banking/MutationRunnerTest.java`

---

## Task 1 — Original JUnit Test Suite (4 Marks)

The original test suite (`MutationOriginalTest.java`) exercises every required behavior of `deposit()` and `withdraw()` and verifies the account balance with `assertEquals` after **every single operation**:

| Test ID | Precondition (`Account` state) | Input | Expected Result | Actual Result |
| :---: | :--- | :--- | :--- | :--- |
| `MT01` | `Verified`, `balance = 200.0` | `deposit(100.0)` | Returns `true`; `balance == 300.0` | `true`; `balance == 300.0` (Pass) |
| `MT02` | `Verified`, `balance = 200.0` | `withdraw(50.0)` | Returns `true`; `balance == 150.0` | `true`; `balance == 150.0` (Pass) |
| `MT03` | `Verified`, `balance = 200.0` | `deposit(0.0)` | Returns `false`; `balance == 200.0` | `false`; `balance == 200.0` (Pass) |
| `MT04` | `Verified`, `balance = 200.0` | `deposit(-100.0)` | Returns `false`; `balance == 200.0` | `false`; `balance == 200.0` (Pass) |
| `MT05` | `Verified`, `balance = 200.0` | `withdraw(250.0)` | Returns `false`; `balance == 200.0` | `false`; `balance == 200.0` (Pass) |
| `MT06` | `Suspended`, `balance = 200.0` | `withdraw(50.0)` | Returns `false`; `balance == 200.0` | `false`; `balance == 200.0` (Pass) |
| `MT07` | `Closed`, `balance = 200.0` | `deposit(100.0)` | Returns `false`; `balance == 200.0` | `false`; `balance == 200.0` (Pass) |
| `MT08` | `Closed`, `balance = 200.0` | `withdraw(50.0)` | Returns `false`; `balance == 200.0` | `false`; `balance == 200.0` (Pass) |
| `MT09` | `Verified`, `balance = 200.0` | `withdraw(200.0)` | Returns `true`; `balance == 0.0` | `true`; `balance == 0.0` (Pass) |
| `MT10` | `Verified`, `balance = 200.0` | `withdraw(0.0)` and `withdraw(-50.0)` | Returns `false`; `balance == 200.0` | `false`; `balance == 200.0` (Pass) |

---

## Task 2 — Manual Mutants Created (6 Marks)

Six required mutants (`M1`–`M6`) plus two additional mutants (`M7` extra non-equivalent, `M8` formally justified equivalent) were constructed by making **one small atomic change at a time** to `AccountMutantBase`:

| Mutant ID | Target Method & Operator | Original Statement | Mutated Statement | Defect Represented | Killing Test Input |
| :---: | :--- | :--- | :--- | :--- | :--- |
| **`M1`** | `deposit()` — ROR (Boundary) | `if (status.equals("Closed") \|\| amount <= 0)` | `if (status.equals("Closed") \|\| amount < 0)` | Accepts zero-dollar deposits (`0.0`) as valid transactions instead of rejecting them. | `MT03`: `deposit(0.0)` on `Verified` (`200.0`) |
| **`M2`** | `deposit()` — COR/SDL (Status check) | `if (status.equals("Closed") \|\| amount <= 0)` | `if (amount <= 0)` | Omits `Closed` guard, allowing deposits into permanently closed accounts. | `MT07`: `deposit(100.0)` on `Closed` (`200.0`) |
| **`M3`** | `deposit()` — AOR (Calculation) | `balance += amount;` | `balance -= amount;` | Subtracts deposit amount instead of adding it, corrupting client balance. | `MT01`: `deposit(100.0)` on `Verified` (`200.0`) |
| **`M4`** | `withdraw()` — ROR (Boundary) | `if (amount > balance)` | `if (amount >= balance)` | Off-by-one overdraft check prevents withdrawing exact full balance. | `MT09`: `withdraw(200.0)` on `Verified` (`200.0`) |
| **`M5`** | `withdraw()` — COR/SDL (Status check) | `if (status.equals("Closed") \|\| status.equals("Suspended") \|\| amount <= 0)` | `if (status.equals("Closed") \|\| amount <= 0)` | Omits `Suspended` guard, allowing suspended accounts to withdraw funds. | `MT06`: `withdraw(50.0)` on `Suspended` (`200.0`) |
| **`M6`** | `withdraw()` — AOR (Calculation) | `balance -= amount;` | `balance += amount;` | Credits withdrawal amount instead of debiting it (infinite money bug). | `MT02`: `withdraw(50.0)` on `Verified` (`200.0`) & `MT09` |
| **`M7`** *(Extra)* | `withdraw()` — COR/SDL (Status check) | `if (status.equals("Closed") \|\| status.equals("Suspended") \|\| amount <= 0)` | `if (status.equals("Suspended") \|\| amount <= 0)` | Omits `Closed` guard in `withdraw()`, allowing withdrawals from closed accounts. | `MT08`: `withdraw(50.0)` on `Closed` (`200.0`) |
| **`M8`** *(Extra — Equivalent)* | `withdraw()` — ROR (Symmetric operand swap) | `if (amount > balance)` | `if (balance < amount)` | Syntactic operand swap; **no functional defect** (equivalent mutant). | None (provably equivalent) |

---

## Task 3 — Killing the Mutants (5 Marks)

Executing the exact Task 1 JUnit suite (`MutationRunnerTest.java`) against the original program and each mutant yields the following kill matrix:

| Mutant | Test Input (Killing Test) | Original Result | Mutant Result | Outcome |
| :---: | :--- | :--- | :--- | :---: |
| **`M1`** | `MT03`: `Verified` (`bal=200`), `deposit(0.0)` | `false`, `bal=200.0` | `true`, `bal=200.0` | **Killed** |
| **`M2`** | `MT07`: `Closed` (`bal=200`), `deposit(100.0)` | `false`, `bal=200.0` | `true`, `bal=300.0` | **Killed** |
| **`M3`** | `MT01`: `Verified` (`bal=200`), `deposit(100.0)` | `true`, `bal=300.0` | `true`, `bal=100.0` | **Killed** |
| **`M4`** | `MT09`: `Verified` (`bal=200`), `withdraw(200.0)` | `true`, `bal=0.0` | `false`, `bal=200.0` | **Killed** |
| **`M5`** | `MT06`: `Suspended` (`bal=200`), `withdraw(50.0)` | `false`, `bal=200.0` | `true`, `bal=150.0` | **Killed** |
| **`M6`** | `MT02`: `Verified` (`bal=200`), `withdraw(50.0)` *(also `MT09`)* | `true`, `bal=150.0` | `true`, `bal=250.0` | **Killed** |
| **`M7`** | `MT08`: `Closed` (`bal=200`), `withdraw(50.0)` | `false`, `bal=200.0` | `true`, `bal=150.0` | **Killed** |
| **`M8`** | All `MT01`–`MT10` | Identical on all inputs | Identical on all inputs | **Equivalent** |

### Justification of Equivalent Mutant (`M8`)

In `MutantM8`, the guard `if (amount > balance)` is replaced by `if (balance < amount)`. By the strict total-order symmetry of real numbers (and IEEE 754 floating-point comparison for all finite, non-`NaN` monetary values, which are the entire valid domain of account balances and transaction amounts), for every $(a, b) \in \mathbb{R}^2$:

$$a > b \iff b < a$$

Neither operand has side effects (`amount` is a local primitive `double`, `balance` is a primitive `double` field). Therefore, no test case in the specification's input domain can ever produce a different return value or post-state balance between the original code and `M8`. Thus, `M8` is provably an **Equivalent Mutant** and is excluded from the denominator in the Mutation Score formula.

---

## Task 4 — Mutation Score Calculation (5 Marks)

Formula:

$$\text{Mutation Score} = \frac{100 \times \text{Killed Mutants}}{\text{Total Mutants} - \text{Equivalent Mutants}}$$

### Core 6-Mutant Evaluation (`M1`–`M6`)
* **Total Mutants:** $6$
* **Equivalent Mutants:** $0$
* **Killed Mutants:** $6$ (`M1`, `M2`, `M3`, `M4`, `M5`, `M6`)

$$\text{Mutation Score}_{\text{core}} = \frac{100 \times 6}{6 - 0} = \frac{600}{6} = \mathbf{100.0\%}$$

### Full 8-Mutant Evaluation (`M1`–`M8`, including extra real & equivalent mutants)
* **Total Mutants:** $8$
* **Equivalent Mutants:** $1$ (`M8`)
* **Killed Mutants:** $7$ (`M1`, `M2`, `M3`, `M4`, `M5`, `M6`, `M7`)

$$\text{Mutation Score}_{\text{full}} = \frac{100 \times 7}{8 - 1} = \frac{700}{7} = \mathbf{100.0\%}$$

**Key Takeaway:** Every non-equivalent mutant (including subtle boundary changes like `<=` → `<` in `M1` and `>` → `>=` in `M4`, plus arithmetic inversions `M3`/`M6` that only fail when the post-operation balance is asserted!) was killed by our test suite, demonstrating strong oracle quality.
