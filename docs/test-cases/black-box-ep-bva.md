# Section A — Black-Box Testing (Equivalence Partitioning & Boundary Value Analysis)

**Module Under Test:** `Account`, `ClientController`, and Login Validation Specification  
**Automated Test Suite:** `src/test/java/banking/BlackBoxTest.java`  
**Starter Baseline Tag:** `v0.1-starter`

---

## 1. Equivalence Partitioning (EP) Summary

| Target Function / Field | Partition ID | Partition Description | Valid / Invalid | Representative Input | Expected Spec Outcome |
| :--- | :---: | :--- | :---: | :--- | :--- |
| `Account.deposit(amount)` | `EP-D1` | Negative deposit amount (`amount < 0`) | Invalid | `-100.0` | `false`, balance unchanged |
| `Account.deposit(amount)` | `EP-D2` | Zero deposit amount (`amount == 0`) | Invalid | `0.0` | `false`, balance unchanged |
| `Account.deposit(amount)` | `EP-D3` | Positive deposit on `Verified` account (`amount > 0`) | Valid | `500.0` | `true`, balance += `500.0` |
| `Account.deposit(amount)` | `EP-D4` | Positive deposit on `Closed` account | Invalid | `100.0` (`Closed`) | `false`, balance unchanged |
| `Account.deposit(amount)` | `EP-D5` | Positive deposit on `Unverified` account | Invalid | `100.0` (`Unverified`) | `false` *(Starter code gap: `DEF-01`)* |
| `Account.deposit(amount)` | `EP-D6` | Positive deposit on `Suspended` account | Invalid | `100.0` (`Suspended`) | `false` *(Starter code gap: `DEF-02`)* |
| `Account.withdraw(amount)` | `EP-W1` | Negative withdrawal (`amount < 0`) | Invalid | `-50.0` | `false`, balance unchanged |
| `Account.withdraw(amount)` | `EP-W2` | Zero withdrawal (`amount == 0`) | Invalid | `0.0` | `false`, balance unchanged |
| `Account.withdraw(amount)` | `EP-W3` | Valid withdrawal (`0 < amount <= balance`, `Verified`) | Valid | `50.0` (bal `100.0`) | `true`, balance -= `50.0` |
| `Account.withdraw(amount)` | `EP-W4` | Overdraft withdrawal (`amount > balance`, `Verified`) | Invalid | `500.0` (bal `100.0`) | `false`, balance unchanged |
| `Account.withdraw(amount)` | `EP-W5` | Withdrawal from `Suspended` account | Invalid | `50.0` (`Suspended`) | `false`, balance unchanged |
| `Account.withdraw(amount)` | `EP-W6` | Withdrawal from `Closed` account | Invalid | `50.0` (`Closed`) | `false`, balance unchanged |
| `Account.withdraw(amount)` | `EP-W7` | Withdrawal from `Unverified` account | Invalid | `50.0` (`Unverified`) | `false` *(Starter code gap: `DEF-01`)* |
| `Account.transfer(...)` | `EP-T1` | Non-positive transfer (`amount <= 0`) | Invalid | `-10.0`, `0.0` | `false`, balances unchanged |
| `Account.transfer(...)` | `EP-T2` | Valid transfer (`0 < amount <= min(balance, 1000.0)`) | Valid | `500.0` | `true`, source -= amt, target += amt |
| `Account.transfer(...)` | `EP-T3` | Exceeds transfer limit (`amount > 1000.0`) | Invalid | `1000.01` | `false`, balances unchanged |
| `Account.transfer(...)` | `EP-T4` | Exceeds balance (`amount > balance`) | Invalid | `500.01` (bal `500.0`) | `false`, balances unchanged |
| `Account.transfer(...)` | `EP-T5` | Invalid source status (`Suspended` or `Closed`) | Invalid | `100.0` | `false`, balances unchanged |
| `Account.transfer(...)` | `EP-T6` | Invalid target (`null` or `Closed` target) | Invalid | `null` / `Closed` | `false`, balances unchanged |
| Login: Client ID | `EP-L1` | Blank / whitespace only | Invalid | `""` | `'Client ID cannot be blank.'` |
| Login: Client ID | `EP-L2` | Matches `^ACC-\d{4}$` (8 chars) | Valid | `"ACC-1001"` | Accepted |
| Login: Client ID | `EP-L3` | Wrong length, wrong prefix, or non-digits | Invalid | `"ACC-100"`, `"USR-1001"`, `"ACC-10AB"` | `'Invalid format. Expected format: ACC-XXXX.'` |
| Login: Password / PIN | `EP-P1` | Length `< 4` | Invalid | `"ab1"` | `'Password must be at least 4 characters long.'` |
| Login: Password / PIN | `EP-P2` | Alphanumeric, length `4..8` | Valid | `"ab12"`, `"abcd1234"` | Accepted |
| Login: Password / PIN | `EP-P3` | Length `> 8` | Invalid | `"abcd12345"` | `'Password cannot exceed 8 characters.'` |
| Login: Password / PIN | `EP-P4` | Contains non-alphanumeric symbol | Invalid | `"ab12@"` | `'Password must contain alphanumeric characters only.'` |
| Login: Role Selection | `EP-R1` | No role selected (`null` / empty) | Invalid | `""` | `'Please select a user role.'` |
| Login: Role Selection | `EP-R2` | `Client` or `Administrator` | Valid | `"Client"`, `"Administrator"` | Accepted & routed |

---

## 2. Boundary Value Analysis (BVA) Summary

| Target / Boundary | Below Boundary | At Boundary | Above Boundary | Expected Behavior |
| :--- | :---: | :---: | :---: | :--- |
| `deposit(amount)` around `0.00` | `-0.01` (`false`) | `0.00` (`false`) | `0.01` (`true`) | Strictly positive amounts accepted |
| `withdraw(amount)` around `0.00` | `-0.01` (`false`) | `0.00` (`false`) | `0.01` (`true`) | Strictly positive amounts accepted |
| `withdraw(amount)` around `balance = 100.00` | `99.99` (`true`) | `100.00` (`true`) | `100.01` (`false`) | Exact balance drain allowed; overdraft blocked |
| `transfer(amount)` around `0.00` | `-0.01` (`false`) | `0.00` (`false`) | `0.01` (`true`) | Strictly positive amounts accepted |
| `transfer(amount)` around `500.00` (high-value threshold) | `499.99` (`true`) | `500.00` (`true`) | `500.01` (`true` in base `Account`) | Boundary points exercised for high-value transition |
| `transfer(amount)` around `1000.00` (daily/tx limit) | `999.99` (`true`) | `1000.00` (`true`) | `1000.01` (`false`) | Exact `$1,000.00` allowed; `$1,000.01` rejected |
| Client ID length (`8` chars) | `7` (`ACC-100`) | `8` (`ACC-1001`) | `9` (`ACC-10012`) | Only exact 8-char `ACC-XXXX` valid |
| Password min length (`4` chars) | `3` (`ab1`) | `4` (`ab12`) | `5` (`ab123`) | Reject `< 4`; accept `>= 4` |
| Password max length (`8` chars) | `7` (`abcd123`) | `8` (`abcd1234`) | `9` (`abcd12345`) | Accept `<= 8`; reject `> 8` |

---

## 3. Detailed Black-Box Test Case Table (`BB01` – `BB52`)

Every Test Case ID below maps directly to an automated JUnit 5 test in `src/test/java/banking/BlackBoxTest.java`.

### 3.1 `Account.deposit(amount)`

| Test ID | Technique | Precondition (Status, Balance) | Input | Expected Spec Result | Actual Starter Result | Status / Defect |
| :---: | :---: | :--- | :--- | :--- | :--- | :--- |
| `BB01` | EP | `Verified`, `100.00` | `deposit(-100.00)` | `false`, bal `100.00` | `false`, bal `100.00` | Pass |
| `BB02` | BVA | `Verified`, `100.00` | `deposit(-0.01)` | `false`, bal `100.00` | `false`, bal `100.00` | Pass |
| `BB03` | BVA | `Verified`, `100.00` | `deposit(0.00)` | `false`, bal `100.00` | `false`, bal `100.00` | Pass |
| `BB04` | BVA | `Verified`, `100.00` | `deposit(0.01)` | `true`, bal `100.01` | `true`, bal `100.01` | Pass |
| `BB05` | EP | `Verified`, `100.00` | `deposit(500.00)` | `true`, bal `600.00` | `true`, bal `600.00` | Pass |
| `BB06` | EP | `Closed`, `100.00` | `deposit(100.00)` | `false`, bal `100.00` | `false`, bal `100.00` | Pass |
| `BB07` | EP | `Unverified`, `100.00` | `deposit(100.00)` | `false`, bal `100.00` | `true`, bal `200.00` | **Defect `DEF-01`** |
| `BB08` | EP | `Suspended`, `100.00` | `deposit(100.00)` | `false`, bal `100.00` | `true`, bal `200.00` | **Defect `DEF-02`** |

### 3.2 `Account.withdraw(amount)`

| Test ID | Technique | Precondition (Status, Balance) | Input | Expected Spec Result | Actual Starter Result | Status / Defect |
| :---: | :---: | :--- | :--- | :--- | :--- | :--- |
| `BB09` | EP | `Verified`, `100.00` | `withdraw(50.00)` | `true`, bal `50.00` | `true`, bal `50.00` | Pass |
| `BB10` | EP | `Verified`, `100.00` | `withdraw(500.00)` | `false`, bal `100.00` | `false`, bal `100.00` | Pass |
| `BB11` | EP | `Verified`, `100.00` | `withdraw(-50.00)` | `false`, bal `100.00` | `false`, bal `100.00` | Pass |
| `BB12` | BVA | `Verified`, `100.00` | `withdraw(-0.01)` | `false`, bal `100.00` | `false`, bal `100.00` | Pass |
| `BB13` | BVA | `Verified`, `100.00` | `withdraw(0.00)` | `false`, bal `100.00` | `false`, bal `100.00` | Pass |
| `BB14` | BVA | `Verified`, `100.00` | `withdraw(0.01)` | `true`, bal `99.99` | `true`, bal `99.99` | Pass |
| `BB15` | BVA | `Verified`, `100.00` | `withdraw(99.99)` | `true`, bal `0.01` | `true`, bal `0.01` | Pass |
| `BB16` | BVA | `Verified`, `100.00` | `withdraw(100.00)` | `true`, bal `0.00` | `true`, bal `0.00` | Pass |
| `BB17` | BVA | `Verified`, `100.00` | `withdraw(100.01)` | `false`, bal `100.00` | `false`, bal `100.00` | Pass |
| `BB18` | EP | `Suspended`, `100.00` | `withdraw(50.00)` | `false`, bal `100.00` | `false`, bal `100.00` | Pass |
| `BB19` | EP | `Closed`, `100.00` | `withdraw(50.00)` | `false`, bal `100.00` | `false`, bal `100.00` | Pass |
| `BB20` | EP | `Unverified`, `100.00` | `withdraw(50.00)` | `false`, bal `100.00` | `true`, bal `50.00` | **Defect `DEF-01`** |

### 3.3 `Account.transfer(...)` & `ClientController`

| Test ID | Technique | Precondition | Input | Expected Spec Result | Actual Starter Result | Status / Defect |
| :---: | :---: | :--- | :--- | :--- | :--- | :--- |
| `BB21` | EP | Src `Verified` (`2000`), Tgt `Verified` (`100`) | `transfer(tgt, -10.00, 1000.0)` | `false`, unchanged | `false`, unchanged | Pass |
| `BB22` | BVA | Src `Verified` (`2000`), Tgt `Verified` (`100`) | `transfer(tgt, 0.00, 1000.0)` | `false`, unchanged | `false`, unchanged | Pass |
| `BB23` | BVA | Src `Verified` (`2000`), Tgt `Verified` (`100`) | `transfer(tgt, 0.01, 1000.0)` | `true`, `1999.99` / `100.01` | `true`, `1999.99` / `100.01` | Pass |
| `BB24` | BVA | Src `Verified` (`2000`), Tgt `Verified` (`100`) | `transfer(tgt, 500.00, 1000.0)` | `true`, `1500.00` / `600.00` | `true`, `1500.00` / `600.00` | Pass |
| `BB25` | BVA | Src `Verified` (`2000`), Tgt `Verified` (`100`) | `transfer(tgt, 500.01, 1000.0)` | `true`, `1499.99` / `600.01` | `true`, `1499.99` / `600.01` | Pass |
| `BB26` | BVA | Src `Verified` (`2000`), Tgt `Verified` (`100`) | `transfer(tgt, 999.99, 1000.0)` | `true`, `1000.01` / `1099.99` | `true`, `1000.01` / `1099.99` | Pass |
| `BB27` | BVA | Src `Verified` (`2000`), Tgt `Verified` (`100`) | `transfer(tgt, 1000.00, 1000.0)` | `true`, `1000.00` / `1100.00` | `true`, `1000.00` / `1100.00` | Pass |
| `BB28` | BVA | Src `Verified` (`2000`), Tgt `Verified` (`100`) | `transfer(tgt, 1000.01, 1000.0)` | `false`, unchanged | `false`, unchanged | Pass |
| `BB29` | BVA | Src `Verified` (`500`), Tgt `Verified` (`100`) | `transfer(tgt, 500.01, 1000.0)` | `false`, unchanged | `false`, unchanged | Pass |
| `BB30` | EP | Src `Verified` (`2000`), Tgt `null` | `transfer(null, 100.00, 1000.0)` | `false`, unchanged | `false`, unchanged | Pass |
| `BB31` | EP | Src `Verified` (`2000`), Tgt `Closed` (`100`) | `transfer(tgt, 100.00, 1000.0)` | `false`, unchanged | `false`, unchanged | Pass |
| `BB32` | EP | Src `Suspended` (`2000`), Tgt `Verified` (`100`) | `transfer(tgt, 100.00, 1000.0)` | `false`, unchanged | `false`, unchanged | Pass |
| `BB33` | EP | Src `Closed` (`2000`), Tgt `Verified` (`100`) | `transfer(tgt, 100.00, 1000.0)` | `false`, unchanged | `false`, unchanged | Pass |
| `BB34` | EP | `ClientController`, both accounts `Verified` | `handleTransfer("ACC-1001", "ACC-1002", 250.0)` | `"Transfer successful"` | `"Transfer successful"` | Pass |
| `BB35` | EP | `ClientController`, missing account | `handleTransfer("ACC-9999", "ACC-1002", 100.0)` | `"Transfer failed: Account not found"` | `"Transfer failed: Account not found"` | Pass |
| `BB36` | BVA | `ClientController`, amount `1000.01` | `handleTransfer("ACC-1001", "ACC-1002", 1000.01)` | `"...limit ($1,000.00)"` | `"...limit ($1000.0)"` | **Defect `DEF-03`** |
| `BB37` | EP | `ClientController` deposit valid & invalid | `handleDeposit(...)` | Exact success / failure text | Exact success / failure text | Pass |
| `BB38` | EP | `ClientController` withdraw valid & invalid | `handleWithdrawal(...)` | Exact success / failure text | Exact success / failure text | Pass |

### 3.4 Login Field Validation Rules (Specification Contract — also verified in Part 3 UI)

| Test ID | Field | Technique | Input | Expected Error / Outcome |
| :---: | :--- | :---: | :--- | :--- |
| `BB39` | Client ID | EP | `""` (or `"   "`) | `'Client ID cannot be blank.'` |
| `BB40` | Client ID | BVA | `"ACC-100"` (7 chars) | `'Invalid format. Expected format: ACC-XXXX.'` |
| `BB41` | Client ID | BVA | `"ACC-1001"` (8 chars, valid) | Valid (no error) |
| `BB42` | Client ID | BVA | `"ACC-10012"` (9 chars) | `'Invalid format. Expected format: ACC-XXXX.'` |
| `BB43` | Client ID | EP | `"USR-1001"` (wrong prefix) | `'Invalid format. Expected format: ACC-XXXX.'` |
| `BB44` | Client ID | EP | `"ACC-10AB"` (non-digits) | `'Invalid format. Expected format: ACC-XXXX.'` |
| `BB45` | Password | BVA | `"ab1"` (3 chars) | `'Password must be at least 4 characters long.'` |
| `BB46` | Password | BVA | `"ab12"` (4 chars, min valid) | Valid (no error) |
| `BB47` | Password | BVA | `"abcd1234"` (8 chars, max valid) | Valid (no error) |
| `BB48` | Password | BVA | `"abcd12345"` (9 chars) | `'Password cannot exceed 8 characters.'` |
| `BB49` | Password | EP | `"ab12@"` (special char) | `'Password must contain alphanumeric characters only.'` |
| `BB50` | Role | EP | `null` / `""` | `'Please select a user role.'` |
| `BB51` | Role | EP | `"Client"` | Valid → route to `dashboard.html` |
| `BB52` | Role | EP | `"Administrator"` | Valid → route to `admin.html` |
