package mx.edu.inscripciones;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class PaymentRulesTest {
    @Test
    void calculatesRemainingBalanceAfterPartialPayments() {
        assertEquals(new BigDecimal("1250.00"),
                PaymentRules.remainingBalance(
                        new BigDecimal("2500.00"), new BigDecimal("1250.00")));
    }

    @Test
    void normalizesValidPaymentAndRejectsOverpayment() {
        assertEquals(new BigDecimal("250.00"),
                PaymentRules.validateAmount(
                        new BigDecimal("250"), new BigDecimal("1000.00")));
        assertThrows(IllegalArgumentException.class,
                () -> PaymentRules.validateAmount(
                        new BigDecimal("1000.01"), new BigDecimal("1000.00")));
    }

    @Test
    void rejectsZeroAndAmountsWithMoreThanTwoNonzeroDecimalPlaces() {
        assertThrows(IllegalArgumentException.class,
                () -> PaymentRules.validateAmount(
                        BigDecimal.ZERO, new BigDecimal("100.00")));
        assertThrows(IllegalArgumentException.class,
                () -> PaymentRules.validateAmount(
                        new BigDecimal("1.001"), new BigDecimal("100.00")));
    }

    @Test
    void preventsLoweringEnrollmentFeeBelowPaymentsAlreadyReceived() {
        assertThrows(IllegalArgumentException.class,
                () -> PaymentRules.validateFeeCoversPayments(
                        new BigDecimal("900.00"), new BigDecimal("1000.00")));
    }
}
