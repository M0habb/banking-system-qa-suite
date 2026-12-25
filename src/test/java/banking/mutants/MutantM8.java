package banking.mutants;

/**
 * Mutant M8 (Additional — Equivalent Mutant) — Symmetric Relational Rewrite.
 * Original: if (amount > balance)
 * Mutated:  if (balance < amount)
 * Analysis: Semantically equivalent for all finite (non-NaN) monetary values in the input domain.
 *           No valid test input can ever observe a behavioral difference from the original code.
 */
public class MutantM8 extends AccountMutantBase {
    public MutantM8(String accountNumber, double initialBalance, String initialStatus) {
        super(accountNumber, initialBalance, initialStatus);
    }

    @Override
    public boolean withdraw(double amount) {
        if (status.equals("Closed") || status.equals("Suspended") || amount <= 0) {
            return false;
        }
        if (balance < amount) { // EQUIVALENT MUTATION: amount > balance <=> balance < amount
            return false;
        }
        balance -= amount;
        return true;
    }
}
