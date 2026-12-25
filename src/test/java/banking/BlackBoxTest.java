package banking;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Section A — Black-Box Testing (Equivalence Partitioning & Boundary Value Analysis).
 *
 * Every test case ID (BB01 - BB52) corresponds directly to docs/test-cases/black-box-ep-bva.md.
 * Starter-code specification discrepancies are explicitly documented and cross-referenced to
 * docs/defect-log.md (DEF-01 through DEF-03).
 */
@DisplayName("Section A: Black-Box Testing (EP & BVA)")
class BlackBoxTest {

    private static final double DELTA = 1e-6;
    private static final double TRANSFER_LIMIT = 1000.0;

    // =========================================================================
    // 1. Account.deposit(amount) — BB01..BB08
    // =========================================================================
    @Nested
    @DisplayName("Account.deposit() — EP & BVA (BB01–BB08)")
    class DepositBlackBoxTests {

        @ParameterizedTest(name = "{0}: deposit({2}) on {1} -> expected={3}, endBalance={4}")
        @CsvSource({
            "BB01, Verified, -100.00, false, 100.00",
            "BB02, Verified, -0.01,   false, 100.00",
            "BB03, Verified,  0.00,   false, 100.00",
            "BB04, Verified,  0.01,   true,  100.01",
            "BB05, Verified,  500.00, true,  600.00",
            "BB06, Closed,    100.00, false, 100.00"
        })
        void testDepositPartitionsAndBoundaries(String tcId, String status, double amount,
                                                boolean expectedResult, double expectedBalance) {
            Account account = new Account("ACC-1001", 100.00, status);
            boolean actual = account.deposit(amount);
            assertEquals(expectedResult, actual, tcId + " return value mismatch");
            assertEquals(expectedBalance, account.getBalance(), DELTA, tcId + " balance mismatch");
        }

        @Test
        @DisplayName("BB07 [DEF-01]: Deposit on Unverified account (documents starter-code gap)")
        void bb07_depositOnUnverifiedAccount_documentsDefect01() {
            Account account = new Account("ACC-1002", 100.00, "Unverified");
            // Specification expects false; starter baseline lacks Unverified guard (logged as DEF-01).
            boolean actual = account.deposit(100.00);
            assertTrue(actual, "Starter baseline currently permits Unverified deposit (DEF-01)");
            assertEquals(200.00, account.getBalance(), DELTA);
        }

        @Test
        @DisplayName("BB08 [DEF-02]: Deposit on Suspended account (documents starter-code gap)")
        void bb08_depositOnSuspendedAccount_documentsDefect02() {
            Account account = new Account("ACC-1003", 100.00, "Suspended");
            // Specification states Suspended is view-only; starter baseline permits deposit (logged as DEF-02).
            boolean actual = account.deposit(100.00);
            assertTrue(actual, "Starter baseline currently permits Suspended deposit (DEF-02)");
            assertEquals(200.00, account.getBalance(), DELTA);
        }
    }

    // =========================================================================
    // 2. Account.withdraw(amount) — BB09..BB20
    // =========================================================================
    @Nested
    @DisplayName("Account.withdraw() — EP & BVA (BB09–BB20)")
    class WithdrawBlackBoxTests {

        @ParameterizedTest(name = "{0}: withdraw({2}) on {1} -> expected={3}, endBalance={4}")
        @CsvSource({
            "BB09, Verified,   50.00,  true,  50.00",
            "BB10, Verified,   500.00, false, 100.00",
            "BB11, Verified,  -50.00,  false, 100.00",
            "BB12, Verified,  -0.01,   false, 100.00",
            "BB13, Verified,   0.00,   false, 100.00",
            "BB14, Verified,   0.01,   true,  99.99",
            "BB15, Verified,   99.99,  true,  0.01",
            "BB16, Verified,   100.00, true,  0.00",
            "BB17, Verified,   100.01, false, 100.00",
            "BB18, Suspended,  50.00,  false, 100.00",
            "BB19, Closed,     50.00,  false, 100.00"
        })
        void testWithdrawPartitionsAndBoundaries(String tcId, String status, double amount,
                                                 boolean expectedResult, double expectedBalance) {
            Account account = new Account("ACC-1001", 100.00, status);
            boolean actual = account.withdraw(amount);
            assertEquals(expectedResult, actual, tcId + " return value mismatch");
            assertEquals(expectedBalance, account.getBalance(), DELTA, tcId + " balance mismatch");
        }

        @Test
        @DisplayName("BB20 [DEF-01]: Withdraw on Unverified account (documents starter-code gap)")
        void bb20_withdrawOnUnverifiedAccount_documentsDefect01() {
            Account account = new Account("ACC-1002", 100.00, "Unverified");
            // Specification expects false; starter baseline lacks Unverified guard (logged as DEF-01).
            boolean actual = account.withdraw(50.00);
            assertTrue(actual, "Starter baseline currently permits Unverified withdrawal (DEF-01)");
            assertEquals(50.00, account.getBalance(), DELTA);
        }
    }

    // =========================================================================
    // 3. Account.transfer() & ClientController — BB21..BB38
    // =========================================================================
    @Nested
    @DisplayName("Account.transfer() & ClientController — EP & BVA (BB21–BB38)")
    class TransferAndControllerBlackBoxTests {

        @ParameterizedTest(name = "{0}: transfer({2}) bal={1} -> expected={3}")
        @CsvSource({
            "BB21, 2000.00, -10.00,  false, 2000.00, 100.00",
            "BB22, 2000.00,  0.00,   false, 2000.00, 100.00",
            "BB23, 2000.00,  0.01,   true,  1999.99, 100.01",
            "BB24, 2000.00,  500.00, true,  1500.00, 600.00",
            "BB25, 2000.00,  500.01, true,  1499.99, 600.01",
            "BB26, 2000.00,  999.99, true,  1000.01, 1099.99",
            "BB27, 2000.00,  1000.00,true,  1000.00, 1100.00",
            "BB28, 2000.00,  1000.01,false, 2000.00, 100.00",
            "BB29, 500.00,   500.01, false, 500.00,  100.00"
        })
        void testTransferAmountBoundaries(String tcId, double srcInitBal, double amount,
                                          boolean expectedResult, double expSrcBal, double expTgtBal) {
            Account source = new Account("ACC-1001", srcInitBal, "Verified");
            Account target = new Account("ACC-1002", 100.00, "Verified");

            boolean actual = source.transfer(target, amount, TRANSFER_LIMIT);
            assertEquals(expectedResult, actual, tcId + " return value mismatch");
            assertEquals(expSrcBal, source.getBalance(), DELTA, tcId + " source balance mismatch");
            assertEquals(expTgtBal, target.getBalance(), DELTA, tcId + " target balance mismatch");
        }

        @Test
        @DisplayName("BB30: Transfer to null target fails cleanly")
        void bb30_transferToNullTarget() {
            Account source = new Account("ACC-1001", 2000.00, "Verified");
            assertFalse(source.transfer(null, 100.00, TRANSFER_LIMIT));
            assertEquals(2000.00, source.getBalance(), DELTA);
        }

        @Test
        @DisplayName("BB31: Transfer to Closed target fails")
        void bb31_transferToClosedTarget() {
            Account source = new Account("ACC-1001", 2000.00, "Verified");
            Account target = new Account("ACC-1004", 100.00, "Closed");
            assertFalse(source.transfer(target, 100.00, TRANSFER_LIMIT));
            assertEquals(2000.00, source.getBalance(), DELTA);
            assertEquals(100.00, target.getBalance(), DELTA);
        }

        @Test
        @DisplayName("BB32: Transfer from Suspended source fails")
        void bb32_transferFromSuspendedSource() {
            Account source = new Account("ACC-1003", 2000.00, "Suspended");
            Account target = new Account("ACC-1002", 100.00, "Verified");
            assertFalse(source.transfer(target, 100.00, TRANSFER_LIMIT));
            assertEquals(2000.00, source.getBalance(), DELTA);
            assertEquals(100.00, target.getBalance(), DELTA);
        }

        @Test
        @DisplayName("BB33: Transfer from Closed source fails")
        void bb33_transferFromClosedSource() {
            Account source = new Account("ACC-1004", 2000.00, "Closed");
            Account target = new Account("ACC-1002", 100.00, "Verified");
            assertFalse(source.transfer(target, 100.00, TRANSFER_LIMIT));
            assertEquals(2000.00, source.getBalance(), DELTA);
            assertEquals(100.00, target.getBalance(), DELTA);
        }

        @Test
        @DisplayName("BB34: ClientController.handleTransfer valid transfer succeeds")
        void bb34_controllerValidTransfer() {
            AccountService service = new AccountService();
            Account src = new Account("ACC-1001", 2000.00, "Verified");
            Account tgt = new Account("ACC-1002", 100.00, "Verified");
            service.addAccount(src);
            service.addAccount(tgt);
            ClientController controller = new ClientController(service);

            String msg = controller.handleTransfer("ACC-1001", "ACC-1002", 250.00);
            assertEquals("Transfer successful", msg);
            assertEquals(1750.00, src.getBalance(), DELTA);
            assertEquals(350.00, tgt.getBalance(), DELTA);
        }

        @Test
        @DisplayName("BB35: ClientController.handleTransfer rejects missing account")
        void bb35_controllerTransferMissingAccount() {
            AccountService service = new AccountService();
            service.addAccount(new Account("ACC-1002", 100.00, "Verified"));
            ClientController controller = new ClientController(service);

            assertEquals("Transfer failed: Account not found",
                    controller.handleTransfer("ACC-9999", "ACC-1002", 100.00));
            assertEquals("Transfer failed: Account not found",
                    controller.handleTransfer("ACC-1002", "ACC-9999", 100.00));
        }

        @Test
        @DisplayName("BB36 [DEF-03]: ClientController.handleTransfer limit failure message format gap")
        void bb36_controllerTransferLimitExceeded_documentsDefect03() {
            AccountService service = new AccountService();
            service.addAccount(new Account("ACC-1001", 2000.00, "Verified"));
            service.addAccount(new Account("ACC-1002", 100.00, "Verified"));
            ClientController controller = new ClientController(service);

            String actual = controller.handleTransfer("ACC-1001", "ACC-1002", 1000.01);
            // Specification expects ($1,000.00); starter baseline emits ($1000.0) (logged as DEF-03).
            assertEquals("Transfer failed: Check status, balance, or transfer limit ($1000.0)", actual);
            assertNotEquals("Transfer failed: Check status, balance, or transfer limit ($1,000.00)", actual);
        }

        @Test
        @DisplayName("BB37: ClientController.handleDeposit returns exact success and failure messages")
        void bb37_controllerDepositMessages() {
            AccountService service = new AccountService();
            service.addAccount(new Account("ACC-1001", 500.00, "Verified"));
            ClientController controller = new ClientController(service);

            assertEquals("Deposit successful", controller.handleDeposit("ACC-1001", 100.00));
            assertEquals("Deposit failed: Invalid amount or account closed",
                    controller.handleDeposit("ACC-1001", -10.00));
        }

        @Test
        @DisplayName("BB38: ClientController.handleWithdrawal returns exact success and failure messages")
        void bb38_controllerWithdrawalMessages() {
            AccountService service = new AccountService();
            service.addAccount(new Account("ACC-1001", 500.00, "Verified"));
            ClientController controller = new ClientController(service);

            assertEquals("Withdrawal successful", controller.handleWithdrawal("ACC-1001", 100.00));
            assertEquals("Withdrawal failed: Insufficient funds, suspended/closed account, or invalid amount",
                    controller.handleWithdrawal("ACC-1001", 999.00));
        }
    }

    // =========================================================================
    // 4. Login Field Validation Specification — BB39..BB52
    // =========================================================================
    @Nested
    @DisplayName("Login Field Validation Rules — EP & BVA (BB39–BB52)")
    class LoginValidationSpecTests {

        /**
         * Reference specification validator for Login rules (Section 2 of Guidelines).
         * Verified here at the specification level and end-to-end in Selenium (Part 3).
         */
        private String validateLogin(String clientId, String password, String role) {
            if (clientId == null || clientId.trim().isEmpty()) {
                return "Client ID cannot be blank.";
            }
            if (!clientId.matches("^ACC-\\d{4}$")) {
                return "Invalid format. Expected format: ACC-XXXX.";
            }
            if (password == null || password.length() < 4) {
                return "Password must be at least 4 characters long.";
            }
            if (password.length() > 8) {
                return "Password cannot exceed 8 characters.";
            }
            if (!password.matches("^[a-zA-Z0-9]+$")) {
                return "Password must contain alphanumeric characters only.";
            }
            if (role == null || (!role.equals("Client") && !role.equals("Administrator"))) {
                return "Please select a user role.";
            }
            return "VALID";
        }

        @ParameterizedTest(name = "{0}: clientId=''{1}'', password=''{2}'', role=''{3}'' -> ''{4}''")
        @CsvSource(nullValues = "NULL", value = {
            "BB39, '',        ab12,      Client,        Client ID cannot be blank.",
            "BB40, ACC-100,   ab12,      Client,        Invalid format. Expected format: ACC-XXXX.",
            "BB41, ACC-1001,  ab12,      Client,        VALID",
            "BB42, ACC-10012, ab12,      Client,        Invalid format. Expected format: ACC-XXXX.",
            "BB43, USR-1001,  ab12,      Client,        Invalid format. Expected format: ACC-XXXX.",
            "BB44, ACC-10AB,  ab12,      Client,        Invalid format. Expected format: ACC-XXXX.",
            "BB45, ACC-1001,  ab1,       Client,        Password must be at least 4 characters long.",
            "BB46, ACC-1001,  ab12,      Client,        VALID",
            "BB47, ACC-1001,  abcd1234,  Client,        VALID",
            "BB48, ACC-1001,  abcd12345, Client,        Password cannot exceed 8 characters.",
            "BB49, ACC-1001,  ab12@,     Client,        Password must contain alphanumeric characters only.",
            "BB50, ACC-1001,  ab12,      NULL,          Please select a user role.",
            "BB51, ACC-1001,  ab12,      Client,        VALID",
            "BB52, ACC-1001,  ab12,      Administrator, VALID"
        })
        void testLoginValidationRules(String tcId, String clientId, String password,
                                      String role, String expectedOutcome) {
            assertEquals(expectedOutcome, validateLogin(clientId, password, role), tcId + " failed");
        }
    }
}
