package mx.edu.inscripciones;

import java.math.BigDecimal;
import java.math.RoundingMode;

public record Enrollment(
        int id,
        String studentName,
        String level,
        int grade,
        int age,
        String enrollmentNumber,
        String address,
        String guardianName,
        String guardianPhone,
        String guardianRfc,
        String extracurricularActivity,
        String secondaryWorkshop,
        BigDecimal scholarshipPercent,
        BigDecimal baseFee,
        BigDecimal finalFee) {

    public static BigDecimal feeFor(String level, int grade) {
        if ("Primaria".equals(level) && grade >= 1 && grade <= 6) {
            return grade <= 3 ? new BigDecimal("1500.00") : new BigDecimal("2000.00");
        }
        if ("Secundaria".equals(level) && grade >= 1 && grade <= 3) {
            return new BigDecimal("2500.00");
        }
        if ("Preparatoria".equals(level) && grade >= 1 && grade <= 3) {
            return new BigDecimal("3000.00");
        }
        throw new IllegalArgumentException("Nivel o grado escolar no válido: " + level + " " + grade);
    }

    public static BigDecimal feeAfterScholarship(BigDecimal baseFee, BigDecimal percent) {
        BigDecimal discount = percent.divide(new BigDecimal("100"), 4, RoundingMode.HALF_UP);
        return baseFee.multiply(BigDecimal.ONE.subtract(discount)).setScale(2, RoundingMode.HALF_UP);
    }
}
