package banking;

/**
 * Strict TDD implementation of Credit Score Validation & High-Value Transaction Screening.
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

    public record CreditCheckResult(boolean approved, String message) {
    }

    public void validateScore(int creditScore) {
        if (creditScore < MIN_CREDIT_SCORE || creditScore > MAX_CREDIT_SCORE) {
            throw new IllegalArgumentException(INVALID_SCORE_MESSAGE);
        }
    }

    public CreditCheckResult evaluate(double amount, int creditScore) {
        validateScore(creditScore);
        if (amount > HIGH_VALUE_THRESHOLD && creditScore < HIGH_VALUE_MIN_SCORE) {
            return new CreditCheckResult(false, DENIED_MESSAGE);
        }
        return new CreditCheckResult(true, APPROVED_MESSAGE);
    }

    public boolean isApproved(double amount, int creditScore) {
        return evaluate(amount, creditScore).approved();
    }

    /**
     * Full transaction metric validation resolving DEF-05.
     */
    public boolean validateTransaction(double amount, double balance, String status, int creditScore) {
        // Red phase stub: intentionally incomplete
        return true;
    }
}
