package banking.mutants;

/**
 * Mutant M3 — Deposit Calculation Operator Mutation (AOR).
 * Original: balance += amount;
 * Mutated:  balance -= amount;
 * Defect:   Deposits subtract from balance instead of crediting it.
 */
public class MutantM3 extends AccountMutantBase {
    public MutantM3(String accountNumber, double initialBalance, String initialStatus) {
        super(accountNumber, initialBalance, initialStatus);
    }

    @Override
    public boolean deposit(double amount) {
        if (status.equals("Closed") || amount <= 0) {
            return false;
        }
        balance -= amount; // MUTATED: += changed to -=
        return true;
    }
}
