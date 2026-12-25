# Banking System QA Suite (CSE341 / CSE338 / CSE225 — Fall 2026)

Comprehensive Software Testing, Verification, and Validation suite for the Banking System term project, covering **Black-Box (EP/BVA)**, **White-Box (CFG + JaCoCo)**, **Mutation Testing**, **Strict TDD**, **Integration Testing**, **State-Based Testing**, and **Automated Selenium WebDriver UI Testing**.

---

## Tech Stack

* **Language:** Java 17+
* **Build Tool:** Apache Maven 3.9+ (includes Maven Wrapper `./mvnw` / `mvnw.cmd`)
* **Testing Frameworks:** JUnit 5, Mockito 5, Selenium WebDriver 4 (Headless Chrome)
* **Coverage:** JaCoCo (`jacoco-maven-plugin` 0.8.16)
* **Backend & GUI:** Embedded Java `HttpServer` (`BankingServer`) + HTML5 / CSS3 / Vanilla JS

---

## Quick Start

### 1. Run the Full Test Suite & Generate JaCoCo Coverage Report
```bash
# Using Maven Wrapper (Windows PowerShell)
.\mvnw.cmd clean test jacoco:report

# Using Maven Wrapper (macOS / Linux)
./mvnw clean test jacoco:report
```
* **Expected Result:** `219 tests run, 0 failures, 0 errors, 0 skipped` (includes Headless Chrome Selenium UI tests and updates `target/site/jacoco/`).

### 2. Run Fast Unit & Integration Tests Only (Skip Selenium `@Tag("ui")`)
```bash
.\mvnw.cmd test -Punit-only
```

### 3. Launch the Live 3-Page Banking Web GUI
```bash
.\mvnw.cmd test-compile
java -cp target/classes banking.BankingServer
```
Then open **[http://localhost:8080/login.html](http://localhost:8080/login.html)** in your browser.

**Seeded Demo Accounts:**
| Account | Owner | Status | Balance | Credit Score |
| :--- | :--- | :---: | :---: | :---: |
| `ACC-1001` | Alice Morgan | `Verified` | `$1,500.00` | `720` |
| `ACC-1002` | Bob Chen | `Unverified` | `$0.00` | `650` |
| `ACC-1003` | Carol Rivera | `Suspended` | `$800.00` | `680` |
| `ACC-1004` | David Patel | `Closed` | `$250.00` | `550` |

*(Any 4–8 alphanumeric password such as `pass1234` passes login validation; select **Client** for `dashboard.html` or **Administrator** for `admin.html`.)*

---

## Project Structure & Deliverables

```text
banking-system-qa-suite/
├── pom.xml
├── src/
│   ├── main/
│   │   ├── java/banking/                # Account, AccountService, ClientController, TransactionProcessor,
│   │   │                                # CreditScoreService, AccountLifecycleManager, BankingServer, JsonUtils
│   │   └── resources/web/               # 3-Page Web GUI (login.html, dashboard.html, admin.html, css/, js/)
│   └── test/java/banking/               # 9 Test Suites (219 tests total) + mutants/ (M1–M8)
└── docs/
    ├── api-contract.md                  # Shared REST API & JSON contract
    ├── defect-log.md                    # Starter-code defects (DEF-01..DEF-06)
    ├── ui-bug-list.md                   # UI & integration bug list with screenshots
    ├── screenshots/                     # 6 Selenium-captured UI evidence screenshots
    ├── coverage-report/                 # Merged JaCoCo HTML, CSV, XML & text summary
    ├── presentation/                    # Final presentation slide deck
    └── test-cases/                      # black-box-ep-bva.md, white-box-cfg.md (+ SVG CFGs),
                                         # mutation-testing-report.md, tdd-credit-score.md,
                                         # integration-testing.md, state-transition-matrix.md,
                                         # ui-manual-checklist.md
```

---

## 3-Part Team Contributions

| Part | Git Branch | Core Deliverables | Automated Tests |
| :--- | :--- | :--- | :---: |
| **Phase 0** | `main` (`v0.1-starter`) | Maven setup, starter class split, shared API contract, defect log | — |
| **Part 1** | `part1/core-testing` | Black-Box EP/BVA, White-Box CFGs + 100% JaCoCo coverage, Mutation Testing (`M1`–`M8`, 100% score) | 100 tests |
| **Part 2** | `part2/tdd-integration` | Strict TDD `CreditScoreService`, Mockito/Service/HTTP E2E integration tests, `BankingServer` | 68 tests |
| **Part 3** | `part3/gui-state-ui` | 3-Page Web GUI, `AccountLifecycleManager`, State-Based Matrix tests, Headless Chrome Selenium UI suite, UI Bug List & screenshots | 51 tests |
| **Total** | `main` | Full integrated QA suite, merged JaCoCo report, final presentation | **219 tests** |
