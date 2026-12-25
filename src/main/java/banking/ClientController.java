package banking;

import java.time.Clock;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Controller class coordinating user actions (GUI / HTTP requests) with services.
 *
 * <p>Part 2 enhancements:
 * <ul>
 *   <li>Resolves DEF-03: formats transfer limit error message with comma &amp; two decimals ($1,000.00).</li>
 *   <li>Resolves DEF-04: enforces cumulative per-account daily transfer limit ($1,000.00/day).</li>
 *   <li>Integrates {@link CreditScoreService} for high-value withdrawal and transfer screening.</li>
 * </ul>
 */
public class ClientController {
    public static final double DEFAULT_DAILY_TRANSFER_LIMIT = 1000.0;

    private final AccountService accountService;
    private final CreditScoreService creditScoreService;
    private final Clock clock;
    private final double dailyTransferLimit = DEFAULT_DAILY_TRANSFER_LIMIT;
    private final Map<String, Double> dailyTransferTotals = new HashMap<>();

    public ClientController(AccountService accountService) {
        this(accountService, new CreditScoreService(), Clock.systemDefaultZone());
    }

    public ClientController(AccountService accountService, CreditScoreService creditScoreService) {
        this(accountService, creditScoreService, Clock.systemDefaultZone());
    }

    public ClientController(AccountService accountService, CreditScoreService creditScoreService, Clock clock) {
        this.accountService = accountService;
        this.creditScoreService = creditScoreService;
        this.clock = clock;
    }

    public String handleDeposit(String accountNumber, double amount) {
        boolean success = accountService.processDeposit(accountNumber, amount);
        if (success) {
            return "Deposit successful";
        } else {
            return "Deposit failed: Invalid amount or account closed";
        }
    }

    public String handleWithdrawal(String accountNumber, double amount) {
        boolean success = accountService.processWithdrawal(accountNumber, amount);
        if (success) {
            return "Withdrawal successful";
        } else {
            return "Withdrawal failed: Insufficient funds, suspended/closed account, or invalid amount";
        }
    }

    public String handleWithdrawal(String accountNumber, double amount, int creditScore) {
        CreditScoreService.CreditCheckResult check = creditScoreService.evaluate(amount, creditScore);
        if (!check.approved()) {
            return check.message();
        }
        return handleWithdrawal(accountNumber, amount);
    }

    public String handleTransfer(String sourceAccNo, String targetAccNo, double amount) {
        Account source = accountService.findAccount(sourceAccNo);
        Account target = accountService.findAccount(targetAccNo);

        if (source == null || target == null) {
            return "Transfer failed: Account not found";
        }

        String dayKey = dailyKey(sourceAccNo);
        double spentToday = dailyTransferTotals.getOrDefault(dayKey, 0.0);
        double remainingLimit = Math.max(0.0, dailyTransferLimit - spentToday);

        boolean success = source.transfer(target, amount, remainingLimit);
        if (success) {
            dailyTransferTotals.put(dayKey, spentToday + amount);
            return "Transfer successful";
        } else {
            return formatTransferLimitFailure();
        }
    }

    public String handleTransfer(String sourceAccNo, String targetAccNo, double amount, int creditScore) {
        CreditScoreService.CreditCheckResult check = creditScoreService.evaluate(amount, creditScore);
        if (!check.approved()) {
            return check.message();
        }
        return handleTransfer(sourceAccNo, targetAccNo, amount);
    }

    public double getDailyTransferredAmount(String sourceAccNo) {
        return dailyTransferTotals.getOrDefault(dailyKey(sourceAccNo), 0.0);
    }

    private String dailyKey(String accountNumber) {
        return accountNumber + ":" + LocalDate.now(clock);
    }

    private String formatTransferLimitFailure() {
        return String.format(
                Locale.US,
                "Transfer failed: Check status, balance, or transfer limit ($%,.2f)",
                dailyTransferLimit
        );
    }
}
