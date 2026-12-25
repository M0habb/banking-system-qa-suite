package banking;

/**
 * Strict TDD implementation of Credit Score Validation & High-Value Transaction Screening.
 */
public class CreditScoreService {

    public static final int MIN_CREDIT_SCORE = 300;
    public static final int MAX_CREDIT_SCORE = 850;
    public static final String INVALID_SCORE_MESSAGE =
            "Invalid credit score. Score must be between 300 and 850.";

    public record CreditCheckResult(boolean approved, String message) {
    }

    public void validateScore(int creditScore) {
        if (creditScore < MIN_CREDIT_SCORE || creditScore > MAX_CREDIT_SCORE) {
            throw new IllegalArgumentException(INVALID_SCORE_MESSAGE);
        }
    }

    public CreditCheckResult evaluate(double amount, int creditScore) {
        // Red phase stub: intentionally incomplete
        return new CreditCheckResult(true, "Credit score check passed.");
    }

    public boolean isApproved(double amount, int creditScore) {
        return evaluate(amount, creditScore).approved();
    }
}
