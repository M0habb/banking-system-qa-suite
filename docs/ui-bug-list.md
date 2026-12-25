# Section C — UI Bug List & Visual Verification Report

**Owner:** Part 3 (`part3/gui-state-ui`)  
**Test Environment:** Headless Chrome via Selenium WebDriver (`SeleniumUITest.java`) against `BankingServer` (`http://localhost:8080`)  
**Screenshots Directory:** `docs/screenshots/`

---

## Discovered UI & Integration Defects

* **UI-BUG-01 (High — Resolved):** **Unverified accounts allowed backend transactions when bypassing disabled UI buttons**
  * **Location:** `BankingServer.java` (`/api/transactions/deposit`, `/withdraw`, `/transfer`) & `dashboard.html` (`ACC-1002`)
  * **Steps to Reproduce:** Log in as `ACC-1002` (`Unverified`), or issue a direct `POST /api/transactions/deposit` with `{ "accountNumber": "ACC-1002", "amount": 100.0 }`.
  * **Expected Result:** UI disables all transaction buttons for `Unverified`, and backend rejects any programmatic bypass with HTTP `400`.
  * **Actual Result (Before Fix):** Starter `Account.deposit()` lacked an `Unverified` guard (`DEF-01`), so bypassing the disabled button succeeded on the backend.
  * **Resolution:** Added explicit `Unverified` state guards in `AccountLifecycleManager` and `BankingServer` while keeping all buttons disabled in `dashboard.js`.

* **UI-BUG-02 (Medium — Resolved):** **Browser native `type="number"` input silently swallowed non-numeric text (`abc`)**
  * **Location:** `dashboard.html` (`#amountInput`)
  * **Steps to Reproduce:** Type `"abc"` into the transaction amount field and click `Deposit`.
  * **Expected Result:** Inline validation displays `'Amount must be a valid numeric value.'`.
  * **Actual Result (Before Fix):** HTML5 `<input type="number">` cleared the non-numeric characters into an empty string, triggering the blank-field message instead of the non-numeric error.
  * **Resolution:** Switched `#amountInput` to `type="text"` with explicit `Number.isFinite()` validation in `dashboard.js` so negative, zero, blank, and non-numeric inputs each produce accurate inline messages.
  * **Evidence:**  
    ![Dashboard Inline Validation](screenshots/05-dashboard-inline-validation.png)

* **UI-BUG-03 (High — Resolved):** **Admin `Close` transition was permitted from `Unverified` state via `BankingServer` instead of requiring `AdminReject`**
  * **Location:** `BankingServer.java` (`applyStateTransition`) & `admin.html`
  * **Steps to Reproduce:** Submit `POST /api/admin/transition` with `{ "accountNumber": "ACC-1002", "trigger": "AdminClose" }` while `ACC-1002` is `Unverified`.
  * **Expected Result:** Per the state matrix, `Unverified` only permits `AdminVerify` (`→ Verified`) and `AdminReject` (`→ Closed`); `AdminClose` must be disabled in UI and rejected (`400`) by the backend.
  * **Actual Result (Before Fix):** `BankingServer` blindly set status to `Closed` on `AdminClose` regardless of whether the account was `Unverified`.
  * **Resolution:** Delegated `BankingServer.applyStateTransition()` to `AccountLifecycleManager.transition()` and matched `ALLOWED_TRANSITIONS` in `admin.js`.

* **UI-BUG-04 (Low — Resolved):** **Login form allowed HTML5 native tooltip bubbles instead of exact specification error strings**
  * **Location:** `login.html` (`#loginForm`)
  * **Steps to Reproduce:** Leave Client ID blank and click `Login`.
  * **Expected Result:** Render `'Client ID cannot be blank.'` inside `#errorMsg`.
  * **Actual Result (Before Fix):** Browser native `required` attribute intercepted submission with a browser-specific popup instead of rendering the specification message in `#errorMsg`.
  * **Resolution:** Added `novalidate` on `#loginForm` and implemented exact specification validation in `login.js` + `BankingServer.validateLoginFields()`.
  * **Evidence:**  
    ![Login Validation Error](screenshots/01-login-validation-error.png)

---

## Automated UI Evidence Gallery (Captured via Selenium `TakesScreenshot`)

* **Login Validation Error (`login.html`):**  
  ![Login Validation Error](screenshots/01-login-validation-error.png)
* **Verified Client Dashboard (`dashboard.html?account=ACC-1001`) — Green Badge & Live Deposit Update:**  
  ![Verified Dashboard](screenshots/02-dashboard-verified.png)
* **Suspended Client Dashboard (`dashboard.html?account=ACC-1003`) — Orange Badge & Disabled Withdraw/Transfer:**  
  ![Suspended Dashboard](screenshots/03-dashboard-suspended.png)
* **Closed Client Dashboard (`dashboard.html?account=ACC-1004`) — Red Badge & All Transactions Disabled:**  
  ![Closed Dashboard](screenshots/04-dashboard-closed.png)
* **Admin Console (`admin.html`) — Live Suspend Transition & Audit Log Entry:**  
  ![Admin Console Audit Log](screenshots/06-admin-console-audit-log.png)
