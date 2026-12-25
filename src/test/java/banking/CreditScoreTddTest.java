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

    @Nested
    @DisplayName("Cycle 3: Full Transaction Metric Validation (DEF-05 Resolution)")
    class TransactionValidationTests {

        @ParameterizedTest(name = "{0}: amt={1}, bal={2}, status={3}, score={4} -> {5}")
        @CsvSource(nullValues = "NULL", value = {
            "TDD-12, 100.00,  500.00, Verified,   720, true",
            "TDD-13, 600.00,  500.00, Verified,   720, false",
            "TDD-14, 0.00,    500.00, Verified,   720, false",
            "TDD-15, -50.00,  500.00, Verified,   720, false",
            "TDD-16, 100.00,  500.00, Unverified, 720, false",
            "TDD-17, 100.00,  500.00, Suspended,  720, false",
            "TDD-18, 100.00,  500.00, Closed,     720, false",
            "TDD-19, 100.00,  500.00, NULL,       720, false",
            "TDD-20, 600.00, 1000.00, Verified,   550, false",
            "TDD-21, 500.00, 1000.00, Verified,   550, true",
            "TDD-22, 600.00, 1000.00, Verified,   600, true"
        })
        void validatesBalanceStatusAndCreditScore(String tcId, double amount, double balance,
                                                  String status, int score, boolean expected) {
            assertEquals(expected, service.validateTransaction(amount, balance, status, score), tcId + " mismatch");
        }

        @Test
        @DisplayName("TDD-23: validateTransaction throws on out-of-range credit score")
        void validateTransactionThrowsOnInvalidScore() {
            IllegalArgumentException ex = assertThrows(
                    IllegalArgumentException.class,
                    () -> service.validateTransaction(100.00, 500.00, "Verified", 250)
            );
            assertEquals(EXPECTED_RANGE_ERROR, ex.getMessage());
        }
    }
}
