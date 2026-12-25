package banking.mutants;

/**
 * Mutant M4 — Withdrawal Boundary Mutation (ROR).
 * Original: if (amount > balance)
 * Mutated:  if (amount >= balance)
 * Defect:   Clients are prevented from withdrawing their exact full balance.
 */
public class MutantM4 extends AccountMutantBase {
    public MutantM4(String accountNumber, double initialBalance, String initialStatus) {
        super(accountNumber, initialBalance, initialStatus);
    }

    @Override
    public boolean withdraw(double amount) {
        if (status.equals("Closed") || status.equals("Suspended") || amount <= 0) {
            return false;
        }
        if (amount >= balance) { // MUTATED: > changed to >=
            return false;
        }
        balance -= amount;
        return true;
    }
}
