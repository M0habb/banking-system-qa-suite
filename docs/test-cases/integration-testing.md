# Part 2 — Integration Testing & `BankingServer` REST API

**Modules Under Test:** `ClientController`, `AccountService`, `Account`, `CreditScoreService`, `BankingServer`  
**Automated Test Suites:**
- `src/test/java/banking/ClientControllerMockitoIntegrationTest.java` (Top-Down with Mockito)
- `src/test/java/banking/BankingServiceIntegrationTest.java` (Bottom-Up Real Collaborators)
- `src/test/java/banking/BankingServerIntegrationTest.java` (Full HTTP/JSON E2E)

**Defects Resolved:** `DEF-03` (transfer limit message formatting), `DEF-04` (cumulative daily `$1,000.00` transfer limit), `DEF-05` (`CreditScoreService` validation)

---

## 1. Integration Strategy

| Layer | Approach | Collaborators | Focus |
| :--- | :--- | :--- | :--- |
| **Controller Orchestration** | Top-Down (Mockito 5) | `@Mock AccountService`, `@Mock CreditScoreService`, `spy(Account)` | Verifies delegation, short-circuiting on credit denial, exception propagation, and daily remaining-limit passing |
| **Service & Domain** | Bottom-Up (Real Objects) | `ClientController` → `AccountService` → `Account` + `CreditScoreService` + injectable `Clock` | Balance conservation invariants, cumulative daily limit rollover across UTC days, credit-score denial side-effect freedom |
| **HTTP / REST Contract** | End-to-End (`HttpClient`) | Embedded `BankingServer` on ephemeral port (`0`) | Verifies all 8 REST endpoints, JSON schemas, seeded demo accounts, statement history, admin audit log, and exact error strings from `docs/api-contract.md` |

---

## 2. Test Case Summary

### A. Mockito Controller Integration (`INT-M01` – `INT-M11`)
| ID | Scenario | Verification |
| :---: | :--- | :--- |
| `INT-M01` | Deposit delegates to `AccountService` | `verify(accountService).processDeposit(...)`, `verifyNoInteractions(creditScoreService)` |
| `INT-M02` | Deposit failure message formatting | Returns exact failure string when service returns `false` |
| `INT-M03` | High-value withdrawal denied by `CreditScoreService` | Short-circuits; `verify(accountService, never()).processWithdrawal(...)` |
| `INT-M04` | High-value withdrawal approved by `CreditScoreService` | Proceeds to `AccountService.processWithdrawal` and returns success |
| `INT-M05` | Invalid credit score (`< 300`) during withdrawal | Propagates `IllegalArgumentException`; `AccountService` never called |
| `INT-M06` | Credit check passes but account withdrawal fails | Returns withdrawal failure message |
| `INT-M07` | High-value transfer denied by `CreditScoreService` | Short-circuits; `verify(accountService, never()).findAccount(...)` |
| `INT-M08` | Missing source/target account in transfer | Returns `"Transfer failed: Account not found"` |
| `INT-M09` | Cumulative daily transfer limit (`DEF-04`) | `spy(Account)` verifies first call passes `1000.0`, second passes remaining `400.0` |
| `INT-M10` | Credit-checked transfer succeeds | Debits source, credits target, updates daily total |
| `INT-M11` | Invalid credit score (`> 850`) during transfer | Propagates `IllegalArgumentException` without account lookup |

### B. Real-Collaborator Integration (`INT-S01` – `INT-S06`)
| ID | Scenario | Verification |
| :---: | :--- | :--- |
| `INT-S01` | Multi-step deposit → withdraw → transfer | Total system balance conserved across both accounts |
| `INT-S02` | Cumulative daily limit (`$600` + `$400` + `$0.01`) & next-day reset (`DEF-04`) | Same-day `$0.01` blocked with `($1,000.00)` (`DEF-03`); advancing `Clock` resets limit |
| `INT-S03` | High-value withdrawal boundary (`$500.01` vs `$500.00`, score `599`) | `$500.01` denied without balance change; `$500.00` succeeds |
| `INT-S04` | Denied high-value transfer does not consume daily limit | Daily total remains `0.0`; subsequent approved `$1,000.00` transfer succeeds |
| `INT-S05` | Out-of-range credit score (`851`) | Throws exact `IllegalArgumentException`; balances unchanged |
| `INT-S06` | `AccountService.getAllAccounts()` | Returns registered accounts in order |

### C. HTTP/JSON E2E Integration (`E2E-01` – `E2E-17`)
| ID | Endpoint | Verification |
| :---: | :--- | :--- |
| `E2E-01`–`E2E-02` | `POST /api/login` | Valid `Client` redirects to `/dashboard.html?account=ACC-1001`; `Administrator` redirects to `/admin.html` |
| `E2E-03`–`E2E-08` | `POST /api/login` | All 6 exact login validation error strings return HTTP `400` |
| `E2E-09`–`E2E-10` | `GET /api/accounts`, `GET /api/accounts/{accNo}` | Returns all 4 seeded demo accounts (`ACC-1001`..`ACC-1004`), statement array, and `404` on missing account |
| `E2E-11` | `POST /api/transactions/{deposit,withdraw,transfer}` | Updates balances and appends `DEPOSIT`, `WITHDRAWAL`, `TRANSFER_OUT`, `TRANSFER_IN` statement entries |
| `E2E-12`–`E2E-13` | `POST /api/transactions/{withdraw,transfer}` | Enforces credit-score denial (`< 600` on `> $500`) and out-of-range score error over HTTP |
| `E2E-14` | `POST /api/transactions/transfer` | Enforces cumulative `$1,000.00` daily limit (`DEF-03` & `DEF-04`) over HTTP |
| `E2E-15`–`E2E-16` | `POST /api/admin/transition`, `GET /api/admin/audit-log` | Transitions `Verified → Suspended → Verified`, `Unverified → Verified`, blocks transitions from terminal `Closed`, records audit log |
| `E2E-17` | Error handling | Returns `405` for wrong HTTP method and `404` for missing static asset |
