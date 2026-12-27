package banking.mutants;

public class MutantM5 extends AccountMutantBase {
    public MutantM5(String accountNumber, double initialBalance, String initialStatus) {
        super(accountNumber, initialBalance, initialStatus);
    }

    @Override
    public boolean withdraw(double amount) {
        if (status.equals("Closed") || amount <= 0) {
            return false;
        }
        if (amount > balance) {
            return false;
        }
        balance -= amount;
        return true;
    }
}
