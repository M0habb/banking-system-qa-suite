package banking.mutants;

/**
 * Untouched baseline copy of the original Account deposit() and withdraw() methods
 * from BankingSystemCodePackage.java (v0.1-starter).
 *
 * Kept separate from src/main/java/banking/Account.java so that Part 2/Part 3
 * enhancements never invalidate Mutation Testing Tasks 1–4.
 */
public class AccountMutantBase {
    protected String accountNumber;
    protected double balance;
    protected String status;

    public AccountMutantBase(String accountNumber, double initialBalance, String initialStatus) {
        this.accountNumber = accountNumber;
        this.balance = initialBalance;
        this.status = initialStatus;
    }

    public boolean deposit(double amount) {
        if (status.equals("Closed") || amount <= 0) {
            return false;
        }
        balance += amount;
        return true;
    }

    public boolean withdraw(double amount) {
        if (status.equals("Closed") || status.equals("Suspended") || amount <= 0) {
            return false;
        }
        if (amount > balance) {
            return false;
        }
        balance -= amount;
        return true;
    }

    public double getBalance() {
        return balance;
    }

    public String getStatus() {
        return status;
    }

    public String getAccountNumber() {
        return accountNumber;
    }
}
