package banking;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Section B: White-Box Testing (100% Branch & Path Coverage)")
class WhiteBoxTest {

    private static final double DELTA = 1e-6;

    @Nested
    @DisplayName("Account.deposit() — Basis Paths (V(G)=3)")
    class DepositWhiteBoxTests {

        @Test
        @DisplayName("WB01 [Path P1]: Closed account short-circuits deposit to false")
        void wb01_depositClosedShortCircuit() {
            Account acc = new Account("ACC-1001", 200.0, "Closed");
            assertFalse(acc.deposit(50.0));
            assertEquals(200.0, acc.getBalance(), DELTA);
        }

        @Test
        @DisplayName("WB02 [Path P2]: Verified account with amount <= 0 returns false")
        void wb02_depositNonPositiveAmount() {
            Account acc = new Account("ACC-1001", 200.0, "Verified");
            assertFalse(acc.deposit(0.0));
            assertEquals(200.0, acc.getBalance(), DELTA);
        }

        @Test
        @DisplayName("WB03 [Path P3]: Verified account with positive amount updates balance")
        void wb03_depositValidPath() {
            Account acc = new Account("ACC-1001", 200.0, "Verified");
            assertTrue(acc.deposit(100.0));
            assertEquals(300.0, acc.getBalance(), DELTA);
        }
    }

    @Nested
    @DisplayName("Account.withdraw() — Basis Paths (V(G)=5)")
    class WithdrawWhiteBoxTests {

        @Test
        @DisplayName("WB04 [Path P1]: Closed status short-circuits withdraw to false")
        void wb04_withdrawClosed() {
            Account acc = new Account("ACC-1001", 100.0, "Closed");
            assertFalse(acc.withdraw(50.0));
        }

        @Test
        @DisplayName("WB05 [Path P2]: Suspended status short-circuits withdraw to false")
        void wb05_withdrawSuspended() {
            Account acc = new Account("ACC-1001", 100.0, "Suspended");
            assertFalse(acc.withdraw(50.0));
        }

        @Test
        @DisplayName("WB06 [Path P3]: Non-positive amount returns false")
        void wb06_withdrawNonPositive() {
            Account acc = new Account("ACC-1001", 100.0, "Verified");
            assertFalse(acc.withdraw(-10.0));
        }

        @Test
        @DisplayName("WB07 [Path P4]: Overdraft (amount > balance) returns false")
        void wb07_withdrawOverdraft() {
            Account acc = new Account("ACC-1001", 100.0, "Verified");
            assertFalse(acc.withdraw(150.0));
            assertEquals(100.0, acc.getBalance(), DELTA);
        }

        @Test
        @DisplayName("WB08 [Path P5]: Valid withdrawal (amount == balance) returns true")
        void wb08_withdrawExactBalance() {
            Account acc = new Account("ACC-1001", 100.0, "Verified");
            assertTrue(acc.withdraw(100.0));
            assertEquals(0.0, acc.getBalance(), DELTA);
        }
    }

    @Nested
    @DisplayName("Account.transfer(), updateStatus() & Accessors (WB09–WB21)")
    class TransferAndStatusWhiteBoxTests {

        @Test
        @DisplayName("WB09 [Branch]: transfer source Closed -> false")
        void wb09_transferSourceClosed() {
            Account src = new Account("ACC-1001", 500.0, "Closed");
            Account tgt = new Account("ACC-1002", 100.0, "Verified");
            assertFalse(src.transfer(tgt, 50.0, 1000.0));
        }

        @Test
        @DisplayName("WB10 [Branch]: transfer source Suspended -> false")
        void wb10_transferSourceSuspended() {
            Account src = new Account("ACC-1001", 500.0, "Suspended");
            Account tgt = new Account("ACC-1002", 100.0, "Verified");
            assertFalse(src.transfer(tgt, 50.0, 1000.0));
        }

        @Test
        @DisplayName("WB11 [Branch]: transfer amount <= 0 -> false")
        void wb11_transferNonPositiveAmount() {
            Account src = new Account("ACC-1001", 500.0, "Verified");
            Account tgt = new Account("ACC-1002", 100.0, "Verified");
            assertFalse(src.transfer(tgt, 0.0, 1000.0));
        }

        @Test
        @DisplayName("WB12 [Branch]: transfer amount > transferLimit -> false")
        void wb12_transferExceedsLimit() {
            Account src = new Account("ACC-1001", 5000.0, "Verified");
            Account tgt = new Account("ACC-1002", 100.0, "Verified");
            assertFalse(src.transfer(tgt, 1200.0, 1000.0));
        }

        @Test
        @DisplayName("WB13 [Branch]: transfer amount > balance -> false")
        void wb13_transferExceedsBalance() {
            Account src = new Account("ACC-1001", 200.0, "Verified");
            Account tgt = new Account("ACC-1002", 100.0, "Verified");
            assertFalse(src.transfer(tgt, 500.0, 1000.0));
        }

        @Test
        @DisplayName("WB14 [Branch]: transfer targetAccount == null -> false")
        void wb14_transferNullTarget() {
            Account src = new Account("ACC-1001", 500.0, "Verified");
            assertFalse(src.transfer(null, 100.0, 1000.0));
        }

        @Test
        @DisplayName("WB15 [Branch]: transfer target Closed -> false")
        void wb15_transferTargetClosed() {
            Account src = new Account("ACC-1001", 500.0, "Verified");
            Account tgt = new Account("ACC-1002", 100.0, "Closed");
            assertFalse(src.transfer(tgt, 100.0, 1000.0));
        }

        @Test
        @DisplayName("WB16 [Branch]: transfer happy path -> true")
        void wb16_transferHappyPath() {
            Account src = new Account("ACC-1001", 500.0, "Verified");
            Account tgt = new Account("ACC-1002", 100.0, "Verified");
            assertTrue(src.transfer(tgt, 200.0, 1000.0));
            assertEquals(300.0, src.getBalance(), DELTA);
            assertEquals(300.0, tgt.getBalance(), DELTA);
        }

        @Test
        @DisplayName("WB17 [Switch Verify]: both true and false inner guards covered")
        void wb17_updateStatusVerifyBothBranches() {
            Account unverified = new Account("ACC-1001", 0.0, "Unverified");
            unverified.updateStatus("Verify");
            assertEquals("Verified", unverified.getStatus());

            Account suspended = new Account("ACC-1002", 0.0, "Suspended");
            suspended.updateStatus("Verify");
            assertEquals("Suspended", suspended.getStatus());
        }

        @Test
        @DisplayName("WB18 [Switch Violation]: both true and false inner guards covered")
        void wb18_updateStatusViolationBothBranches() {
            Account verified = new Account("ACC-1001", 0.0, "Verified");
            verified.updateStatus("Violation");
            assertEquals("Suspended", verified.getStatus());

            Account unverified = new Account("ACC-1002", 0.0, "Unverified");
            unverified.updateStatus("Violation");
            assertEquals("Unverified", unverified.getStatus());
        }

        @Test
        @DisplayName("WB19 [Switch AdminAction]: transitions account to Closed")
        void wb19_updateStatusAdminAction() {
            Account acc = new Account("ACC-1001", 0.0, "Verified");
            acc.updateStatus("AdminAction");
            assertEquals("Closed", acc.getStatus());
        }

        @Test
        @DisplayName("WB20 [Switch Appeal]: both true and false inner guards covered")
        void wb20_updateStatusAppealBothBranches() {
            Account suspended = new Account("ACC-1001", 0.0, "Suspended");
            suspended.updateStatus("Appeal");
            assertEquals("Verified", suspended.getStatus());

            Account closed = new Account("ACC-1002", 0.0, "Closed");
            closed.updateStatus("Appeal");
            assertEquals("Closed", closed.getStatus());
        }

        @Test
        @DisplayName("WB21 [Switch default & Accessors]: unknown trigger leaves status unchanged")
        void wb21_updateStatusDefaultAndAccessors() {
            Account acc = new Account("ACC-1001", 50.0, "Verified");
            acc.updateStatus("InvalidTrigger");
            assertEquals("Verified", acc.getStatus());
            acc.setStatus("Suspended");
            assertEquals("Suspended", acc.getStatus());
            assertEquals("ACC-1001", acc.getAccountNumber());
        }
    }

    @Nested
    @DisplayName("AccountService — Loop & Branch Coverage (WB22–WB27)")
    class AccountServiceWhiteBoxTests {

        @Test
        @DisplayName("WB22 [Loop 0 iterations]: findAccount on empty list returns null")
        void wb22_findAccountZeroIterations() {
            AccountService service = new AccountService();
            assertNull(service.findAccount("ACC-1001"));
        }

        @Test
        @DisplayName("WB23 [Loop 1st match]: findAccount returns first element immediately")
        void wb23_findAccountFirstMatch() {
            AccountService service = new AccountService();
            Account first = new Account("ACC-1001", 100.0, "Verified");
            Account second = new Account("ACC-1002", 200.0, "Verified");
            service.addAccount(first);
            service.addAccount(second);
            assertSame(first, service.findAccount("ACC-1001"));
        }

        @Test
        @DisplayName("WB24 [Loop later match]: findAccount traverses past non-matching item")
        void wb24_findAccountLaterMatch() {
            AccountService service = new AccountService();
            Account first = new Account("ACC-1001", 100.0, "Verified");
            Account second = new Account("ACC-1002", 200.0, "Verified");
            service.addAccount(first);
            service.addAccount(second);
            assertSame(second, service.findAccount("ACC-1002"));
        }

        @Test
        @DisplayName("WB25 [Loop no match]: findAccount exhausts list and returns null")
        void wb25_findAccountNoMatch() {
            AccountService service = new AccountService();
            service.addAccount(new Account("ACC-1001", 100.0, "Verified"));
            service.addAccount(new Account("ACC-1002", 200.0, "Verified"));
            assertNull(service.findAccount("ACC-9999"));
        }

        @Test
        @DisplayName("WB26 [Branch]: processDeposit covers null and non-null account paths")
        void wb26_processDepositBothBranches() {
            AccountService service = new AccountService();
            service.addAccount(new Account("ACC-1001", 100.0, "Verified"));
            assertFalse(service.processDeposit("ACC-9999", 50.0));
            assertTrue(service.processDeposit("ACC-1001", 50.0));
        }

        @Test
        @DisplayName("WB27 [Branch]: processWithdrawal covers null and non-null account paths")
        void wb27_processWithdrawalBothBranches() {
            AccountService service = new AccountService();
            service.addAccount(new Account("ACC-1001", 100.0, "Verified"));
            assertFalse(service.processWithdrawal("ACC-9999", 50.0));
            assertTrue(service.processWithdrawal("ACC-1001", 50.0));
        }
    }

    @Nested
    @DisplayName("ClientController — Decision Branch Coverage (WB28–WB30)")
    class ClientControllerWhiteBoxTests {

        @Test
        @DisplayName("WB28 [Branch]: handleDeposit true and false paths")
        void wb28_handleDepositBranches() {
            AccountService service = new AccountService();
            service.addAccount(new Account("ACC-1001", 100.0, "Verified"));
            ClientController controller = new ClientController(service);

            assertEquals("Deposit successful", controller.handleDeposit("ACC-1001", 50.0));
            assertEquals("Deposit failed: Invalid amount or account closed",
                    controller.handleDeposit("ACC-9999", 50.0));
        }

        @Test
        @DisplayName("WB29 [Branch]: handleWithdrawal true and false paths")
        void wb29_handleWithdrawalBranches() {
            AccountService service = new AccountService();
            service.addAccount(new Account("ACC-1001", 100.0, "Verified"));
            ClientController controller = new ClientController(service);

            assertEquals("Withdrawal successful", controller.handleWithdrawal("ACC-1001", 50.0));
            assertEquals("Withdrawal failed: Insufficient funds, suspended/closed account, or invalid amount",
                    controller.handleWithdrawal("ACC-1001", 500.0));
        }

        @Test
        @DisplayName("WB30 [Branches]: handleTransfer all 4 decision outcomes")
        void wb30_handleTransferAllBranches() {
            AccountService service = new AccountService();
            service.addAccount(new Account("ACC-1001", 500.0, "Verified"));
            service.addAccount(new Account("ACC-1002", 100.0, "Verified"));
            ClientController controller = new ClientController(service);

            assertEquals("Transfer failed: Account not found",
                    controller.handleTransfer("ACC-9999", "ACC-1002", 50.0));
            assertEquals("Transfer failed: Account not found",
                    controller.handleTransfer("ACC-1001", "ACC-9999", 50.0));
            assertEquals("Transfer successful",
                    controller.handleTransfer("ACC-1001", "ACC-1002", 100.0));
            assertEquals("Transfer failed: Check status, balance, or transfer limit ($1,000.00)",
                    controller.handleTransfer("ACC-1001", "ACC-1002", 2000.0));
        }
    }

    @Nested
    @DisplayName("TransactionProcessor.validateTransactionMetrics() — Basis Paths (V(G)=7)")
    class TransactionProcessorWhiteBoxTests {

        @Test
        @DisplayName("WB31 [Path P1 & Ctor]: status=Closed -> false")
        void wb31_pathP1_closedAccount() {
            assertNotNull(new TransactionProcessor());
            assertFalse(TransactionProcessor.validateTransactionMetrics(100.0, 500.0, "Closed", 750));
        }

        @Test
        @DisplayName("WB32 [Path P2]: status=Verified, amount<=0 -> false")
        void wb32_pathP2_nonPositiveAmount() {
            assertFalse(TransactionProcessor.validateTransactionMetrics(0.0, 500.0, "Verified", 750));
            assertFalse(TransactionProcessor.validateTransactionMetrics(-25.0, 500.0, "Verified", 750));
        }

        @Test
        @DisplayName("WB33 [Path P3]: status=Suspended, amount>100 -> false")
        void wb33_pathP3_suspendedOver100() {
            assertFalse(TransactionProcessor.validateTransactionMetrics(150.0, 500.0, "Suspended", 750));
        }

        @Test
        @DisplayName("WB34 [Path P4]: status=Suspended, amount<=100, creditScore>=600 -> true")
        void wb34_pathP4_suspendedAtOrUnder100() {
            assertTrue(TransactionProcessor.validateTransactionMetrics(100.0, 500.0, "Suspended", 750));
        }

        @Test
        @DisplayName("WB35 [Path P5]: status=Verified, creditScore<600, amount>500 -> false")
        void wb35_pathP5_lowCreditScoreHighAmount() {
            assertFalse(TransactionProcessor.validateTransactionMetrics(600.0, 1000.0, "Verified", 550));
        }

        @Test
        @DisplayName("WB36 [Paths P6 & P7]: low credit score <=500 AND high credit score >500 -> true")
        void wb36_pathsP6AndP7_approvedPaths() {
            assertTrue(TransactionProcessor.validateTransactionMetrics(500.0, 1000.0, "Verified", 550));
            assertTrue(TransactionProcessor.validateTransactionMetrics(600.0, 1000.0, "Verified", 600));
        }
    }
}
