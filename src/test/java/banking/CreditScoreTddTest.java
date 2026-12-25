package banking;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Strict TDD Test Suite for CreditScoreService (Part 2).
 * Built iteratively via Red -> Green -> Refactor cycles.
 */
@DisplayName("Part 2 TDD: CreditScoreService")
class CreditScoreTddTest {

    private static final String EXPECTED_RANGE_ERROR =
            "Invalid credit score. Score must be between 300 and 850.";

    private CreditScoreService service;

    @BeforeEach
    void setUp() {
        service = new CreditScoreService();
    }

    @Nested
    @DisplayName("Cycle 1: Credit Score Range Validation (300..850)")
    class RangeValidationTests {

        @ParameterizedTest(name = "TDD-01: score {0} throws IllegalArgumentException")
        @ValueSource(ints = {-100, 0, 299, 851, 900, 1000})
        void outOfRangeScoreThrowsExactException(int invalidScore) {
            IllegalArgumentException ex = assertThrows(
                    IllegalArgumentException.class,
                    () -> service.validateScore(invalidScore)
            );
            assertEquals(EXPECTED_RANGE_ERROR, ex.getMessage());
        }

        @ParameterizedTest(name = "TDD-02: valid score {0} passes range validation")
        @ValueSource(ints = {300, 301, 599, 600, 720, 849, 850})
        void validScoreDoesNotThrow(int validScore) {
            assertDoesNotThrow(() -> service.validateScore(validScore));
        }
    }

    @Nested
    @DisplayName("Cycle 2: High-Value Threshold (> $500 requires score >= 600)")
    class HighValueThresholdTests {

        private static final String EXPECTED_DENIED_MSG =
                "Transaction denied: Credit score below 600 threshold for high-value requests.";

        @ParameterizedTest(name = "{0}: amount={1}, score={2} -> approved={3}")
        @CsvSource({
            "TDD-03, 500.01, 599, false",
            "TDD-04, 1000.00, 300, false",
            "TDD-05, 750.00, 550, false",
            "TDD-06, 500.00, 599, true",
            "TDD-07, 499.99, 300, true",
            "TDD-08, 500.01, 600, true",
            "TDD-09, 1000.00, 720, true",
            "TDD-10, 500.01, 850, true"
        })
        void evaluatesHighValueThresholdBoundaries(String tcId, double amount, int score, boolean expectedApproved) {
            CreditScoreService.CreditCheckResult result = service.evaluate(amount, score);
            assertEquals(expectedApproved, result.approved(), tcId + " approval mismatch");
            assertEquals(expectedApproved, service.isApproved(amount, score), tcId + " isApproved mismatch");
            if (!expectedApproved) {
                assertEquals(EXPECTED_DENIED_MSG, result.message(), tcId + " denial message mismatch");
            }
        }

        @Test
        @DisplayName("TDD-11: evaluate() rejects out-of-range credit score before threshold check")
        void evaluateValidatesScoreRange() {
            IllegalArgumentException low = assertThrows(
                    IllegalArgumentException.class,
                    () -> service.evaluate(100.00, 299)
            );
            assertEquals(EXPECTED_RANGE_ERROR, low.getMessage());

            IllegalArgumentException high = assertThrows(
                    IllegalArgumentException.class,
                    () -> service.evaluate(600.00, 851)
            );
            assertEquals(EXPECTED_RANGE_ERROR, high.getMessage());
        }
    }
}
