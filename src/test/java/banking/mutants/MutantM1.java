package banking.mutants;

/**
 * Mutant M1 — Deposit Boundary Mutation (ROR).
 * Original: if (status.equals("Closed") || amount <= 0)
 * Mutated:  if (status.equals("Closed") || amount < 0)
 * Defect:   Zero-amount deposits are erroneously accepted as successful transactions.
 */
public class MutantM1 extends AccountMutantBase {
    public MutantM1(String accountNumber, double initialBalance, String initialStatus) {
        super(accountNumber, initialBalance, initialStatus);
    }

    @Override
    public boolean deposit(double amount) {
        if (status.equals("Closed") || amount < 0) { // MUTATED: <= changed to <
            return false;
        }
        balance += amount;
        return true;
    }
}
