package banking;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Part 2 — Bottom-Up Real-Collaborator Integration Tests.
 *
 * Wires real ClientController -> AccountService -> Account -> CreditScoreService (no mocks)
 * to validate end-to-end state consistency, daily limit rollovers, and credit-score enforcement.
 */
@DisplayName("Part 2 Integration: Service & Controller End-to-End (Real Collaborators)")
class BankingServiceIntegrationTest {

    private static final double DELTA = 1e-6;

    private MutableClock clock;
    private AccountService accountService;
    private CreditScoreService creditScoreService;
    private ClientController controller;
    private Account alice;
    private Account bob;

    private static final class MutableClock extends Clock {
        private Instant current;

        MutableClock(Instant initial) {
            this.current = initial;
        }

        void setInstant(Instant next) {
            this.current = next;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return current;
        }
    }

    @BeforeEach
    void setUp() {
        clock = new MutableClock(Instant.parse("2026-12-25T09:00:00Z"));
        accountService = new AccountService();
        creditScoreService = new CreditScoreService();
        controller = new ClientController(accountService, creditScoreService, clock);

        alice = new Account("ACC-1001", 1500.00, "Verified");
        bob = new Account("ACC-1002", 200.00, "Verified");
        accountService.addAccount(alice);
        accountService.addAccount(bob);
    }

    @Test
    @DisplayName("INT-S01: Multi-step deposit -> withdraw -> transfer preserves total balance invariant")
    void multiStepWorkflowPreservesBalances() {
        double initialTotal = alice.getBalance() + bob.getBalance();

        assertEquals("Deposit successful", controller.handleDeposit("ACC-1001", 500.00));
        assertEquals("Withdrawal successful", controller.handleWithdrawal("ACC-1001", 200.00, 720));
        assertEquals("Transfer successful", controller.handleTransfer("ACC-1001", "ACC-1002", 300.00, 720));

        assertEquals(1500.00, alice.getBalance(), DELTA);
        assertEquals(500.00, bob.getBalance(), DELTA);
        assertEquals(initialTotal + 500.00 - 200.00, alice.getBalance() + bob.getBalance(), DELTA);
    }

    @Test
    @DisplayName("INT-S02 [DEF-04]: Cumulative daily transfer limit blocks same-day excess and resets next day")
    void cumulativeDailyTransferLimitAndNextDayReset() {
        assertEquals("Transfer successful", controller.handleTransfer("ACC-1001", "ACC-1002", 600.00, 720));
        assertEquals("Transfer successful", controller.handleTransfer("ACC-1001", "ACC-1002", 400.00, 720));

        // $1,000.00 already transferred today; even $0.01 must fail with exact DEF-03 string
        String blocked = controller.handleTransfer("ACC-1001", "ACC-1002", 0.01, 720);
        assertEquals("Transfer failed: Check status, balance, or transfer limit ($1,000.00)", blocked);
        assertEquals(500.00, alice.getBalance(), DELTA);
        assertEquals(1200.00, bob.getBalance(), DELTA);

        // Advance clock to next UTC calendar day -> limit resets
        clock.setInstant(Instant.parse("2026-12-26T00:01:00Z"));
        assertEquals("Transfer successful", controller.handleTransfer("ACC-1001", "ACC-1002", 250.00, 720));
        assertEquals(250.00, alice.getBalance(), DELTA);
        assertEquals(1450.00, bob.getBalance(), DELTA);
    }

    @Test
    @DisplayName("INT-S03: High-value withdrawal denied for score < 600 leaves balance untouched")
    void highValueWithdrawalDeniedForLowCreditScore() {
        String msg = controller.handleWithdrawal("ACC-1001", 500.01, 599);
        assertEquals("Transaction denied: Credit score below 600 threshold for high-value requests.", msg);
        assertEquals(1500.00, alice.getBalance(), DELTA);

        // Exactly $500.00 is NOT high-value -> allowed even with score 599
        assertEquals("Withdrawal successful", controller.handleWithdrawal("ACC-1001", 500.00, 599));
        assertEquals(1000.00, alice.getBalance(), DELTA);
    }

    @Test
    @DisplayName("INT-S04: High-value transfer denied for score < 600 does not consume daily limit")
    void highValueTransferDeniedDoesNotConsumeDailyLimit() {
        String denied = controller.handleTransfer("ACC-1001", "ACC-1002", 600.00, 550);
        assertEquals("Transaction denied: Credit score below 600 threshold for high-value requests.", denied);
        assertEquals(0.0, controller.getDailyTransferredAmount("ACC-1001"), DELTA);
        assertEquals(1500.00, alice.getBalance(), DELTA);
        assertEquals(200.00, bob.getBalance(), DELTA);

        // With valid high score (>= 600), full $1,000.00 daily limit is still available
        assertEquals("Transfer successful", controller.handleTransfer("ACC-1001", "ACC-1002", 1000.00, 600));
        assertEquals(500.00, alice.getBalance(), DELTA);
        assertEquals(1200.00, bob.getBalance(), DELTA);
    }

    @Test
    @DisplayName("INT-S05: Out-of-range credit score throws exact exception and preserves state")
    void invalidCreditScoreThrowsAndPreservesState() {
        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> controller.handleTransfer("ACC-1001", "ACC-1002", 100.00, 851)
        );
        assertEquals("Invalid credit score. Score must be between 300 and 850.", ex.getMessage());
        assertEquals(1500.00, alice.getBalance(), DELTA);
        assertEquals(200.00, bob.getBalance(), DELTA);
    }

    @Test
    @DisplayName("INT-S06: AccountService.getAllAccounts exposes registered accounts")
    void accountServiceListsAllAccounts() {
        assertEquals(2, accountService.getAllAccounts().size());
        assertEquals("ACC-1001", accountService.getAllAccounts().get(0).getAccountNumber());
    }
}
