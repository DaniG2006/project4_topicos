package mx.edu.inscripciones;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record Payment(
        long id,
        long enrollmentId,
        String folio,
        BigDecimal amount,
        BigDecimal balanceAfter,
        String method,
        LocalDateTime paidAt,
        String username,
        String enrollmentNumber,
        String studentName,
        String status,
        String annulmentReason,
        LocalDateTime annulledAt,
        String annulledBy) {
}
