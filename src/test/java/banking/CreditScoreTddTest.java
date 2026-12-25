package banking;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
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
}
