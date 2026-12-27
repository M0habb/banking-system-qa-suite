package banking.mutants;

public class MutantM7 extends AccountMutantBase {
    public MutantM7(String accountNumber, double initialBalance, String initialStatus) {
        super(accountNumber, initialBalance, initialStatus);
    }

    @Override
    public boolean withdraw(double amount) {
        if (status.equals("Suspended") || amount <= 0) {
            return false;
        }
        if (amount > balance) {
            return false;
        }
        balance -= amount;
        return true;
    }
}
