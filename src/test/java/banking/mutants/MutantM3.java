package banking.mutants;

public class MutantM3 extends AccountMutantBase {
    public MutantM3(String accountNumber, double initialBalance, String initialStatus) {
        super(accountNumber, initialBalance, initialStatus);
    }

    @Override
    public boolean deposit(double amount) {
        if (status.equals("Closed") || amount <= 0) {
            return false;
        }
        balance -= amount;
        return true;
    }
}
