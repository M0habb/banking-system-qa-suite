package banking;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Mutation Testing — Task 1: Original JUnit Test Suite (4 Marks).
 *
 * Exercises Account.deposit() and Account.withdraw() across all mandatory Task 1 cases:
 *  - Valid deposit and valid withdrawal
 *  - Zero (0) and negative (-100) deposit
 *  - Withdrawal greater than available balance
 *  - Withdrawal from a Suspended account
 *  - Deposit and withdrawal from a Closed account
 *  - Withdrawal equal to available balance
 *  - Explicit balance verification (assertEquals) after every single operation
 *
 * Maps 1:1 to Table 1 in docs/test-cases/mutation-testing-report.md (MT01–MT10).
 */
@DisplayName("Mutation Testing — Task 1: Original Account Test Suite")
class MutationOriginalTest {

    private static final double DELTA = 1e-6;

    @Test
    @DisplayName("MT01: Valid deposit credits account balance")
    void mt01_validDeposit() {
        Account account = new Account("ACC-1001", 200.0, "Verified");
        boolean result = account.deposit(100.0);
        assertTrue(result, "Valid deposit must return true");
        assertEquals(300.0, account.getBalance(), DELTA, "Balance must increase from 200.0 to 300.0");
    }

    @Test
    @DisplayName("MT02: Valid withdrawal debits account balance")
    void mt02_validWithdrawal() {
        Account account = new Account("ACC-1001", 200.0, "Verified");
        boolean result = account.withdraw(50.0);
        assertTrue(result, "Valid withdrawal must return true");
        assertEquals(150.0, account.getBalance(), DELTA, "Balance must decrease from 200.0 to 150.0");
    }

    @Test
    @DisplayName("MT03: Zero deposit is rejected and balance stays unchanged")
    void mt03_zeroDeposit() {
        Account account = new Account("ACC-1001", 200.0, "Verified");
        boolean result = account.deposit(0.0);
        assertFalse(result, "Zero deposit must return false");
        assertEquals(200.0, account.getBalance(), DELTA, "Balance must remain 200.0");
    }

    @Test
    @DisplayName("MT04: Negative deposit is rejected and balance stays unchanged")
    void mt04_negativeDeposit() {
        Account account = new Account("ACC-1001", 200.0, "Verified");
        boolean result = account.deposit(-100.0);
        assertFalse(result, "Negative deposit must return false");
        assertEquals(200.0, account.getBalance(), DELTA, "Balance must remain 200.0");
    }

    @Test
    @DisplayName("MT05: Withdrawal greater than available balance is rejected")
    void mt05_withdrawalGreaterThanBalance() {
        Account account = new Account("ACC-1001", 200.0, "Verified");
        boolean result = account.withdraw(250.0);
        assertFalse(result, "Overdraft withdrawal must return false");
        assertEquals(200.0, account.getBalance(), DELTA, "Balance must remain 200.0");
    }

    @Test
    @DisplayName("MT06: Withdrawal from a Suspended account is rejected")
    void mt06_withdrawalFromSuspendedAccount() {
        Account account = new Account("ACC-1003", 200.0, "Suspended");
        boolean result = account.withdraw(50.0);
        assertFalse(result, "Suspended withdrawal must return false");
        assertEquals(200.0, account.getBalance(), DELTA, "Balance must remain 200.0");
    }

    @Test
    @DisplayName("MT07: Deposit into a Closed account is rejected")
    void mt07_depositIntoClosedAccount() {
        Account account = new Account("ACC-1004", 200.0, "Closed");
        boolean result = account.deposit(100.0);
        assertFalse(result, "Closed deposit must return false");
        assertEquals(200.0, account.getBalance(), DELTA, "Balance must remain 200.0");
    }

    @Test
    @DisplayName("MT08: Withdrawal from a Closed account is rejected")
    void mt08_withdrawalFromClosedAccount() {
        Account account = new Account("ACC-1004", 200.0, "Closed");
        boolean result = account.withdraw(50.0);
        assertFalse(result, "Closed withdrawal must return false");
        assertEquals(200.0, account.getBalance(), DELTA, "Balance must remain 200.0");
    }

    @Test
    @DisplayName("MT09: Withdrawal equal to exact available balance succeeds and zeroes balance")
    void mt09_withdrawalEqualToBalance() {
        Account account = new Account("ACC-1001", 200.0, "Verified");
        boolean result = account.withdraw(200.0);
        assertTrue(result, "Exact-balance withdrawal must return true");
        assertEquals(0.0, account.getBalance(), DELTA, "Balance must reach exactly 0.0");
    }

    @Test
    @DisplayName("MT10: Zero and negative withdrawals are rejected and balance stays unchanged")
    void mt10_zeroAndNegativeWithdrawals() {
        Account account = new Account("ACC-1001", 200.0, "Verified");
        assertFalse(account.withdraw(0.0), "Zero withdrawal must return false");
        assertEquals(200.0, account.getBalance(), DELTA, "Balance must remain 200.0 after 0.0 withdraw");

        assertFalse(account.withdraw(-50.0), "Negative withdrawal must return false");
        assertEquals(200.0, account.getBalance(), DELTA, "Balance must remain 200.0 after -50.0 withdraw");
    }
}
