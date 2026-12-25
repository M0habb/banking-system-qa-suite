package banking.mutants;

/**
 * Mutant M7 (Additional) — Withdrawal Closed Status Check Removal (COR/SDL).
 * Original: if (status.equals("Closed") || status.equals("Suspended") || amount <= 0)
 * Mutated:  if (status.equals("Suspended") || amount <= 0)
 * Defect:   Closed accounts are erroneously permitted to withdraw funds.
 */
public class MutantM7 extends AccountMutantBase {
    public MutantM7(String accountNumber, double initialBalance, String initialStatus) {
        super(accountNumber, initialBalance, initialStatus);
    }

    @Override
    public boolean withdraw(double amount) {
        if (status.equals("Suspended") || amount <= 0) { // MUTATED: removed status.equals("Closed") ||
            return false;
        }
        if (amount > balance) {
            return false;
        }
        balance -= amount;
        return true;
    }
}
