package banking;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Section D — State-Based Testing (Complete State Transition &amp; Feature Access Matrices).
 *
 * Every Test Case ID (ST01–ST25, FA01–FA16, LS01–LS03) maps directly to
 * {@code docs/test-cases/state-transition-matrix.md}.
 */
@DisplayName("Section D: State-Based Testing (Lifecycle & Feature Access)")
class StateTransitionTest {

    private static final double DELTA = 1e-6;
    private AccountLifecycleManager manager;

    @BeforeEach
    void setUp() {
        manager = new AccountLifecycleManager();
    }

    // =========================================================================
    // 1. Initial Registration Transition (ST01–ST04)
    // =========================================================================
    @Nested
    @DisplayName("Initial Registration ([Initial] + Register -> Unverified)")
    class RegistrationTests {

        @Test
        @DisplayName("ST01: Valid onboarding data creates an Unverified account")
        void st01_validRegistrationCreatesUnverified() {
            Account account = manager.register("ACC-2001", 0.0, true);
            assertNotNull(account);
            assertEquals("ACC-2001", account.getAccountNumber());
            assertEquals(AccountLifecycleManager.STATE_UNVERIFIED, account.getStatus());
            assertEquals(0.0, account.getBalance(), DELTA);
        }

        @Test
        @DisplayName("ST02: Invalid onboarding data rejects registration")
        void st02_invalidOnboardingRejected() {
            assertThrows(IllegalArgumentException.class,
                    () -> manager.register("ACC-2002", 0.0, false));
        }

        @Test
        @DisplayName("ST03: Malformed account number rejects registration")
        void st03_malformedAccountNumberRejected() {
            assertThrows(IllegalArgumentException.class,
                    () -> manager.register("USR-2002", 0.0, true));
        }

        @Test
        @DisplayName("ST04: Negative opening balance rejects registration")
        void st04_negativeInitialBalanceRejected() {
            assertThrows(IllegalArgumentException.class,
                    () -> manager.register("ACC-2003", -10.0, true));
        }
    }

    // =========================================================================
    // 2. Valid State Transitions (ST05–ST10)
    // =========================================================================
    @Nested
    @DisplayName("Valid State Transitions (ST05–ST10)")
    class ValidTransitionsTests {

        @ParameterizedTest(name = "{0}: {1} + {2} -> {3}")
        @CsvSource({
            "ST05, Unverified, AdminVerify, Verified",
            "ST06, Unverified, AdminReject, Closed",
            "ST07, Verified,   Violation,   Suspended",
            "ST08, Verified,   AdminClose,  Closed",
            "ST09, Suspended,  Appeal,      Verified",
            "ST10, Suspended,  AdminClose,  Closed"
        })
        void validTransitionSucceeds(String tcId, String startState, String trigger, String expectedState) {
            Account account = new Account("ACC-3001", 500.0, startState);
            assertTrue(manager.isTransitionAllowed(startState, trigger), tcId + " should be allowed");
            assertTrue(manager.transition(account, trigger), tcId + " transition() must return true");
            assertEquals(expectedState, account.getStatus(), tcId + " resulting state mismatch");
        }
    }

    // =========================================================================
    // 3. Illegal State Transitions & Terminal Closed Guard (ST11–ST25)
    // =========================================================================
    @Nested
    @DisplayName("Illegal Transitions & Terminal State Enforcement (ST11–ST25)")
    class IllegalTransitionsTests {

        @ParameterizedTest(name = "{0}: {1} + {2} -> blocked (stays {1})")
        @CsvSource({
            "ST11, Unverified, Violation",
            "ST12, Unverified, Appeal",
            "ST13, Unverified, AdminClose",
            "ST14, Verified,   AdminVerify",
            "ST15, Verified,   AdminReject",
            "ST16, Verified,   Appeal",
            "ST17, Suspended,  AdminVerify",
            "ST18, Suspended,  AdminReject",
            "ST19, Suspended,  Violation",
            "ST20, Closed,     AdminVerify",
            "ST21, Closed,     AdminReject",
            "ST22, Closed,     Violation",
            "ST23, Closed,     Appeal",
            "ST24, Closed,     AdminClose",
            "ST25, Verified,   UnknownTrigger"
        })
        void illegalTransitionIsBlocked(String tcId, String startState, String trigger) {
            Account account = new Account("ACC-3002", 500.0, startState);
            assertFalse(manager.isTransitionAllowed(startState, trigger), tcId + " must not be allowed");
            assertFalse(manager.transition(account, trigger), tcId + " transition() must return false");
            assertEquals(startState, account.getStatus(), tcId + " must remain in original state");
        }

        @Test
        @DisplayName("Null account or null trigger safely returns false")
        void nullGuardsReturnFalse() {
            Account account = new Account("ACC-3003", 100.0, "Verified");
            assertFalse(manager.transition(null, "Violation"));
            assertFalse(manager.transition(account, null));
            assertFalse(manager.isTransitionAllowed(null, "Violation"));
            assertTrue(manager.getAllowedTriggers("Closed").isEmpty());
            assertTrue(manager.getAllowedTriggers(null).isEmpty());
        }
    }

    // =========================================================================
    // 4. State-Dependent Feature Access Matrix — All 16 Combinations (FA01–FA16)
    // =========================================================================
    @Nested
    @DisplayName("State-Dependent Feature Access Matrix (16 Combinations: FA01–FA16)")
    class FeatureAccessMatrixTests {

        @ParameterizedTest(name = "{0}: state={1} -> deposit={2}, withdraw={3}, transfer={4}, statement={5}")
        @CsvSource({
            "FA-UNV, Unverified, false, false, false, false",
            "FA-VER, Verified,   true,  true,  true,  true",
            "FA-SUS, Suspended,  false, false, false, true",
            "FA-CLS, Closed,     false, false, false, true"
        })
        void verifyAll16StateOperationCombinations(String group, String state,
                                                   boolean allowDeposit, boolean allowWithdraw,
                                                   boolean allowTransfer, boolean allowStatement) {
            Account source = new Account("ACC-4001", 500.0, state);
            Account target = new Account("ACC-4002", 100.0, "Verified");

            assertEquals(allowDeposit, manager.canDeposit(source), group + " canDeposit mismatch");
            assertEquals(allowWithdraw, manager.canWithdraw(source), group + " canWithdraw mismatch");
            assertEquals(allowTransfer, manager.canTransfer(source), group + " canTransfer mismatch");
            assertEquals(allowStatement, manager.canViewStatement(source), group + " canViewStatement mismatch");

            // Verify actual guarded execution matches access permissions
            assertEquals(allowDeposit, manager.deposit(source, 50.0), group + " deposit() execution mismatch");
            assertEquals(allowWithdraw, manager.withdraw(source, 50.0), group + " withdraw() execution mismatch");
            assertEquals(allowTransfer, manager.transfer(source, target, 50.0, 1000.0), group + " transfer() execution mismatch");
        }

        @Test
        @DisplayName("Transfer to Unverified or Closed target is blocked by lifecycle guard")
        void transferToClosedOrUnverifiedTargetBlocked() {
            Account verifiedSrc = new Account("ACC-4010", 500.0, "Verified");
            Account unverifiedTgt = new Account("ACC-4011", 0.0, "Unverified");
            Account closedTgt = new Account("ACC-4012", 100.0, "Closed");

            assertFalse(manager.transfer(verifiedSrc, unverifiedTgt, 50.0, 1000.0));
            assertFalse(manager.transfer(verifiedSrc, closedTgt, 50.0, 1000.0));
            assertFalse(manager.transfer(verifiedSrc, null, 50.0, 1000.0));
            assertEquals(500.0, verifiedSrc.getBalance(), DELTA);
        }
    }

    // =========================================================================
    // 5. Multi-Step Lifecycle Path Scenarios (LS01–LS03)
    // =========================================================================
    @Nested
    @DisplayName("Multi-Step Lifecycle Path Scenarios (LS01–LS03)")
    class LifecycleScenarioTests {

        @Test
        @DisplayName("LS01: Register -> AdminVerify -> Deposit -> Violation -> Withdraw(blocked) -> Appeal -> Withdraw(allowed) -> AdminClose -> Deposit(blocked)")
        void ls01_fullLifecycleWithSuspensionAndAppeal() {
            Account acc = manager.register("ACC-5001", 0.0, true);
            assertEquals("Unverified", acc.getStatus());
            assertFalse(manager.deposit(acc, 200.0));

            assertTrue(manager.transition(acc, AccountLifecycleManager.TRIGGER_ADMIN_VERIFY));
            assertEquals("Verified", acc.getStatus());

            assertTrue(manager.deposit(acc, 500.0));
            assertEquals(500.0, acc.getBalance(), DELTA);

            assertTrue(manager.transition(acc, AccountLifecycleManager.TRIGGER_VIOLATION));
            assertEquals("Suspended", acc.getStatus());
            assertFalse(manager.withdraw(acc, 100.0));
            assertTrue(manager.canViewStatement(acc));

            assertTrue(manager.transition(acc, AccountLifecycleManager.TRIGGER_APPEAL));
            assertEquals("Verified", acc.getStatus());
            assertTrue(manager.withdraw(acc, 100.0));
            assertEquals(400.0, acc.getBalance(), DELTA);

            assertTrue(manager.transition(acc, AccountLifecycleManager.TRIGGER_ADMIN_CLOSE));
            assertEquals("Closed", acc.getStatus());
            assertFalse(manager.deposit(acc, 50.0));
            assertFalse(manager.transition(acc, AccountLifecycleManager.TRIGGER_ADMIN_VERIFY));
            assertEquals("Closed", acc.getStatus());
        }

        @Test
        @DisplayName("LS02: Register -> AdminReject -> Closed (terminal state blocks reopening)")
        void ls02_rejectedOnboardingLeadsToTerminalClosed() {
            Account acc = manager.register("ACC-5002", 0.0, true);
            assertTrue(manager.transition(acc, AccountLifecycleManager.TRIGGER_ADMIN_REJECT));
            assertEquals("Closed", acc.getStatus());

            for (String trigger : AccountLifecycleManager.ALL_ADMIN_TRIGGERS) {
                assertFalse(manager.transition(acc, trigger), "Closed must reject " + trigger);
                assertEquals("Closed", acc.getStatus());
            }
        }

        @Test
        @DisplayName("LS03: Verified -> Violation -> AdminClose (unresolved violation leads to permanent ban)")
        void ls03_suspendedToPermanentClose() {
            Account acc = manager.register("ACC-5003", 100.0, true);
            assertTrue(manager.transition(acc, AccountLifecycleManager.TRIGGER_ADMIN_VERIFY));
            assertTrue(manager.transition(acc, AccountLifecycleManager.TRIGGER_VIOLATION));
            assertEquals("Suspended", acc.getStatus());

            assertTrue(manager.transition(acc, AccountLifecycleManager.TRIGGER_ADMIN_CLOSE));
            assertEquals("Closed", acc.getStatus());
            assertFalse(manager.transition(acc, AccountLifecycleManager.TRIGGER_APPEAL));
            assertEquals("Closed", acc.getStatus());
        }
    }
}
