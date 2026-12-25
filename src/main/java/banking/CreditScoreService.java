package banking;

/**
 * Strict TDD implementation of Credit Score Validation & High-Value Transaction Screening.
 *
 * <p>Resolves DEF-05 from {@code docs/defect-log.md} and enforces the exact validation
 * messages specified in {@code docs/api-contract.md}.
 */
public class CreditScoreService {

    public static final int MIN_CREDIT_SCORE = 300;
    public static final int MAX_CREDIT_SCORE = 850;
    public static final int HIGH_VALUE_MIN_SCORE = 600;
    public static final double HIGH_VALUE_THRESHOLD = 500.0;

    public static final String INVALID_SCORE_MESSAGE =
            "Invalid credit score. Score must be between 300 and 850.";
    public static final String DENIED_MESSAGE =
            "Transaction denied: Credit score below 600 threshold for high-value requests.";
    public static final String APPROVED_MESSAGE = "Credit score check passed.";

    /**
     * Immutable result of evaluating a credit-score eligibility check.
     */
    public record CreditCheckResult(boolean approved, String message) {
    }

    /**
     * Ensures {@code creditScore} lies within the valid FICO range [300, 850].
     *
     * @throws IllegalArgumentException if score is outside [300, 850]
     */
    public void validateScore(int creditScore) {
        if (creditScore < MIN_CREDIT_SCORE || creditScore > MAX_CREDIT_SCORE) {
            throw new IllegalArgumentException(INVALID_SCORE_MESSAGE);
        }
    }

    /**
     * Evaluates whether a transaction of {@code amount} is permitted for {@code creditScore}.
     * High-value requests (&gt; $500.00) require a credit score of at least 600.
     */
    public CreditCheckResult evaluate(double amount, int creditScore) {
        validateScore(creditScore);
        if (isHighValue(amount) && creditScore < HIGH_VALUE_MIN_SCORE) {
            return new CreditCheckResult(false, DENIED_MESSAGE);
        }
        return new CreditCheckResult(true, APPROVED_MESSAGE);
    }

    public boolean isApproved(double amount, int creditScore) {
        return evaluate(amount, creditScore).approved();
    }

    /**
     * Full transaction metric validation resolving DEF-05:
     * validates credit score range, requires Verified status, positive amount within balance,
     * and enforces the high-value credit score threshold.
     */
    public boolean validateTransaction(double amount, double balance, String status, int creditScore) {
        validateScore(creditScore);
        if (!"Verified".equals(status)) {
            return false;
        }
        if (amount <= 0 || amount > balance) {
            return false;
        }
        return isApproved(amount, creditScore);
    }

    private boolean isHighValue(double amount) {
        return amount > HIGH_VALUE_THRESHOLD;
    }
}
