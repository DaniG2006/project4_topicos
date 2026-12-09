package mx.edu.inscripciones;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class PaymentRules {
    private PaymentRules() {
    }

    public static BigDecimal remainingBalance(BigDecimal total, BigDecimal paid) {
        if (total == null || paid == null || total.signum() < 0 || paid.signum() < 0) {
            throw new IllegalArgumentException("Los importes no pueden ser negativos.");
        }
        return total.subtract(paid).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal validateAmount(BigDecimal amount, BigDecimal remainingBalance) {
        if (amount == null || remainingBalance == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("El monto del pago debe ser mayor que cero.");
        }
        try {
            amount = amount.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException exception) {
            throw new IllegalArgumentException("El pago admite como máximo dos decimales.");
        }
        if (amount.compareTo(remainingBalance) > 0) {
            throw new IllegalArgumentException(
                    "El pago supera el saldo pendiente de " + remainingBalance + ".");
        }
        return amount;
    }

    public static void validateFeeCoversPayments(BigDecimal total, BigDecimal paid) {
        if (total == null || paid == null || total.compareTo(paid) < 0) {
            throw new IllegalArgumentException(
                    "La cuota no puede ser menor que los pagos ya registrados.");
        }
    }
}
