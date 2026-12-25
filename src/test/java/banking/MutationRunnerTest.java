package banking;

import banking.mutants.AccountMutantBase;
import banking.mutants.MutantM1;
import banking.mutants.MutantM2;
import banking.mutants.MutantM3;
import banking.mutants.MutantM4;
import banking.mutants.MutantM5;
import banking.mutants.MutantM6;
import banking.mutants.MutantM7;
import banking.mutants.MutantM8;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Mutation Testing — Tasks 2, 3 & 4 Automated Runner & Kill Matrix Verification.
 *
 * Executes the exact Task 1 test suite (MT01–MT10) against:
 *   - Original baseline (AccountMutantBase)
 *   - Required mutants M1 through M6
 *   - Additional mutants M7 (real) and M8 (equivalent)
 *
 * Prints the structured kill matrix and verifies a 100.0% Mutation Score.
 */
@DisplayName("Mutation Testing — Tasks 2–4: Mutant Kill Matrix & Score Runner")
class MutationRunnerTest {

    private static final double DELTA = 1e-6;

    @FunctionalInterface
    interface AccountFactory {
        AccountMutantBase create(String accountNumber, double initialBalance, String status);
    }

    @FunctionalInterface
    interface SuiteCase {
        void run(AccountFactory factory);
    }

    /**
     * Exact mirror of the Task 1 test suite (MT01–MT10) parameterized over an AccountFactory.
     */
    private static Map<String, SuiteCase> buildTask1Suite() {
        Map<String, SuiteCase> suite = new LinkedHashMap<>();

        suite.put("MT01 (Valid deposit 100)", f -> {
            AccountMutantBase acc = f.create("ACC-1001", 200.0, "Verified");
            assertTrue(acc.deposit(100.0));
            assertEquals(300.0, acc.getBalance(), DELTA);
        });

        suite.put("MT02 (Valid withdraw 50)", f -> {
            AccountMutantBase acc = f.create("ACC-1001", 200.0, "Verified");
            assertTrue(acc.withdraw(50.0));
            assertEquals(150.0, acc.getBalance(), DELTA);
        });

        suite.put("MT03 (Zero deposit 0)", f -> {
            AccountMutantBase acc = f.create("ACC-1001", 200.0, "Verified");
            assertFalse(acc.deposit(0.0));
            assertEquals(200.0, acc.getBalance(), DELTA);
        });

        suite.put("MT04 (Negative deposit -100)", f -> {
            AccountMutantBase acc = f.create("ACC-1001", 200.0, "Verified");
            assertFalse(acc.deposit(-100.0));
            assertEquals(200.0, acc.getBalance(), DELTA);
        });

        suite.put("MT05 (Withdraw > balance 250)", f -> {
            AccountMutantBase acc = f.create("ACC-1001", 200.0, "Verified");
            assertFalse(acc.withdraw(250.0));
            assertEquals(200.0, acc.getBalance(), DELTA);
        });

        suite.put("MT06 (Withdraw from Suspended)", f -> {
            AccountMutantBase acc = f.create("ACC-1003", 200.0, "Suspended");
            assertFalse(acc.withdraw(50.0));
            assertEquals(200.0, acc.getBalance(), DELTA);
        });

        suite.put("MT07 (Deposit into Closed)", f -> {
            AccountMutantBase acc = f.create("ACC-1004", 200.0, "Closed");
            assertFalse(acc.deposit(100.0));
            assertEquals(200.0, acc.getBalance(), DELTA);
        });

        suite.put("MT08 (Withdraw from Closed)", f -> {
            AccountMutantBase acc = f.create("ACC-1004", 200.0, "Closed");
            assertFalse(acc.withdraw(50.0));
            assertEquals(200.0, acc.getBalance(), DELTA);
        });

        suite.put("MT09 (Withdraw == balance 200)", f -> {
            AccountMutantBase acc = f.create("ACC-1001", 200.0, "Verified");
            assertTrue(acc.withdraw(200.0));
            assertEquals(0.0, acc.getBalance(), DELTA);
        });

        suite.put("MT10 (Zero/Negative withdraw)", f -> {
            AccountMutantBase acc = f.create("ACC-1001", 200.0, "Verified");
            assertFalse(acc.withdraw(0.0));
            assertEquals(200.0, acc.getBalance(), DELTA);
            assertFalse(acc.withdraw(-50.0));
            assertEquals(200.0, acc.getBalance(), DELTA);
        });

        return suite;
    }

    private static List<String> executeSuiteAgainst(AccountFactory factory) {
        List<String> killingTests = new ArrayList<>();
        for (Map.Entry<String, SuiteCase> entry : buildTask1Suite().entrySet()) {
            try {
                entry.getValue().run(factory);
            } catch (AssertionError failure) {
                killingTests.add(entry.getKey());
            }
        }
        return killingTests;
    }

    @Test
    @DisplayName("Original baseline passes 100% of Task 1 test suite")
    void originalBaselinePassesAllTests() {
        List<String> failures = executeSuiteAgainst(AccountMutantBase::new);
        assertTrue(failures.isEmpty(), "Original baseline must pass every test, failed: " + failures);
    }

    @Test
    @DisplayName("Execute M1–M8 kill matrix and verify 100% Mutation Score")
    void executeMutationKillMatrixAndVerifyScore() {
        Map<String, AccountFactory> mutants = new LinkedHashMap<>();
        mutants.put("M1", MutantM1::new);
        mutants.put("M2", MutantM2::new);
        mutants.put("M3", MutantM3::new);
        mutants.put("M4", MutantM4::new);
        mutants.put("M5", MutantM5::new);
        mutants.put("M6", MutantM6::new);
        mutants.put("M7", MutantM7::new);
        mutants.put("M8", MutantM8::new);

        int killedCore6 = 0;
        int killedTotal = 0;
        int equivalentCount = 0;

        System.out.println("\n================ MUTATION TESTING KILL MATRIX ================");
        System.out.printf("%-6s | %-10s | %s%n", "Mutant", "Outcome", "Killing Test(s)");
        System.out.println("--------------------------------------------------------------");

        for (Map.Entry<String, AccountFactory> entry : mutants.entrySet()) {
            String id = entry.getKey();
            List<String> killers = executeSuiteAgainst(entry.getValue());
            boolean isEquivalent = id.equals("M8");

            String outcome;
            if (!killers.isEmpty()) {
                outcome = "KILLED";
                killedTotal++;
                if (id.compareTo("M6") <= 0) {
                    killedCore6++;
                }
            } else if (isEquivalent) {
                outcome = "EQUIVALENT";
                equivalentCount++;
            } else {
                outcome = "SURVIVED";
            }

            System.out.printf("%-6s | %-10s | %s%n",
                    id, outcome, killers.isEmpty() ? "(none — semantically equivalent)" : String.join(", ", killers));

            if (isEquivalent) {
                assertTrue(killers.isEmpty(), "M8 is mathematically equivalent and must survive");
            } else {
                assertFalse(killers.isEmpty(), "Non-equivalent mutant " + id + " must be killed!");
            }
        }

        double coreScore = (100.0 * killedCore6) / 6.0;
        double fullScore = (100.0 * killedTotal) / (mutants.size() - equivalentCount);

        System.out.println("--------------------------------------------------------------");
        System.out.printf("Core 6 Mutants (M1–M6): Killed=%d / 6 -> Mutation Score = %.1f%%%n", killedCore6, coreScore);
        System.out.printf("Full 8 Mutants (M1–M8): Killed=%d / (%d - %d eq) -> Mutation Score = %.1f%%%n",
                killedTotal, mutants.size(), equivalentCount, fullScore);
        System.out.println("==============================================================\n");

        assertEquals(6, killedCore6, "All 6 core mutants M1–M6 must be killed");
        assertEquals(7, killedTotal, "All 7 non-equivalent mutants M1–M7 must be killed");
        assertEquals(1, equivalentCount, "Exactly 1 equivalent mutant (M8)");
        assertEquals(100.0, coreScore, DELTA);
        assertEquals(100.0, fullScore, DELTA);
    }
}
