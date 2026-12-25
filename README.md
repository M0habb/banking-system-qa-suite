# Banking System QA Suite (CSE341 / CSE338 / CSE225 — Fall 2026)

Comprehensive Software Testing, Verification, and Validation suite for the Banking System term project.

## Tech Stack

* **Language:** Java 17+
* **Build Tool:** Apache Maven 3.9+ (with Maven Wrapper `./mvnw` / `mvnw.cmd`)
* **Testing Frameworks:** JUnit 5, Mockito, Selenium WebDriver
* **Coverage:** JaCoCo (`jacoco-maven-plugin` 0.8.16)

## Project Structure

```text
banking-system-qa-suite/
├── pom.xml
├── src/
│   ├── main/
│   │   ├── java/banking/          # Core Banking System classes
│   │   └── resources/web/         # 3-Page Web GUI (Part 3)
│   └── test/
│       └── java/banking/          # Automated JUnit 5, Mockito, Mutation & Selenium tests
└── docs/
    ├── api-contract.md            # Shared REST API contract (Part 2 <-> Part 3)
    ├── defect-log.md              # Starter-code & discovered defects log
    ├── test-cases/                # Structured EP/BVA, CFG, Mutation, State, Integration, UI docs
    └── coverage-report/           # JaCoCo HTML, CSV, XML, and text coverage summaries
```

## Quick Start

```bash
# Run all tests and generate JaCoCo coverage report
mvn clean test jacoco:report
# Or using the Maven wrapper:
./mvnw clean test jacoco:report

# Run fast unit tests only (skipping @Tag("ui") Selenium tests)
mvn test -Punit-only
```

## 3-Part Team Workflow

| Part | Branch | Scope |
| :--- | :--- | :--- |
| **Phase 0** | `main` (`v0.1-starter`) | Maven setup, starter class split, shared API contract |
| **Part 1** | `part1/core-testing` | Black-Box (EP/BVA), White-Box (CFGs + 100% JaCoCo coverage), Mutation Testing (Tasks 1–4) |
| **Part 2** | `part2/tdd-integration` | Strict TDD Credit Score Check, Integration Testing (Mockito + E2E), `BankingServer` |
| **Part 3** | `part3/gui-state-ui` | 3-Page Web GUI, State-Based Testing, Selenium WebDriver UI Suite & Bug List |
