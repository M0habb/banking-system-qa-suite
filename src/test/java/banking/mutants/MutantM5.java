package banking.mutants;

/**
 * Mutant M5 — Withdrawal Suspended Status Check Removal (COR/SDL).
 * Original: if (status.equals("Closed") || status.equals("Suspended") || amount <= 0)
 * Mutated:  if (status.equals("Closed") || amount <= 0)
 * Defect:   Suspended accounts are erroneously permitted to withdraw funds.
 */
public class MutantM5 extends AccountMutantBase {
    public MutantM5(String accountNumber, double initialBalance, String initialStatus) {
        super(accountNumber, initialBalance, initialStatus);
    }

    @Override
    public boolean withdraw(double amount) {
        if (status.equals("Closed") || amount <= 0) { // MUTATED: removed status.equals("Suspended") ||
            return false;
        }
        if (amount > balance) {
            return false;
        }
        balance -= amount;
        return true;
    }
}
