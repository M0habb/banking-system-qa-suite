package banking;

/**
 * Strict TDD implementation of Credit Score Validation & High-Value Transaction Screening.
 */
public class CreditScoreService {

    public static final int MIN_CREDIT_SCORE = 300;
    public static final int MAX_CREDIT_SCORE = 850;
    public static final String INVALID_SCORE_MESSAGE =
            "Invalid credit score. Score must be between 300 and 850.";

    public void validateScore(int creditScore) {
        if (creditScore < MIN_CREDIT_SCORE || creditScore > MAX_CREDIT_SCORE) {
            throw new IllegalArgumentException(INVALID_SCORE_MESSAGE);
        }
    }
}
