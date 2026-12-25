# Section C — Manual UI Testing Checklist

**Owner:** Part 3 (`part3/gui-state-ui`)  
**Application Under Test:** `login.html`, `dashboard.html`, `admin.html` served by `BankingServer` (`http://localhost:8080`)  
**Automated Companion:** `src/test/java/banking/SeleniumUITest.java`

---

## 1. Login Page (`login.html`)

| Check ID | UI Element / Scenario | Test Input / Action | Expected Behavior | Status |
| :--- | :--- | :--- | :--- | :---: |
| `MUI-01` | Blank Client ID | `clientId=""`, `password="pass1234"`, `role=Client` | Displays `'Client ID cannot be blank.'`; stays on `login.html`. | Pass |
| `MUI-02` | Invalid Client ID format | `clientId="ACC-100"` or `"USR-1001"` | Displays `'Invalid format. Expected format: ACC-XXXX.'`; blocks navigation. | Pass |
| `MUI-03` | Short password (`< 4` chars) | `clientId="ACC-1001"`, `password="ab1"`, `role=Client` | Displays `'Password must be at least 4 characters long.'`. | Pass |
| `MUI-04` | Long password (`> 8` chars) | `clientId="ACC-1001"`, `password="abcd12345"`, `role=Client` | Displays `'Password cannot exceed 8 characters.'`. | Pass |
| `MUI-05` | Non-alphanumeric password | `clientId="ACC-1001"`, `password="ab12@"`, `role=Client` | Displays `'Password must contain alphanumeric characters only.'`. | Pass |
| `MUI-06` | Unselected role | Valid Client ID & password, no radio button selected | Displays `'Please select a user role.'`. | Pass |
| `MUI-07` | Valid Client login | `ACC-1001`, `pass1234`, `Client` | Redirects to `/dashboard.html?account=ACC-1001`. | Pass |
| `MUI-08` | Valid Administrator login | `ACC-1001`, `adm1`, `Administrator` | Redirects to `/admin.html`. | Pass |

---

## 2. Client Dashboard (`dashboard.html`)

| Check ID | UI Element / Scenario | Test Input / Action | Expected Behavior | Status |
| :--- | :--- | :--- | :--- | :---: |
| `MUI-09` | Verified account summary & badge | Open `/dashboard.html?account=ACC-1001` | Green `Verified` badge (`status-verified`), balance formatted `$1,500.00`, all 4 buttons enabled. | Pass |
| `MUI-10` | Suspended account restrictions | Open `/dashboard.html?account=ACC-1003` | Orange `Suspended` badge (`status-suspended`), `Withdraw` & `Transfer` disabled, `View Statement` enabled. | Pass |
| `MUI-11` | Closed account restrictions | Open `/dashboard.html?account=ACC-1004` | Red `Closed` badge (`status-closed`), `Deposit`, `Withdraw`, and `Transfer` all disabled. | Pass |
| `MUI-12` | Unverified account restrictions | Open `/dashboard.html?account=ACC-1002` | Neutral gray `Unverified` badge (`status-unverified`), all transaction & statement buttons disabled. | Pass |
| `MUI-13` | Inline validation (negative / zero / text) | Enter `-50`, `0`, or `abc` and click `Deposit` | Inline red alert displays exact validation message; balance unchanged. | Pass |
| `MUI-14` | Valid deposit & live DOM update | Enter `250` on `ACC-1001`, click `Deposit` | Balance updates immediately to `$1,750.00`; green toast `'Deposit successful'` appears. | Pass |
| `MUI-15` | High-value credit score check | Attempt withdrawal/transfer `> $500.00` with score `< 600` | Red toast displays `'Transaction denied: Credit score below 600 threshold for high-value requests.'`. | Pass |
| `MUI-16` | View Statement toggle | Click `View Statement` after a deposit | Statement table expands showing timestamp, `DEPOSIT`, `$250.00`, `$1,750.00`. | Pass |

---

## 3. Admin Console (`admin.html`)

| Check ID | UI Element / Scenario | Test Input / Action | Expected Behavior | Status |
| :--- | :--- | :--- | :--- | :---: |
| `MUI-17` | Account table rendering | Open `/admin.html` | Lists all 4 seeded accounts (`ACC-1001`..`ACC-1004`) with name, formatted balance, styled status badge, and 5 action buttons. | Pass |
| `MUI-18` | State-based button disabling | Inspect action buttons per row | Only legal transitions per state are enabled; `Closed` (`ACC-1004`) has all 5 buttons disabled. | Pass |
| `MUI-19` | Suspend transition & Audit Log | Click `Suspend` on `ACC-1001` | Row badge changes immediately to orange `Suspended`; Audit Log appends `ACC-1001 | Violation | Verified -> Suspended`. | Pass |
| `MUI-20` | Cross-page state synchronization | Open `/dashboard.html?account=ACC-1001` right after suspending | Dashboard shows orange `Suspended` badge with `Withdraw` and `Transfer` disabled. | Pass |
| `MUI-21` | Appeal recovery transition | Click `Appeal` on suspended `ACC-1001` | Row badge returns to green `Verified`; Audit Log appends `Appeal | Suspended -> Verified`. | Pass |
| `MUI-22` | Responsive layout & contrast | Resize viewport to `1280x900` and `768x900` | Cards, summary grid, and action buttons wrap cleanly without overlap or horizontal clipping. | Pass |
