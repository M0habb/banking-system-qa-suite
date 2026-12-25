package banking;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Part 2 — Top-Down Integration Testing with Mockito.
 *
 * Verifies ClientController orchestration against mocked AccountService and CreditScoreService
 * collaborators (stubbing, interaction verification, short-circuiting, and error propagation).
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("Part 2 Integration: ClientController with Mockito")
class ClientControllerMockitoIntegrationTest {

    private static final Clock FIXED_CLOCK =
            Clock.fixed(Instant.parse("2026-12-25T10:00:00Z"), ZoneOffset.UTC);

    @Mock
    private AccountService accountService;

    @Mock
    private CreditScoreService creditScoreService;

    private ClientController controller;

    @BeforeEach
    void setUp() {
        controller = new ClientController(accountService, creditScoreService, FIXED_CLOCK);
    }

    @Nested
    @DisplayName("Deposit & Withdrawal Orchestration (INT-M01..INT-M06)")
    class DepositAndWithdrawalTests {

        @Test
        @DisplayName("INT-M01: handleDeposit delegates to AccountService and returns success")
        void depositDelegatesToAccountService() {
            when(accountService.processDeposit("ACC-1001", 250.0)).thenReturn(true);

            String result = controller.handleDeposit("ACC-1001", 250.0);

            assertEquals("Deposit successful", result);
            verify(accountService, times(1)).processDeposit("ACC-1001", 250.0);
            verifyNoInteractions(creditScoreService);
        }

        @Test
        @DisplayName("INT-M02: handleDeposit returns failure message when service rejects")
        void depositFailureMessage() {
            when(accountService.processDeposit("ACC-1004", 100.0)).thenReturn(false);

            String result = controller.handleDeposit("ACC-1004", 100.0);

            assertEquals("Deposit failed: Invalid amount or account closed", result);
            verify(accountService).processDeposit("ACC-1004", 100.0);
        }

        @Test
        @DisplayName("INT-M03: credit-checked withdrawal short-circuits when CreditScoreService denies")
        void withdrawalDeniedByCreditScoreNeverCallsAccountService() {
            when(creditScoreService.evaluate(600.0, 550)).thenReturn(
                    new CreditScoreService.CreditCheckResult(false, CreditScoreService.DENIED_MESSAGE));

            String result = controller.handleWithdrawal("ACC-1001", 600.0, 550);

            assertEquals(CreditScoreService.DENIED_MESSAGE, result);
            verify(creditScoreService).evaluate(600.0, 550);
            verify(accountService, never()).processWithdrawal(anyString(), anyDouble());
        }

        @Test
        @DisplayName("INT-M04: credit-checked withdrawal proceeds to AccountService when approved")
        void withdrawalApprovedCallsAccountService() {
            when(creditScoreService.evaluate(600.0, 720)).thenReturn(
                    new CreditScoreService.CreditCheckResult(true, CreditScoreService.APPROVED_MESSAGE));
            when(accountService.processWithdrawal("ACC-1001", 600.0)).thenReturn(true);

            String result = controller.handleWithdrawal("ACC-1001", 600.0, 720);

            assertEquals("Withdrawal successful", result);
            verify(creditScoreService).evaluate(600.0, 720);
            verify(accountService).processWithdrawal("ACC-1001", 600.0);
        }

        @Test
        @DisplayName("INT-M05: credit-checked withdrawal propagates IllegalArgumentException for invalid score")
        void withdrawalInvalidCreditScorePropagatesException() {
            when(creditScoreService.evaluate(100.0, 200))
                    .thenThrow(new IllegalArgumentException(CreditScoreService.INVALID_SCORE_MESSAGE));

            IllegalArgumentException ex = assertThrows(
                    IllegalArgumentException.class,
                    () -> controller.handleWithdrawal("ACC-1001", 100.0, 200)
            );
            assertEquals(CreditScoreService.INVALID_SCORE_MESSAGE, ex.getMessage());
            verify(accountService, never()).processWithdrawal(anyString(), anyDouble());
        }

        @Test
        @DisplayName("INT-M06: credit-checked withdrawal returns failure when service rejects after approval")
        void withdrawalApprovedButServiceFails() {
            when(creditScoreService.evaluate(400.0, 700)).thenReturn(
                    new CreditScoreService.CreditCheckResult(true, CreditScoreService.APPROVED_MESSAGE));
            when(accountService.processWithdrawal("ACC-1003", 400.0)).thenReturn(false);

            String result = controller.handleWithdrawal("ACC-1003", 400.0, 700);

            assertEquals("Withdrawal failed: Insufficient funds, suspended/closed account, or invalid amount", result);
            verify(accountService).processWithdrawal("ACC-1003", 400.0);
        }
    }

    @Nested
    @DisplayName("Transfer & Daily Limit Orchestration (INT-M07..INT-M11)")
    class TransferOrchestrationTests {

        @Test
        @DisplayName("INT-M07: credit-checked transfer short-circuits when credit score denied")
        void transferDeniedByCreditScoreNeverLooksUpAccounts() {
            when(creditScoreService.evaluate(750.0, 580)).thenReturn(
                    new CreditScoreService.CreditCheckResult(false, CreditScoreService.DENIED_MESSAGE));

            String result = controller.handleTransfer("ACC-1001", "ACC-1002", 750.0, 580);

            assertEquals(CreditScoreService.DENIED_MESSAGE, result);
            verify(creditScoreService).evaluate(750.0, 580);
            verify(accountService, never()).findAccount(anyString());
        }

        @Test
        @DisplayName("INT-M08: transfer returns account not found when source or target missing")
        void transferMissingAccounts() {
            when(accountService.findAccount("ACC-9999")).thenReturn(null);
            when(accountService.findAccount("ACC-1002")).thenReturn(new Account("ACC-1002", 100.0, "Verified"));

            assertEquals("Transfer failed: Account not found",
                    controller.handleTransfer("ACC-9999", "ACC-1002", 100.0));
        }

        @Test
        @DisplayName("INT-M09: transfer passes remaining daily limit to Account.transfer (DEF-04)")
        void transferTracksCumulativeDailyLimit() {
            Account source = spy(new Account("ACC-1001", 2000.0, "Verified"));
            Account target = new Account("ACC-1002", 100.0, "Verified");
            when(accountService.findAccount("ACC-1001")).thenReturn(source);
            when(accountService.findAccount("ACC-1002")).thenReturn(target);

            assertEquals("Transfer successful", controller.handleTransfer("ACC-1001", "ACC-1002", 600.0));
            assertEquals("Transfer failed: Check status, balance, or transfer limit ($1,000.00)",
                    controller.handleTransfer("ACC-1001", "ACC-1002", 500.0));

            verify(source).transfer(target, 600.0, 1000.0);
            verify(source).transfer(target, 500.0, 400.0);
            assertEquals(600.0, controller.getDailyTransferredAmount("ACC-1001"), 1e-6);
        }

        @Test
        @DisplayName("INT-M10: credit-checked transfer succeeds when approved and updates daily total")
        void creditCheckedTransferSucceeds() {
            Account source = new Account("ACC-1001", 1500.0, "Verified");
            Account target = new Account("ACC-1002", 0.0, "Verified");
            when(creditScoreService.evaluate(600.0, 720)).thenReturn(
                    new CreditScoreService.CreditCheckResult(true, CreditScoreService.APPROVED_MESSAGE));
            when(accountService.findAccount("ACC-1001")).thenReturn(source);
            when(accountService.findAccount("ACC-1002")).thenReturn(target);

            String result = controller.handleTransfer("ACC-1001", "ACC-1002", 600.0, 720);

            assertEquals("Transfer successful", result);
            assertEquals(900.0, source.getBalance(), 1e-6);
            assertEquals(600.0, target.getBalance(), 1e-6);
            verify(creditScoreService).evaluate(600.0, 720);
        }

        @Test
        @DisplayName("INT-M11: invalid credit score in transfer throws IllegalArgumentException")
        void creditCheckedTransferInvalidScoreThrows() {
            when(creditScoreService.evaluate(200.0, 900))
                    .thenThrow(new IllegalArgumentException(CreditScoreService.INVALID_SCORE_MESSAGE));

            assertThrows(IllegalArgumentException.class,
                    () -> controller.handleTransfer("ACC-1001", "ACC-1002", 200.0, 900));
            verify(accountService, never()).findAccount(anyString());
        }
    }
}
