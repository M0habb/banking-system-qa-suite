package banking.mutants;

/**
 * Mutant M2 — Deposit Status Check Removal (COR/SDL).
 * Original: if (status.equals("Closed") || amount <= 0)
 * Mutated:  if (amount <= 0)
 * Defect:   Closed accounts erroneously accept positive deposits.
 */
public class MutantM2 extends AccountMutantBase {
    public MutantM2(String accountNumber, double initialBalance, String initialStatus) {
        super(accountNumber, initialBalance, initialStatus);
    }

    @Override
    public boolean deposit(double amount) {
        if (amount <= 0) { // MUTATED: removed status.equals("Closed") ||
            return false;
        }
        balance += amount;
        return true;
    }
}
