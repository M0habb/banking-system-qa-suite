package banking.mutants;

/**
 * Mutant M6 — Withdrawal Calculation Operator Mutation (AOR).
 * Original: balance -= amount;
 * Mutated:  balance += amount;
 * Defect:   Withdrawals credit funds instead of debiting the account balance.
 */
public class MutantM6 extends AccountMutantBase {
    public MutantM6(String accountNumber, double initialBalance, String initialStatus) {
        super(accountNumber, initialBalance, initialStatus);
    }

    @Override
    public boolean withdraw(double amount) {
        if (status.equals("Closed") || status.equals("Suspended") || amount <= 0) {
            return false;
        }
        if (amount > balance) {
            return false;
        }
        balance += amount; // MUTATED: -= changed to +=
        return true;
    }
}
