package mx.edu.inscripciones;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class EnrollmentTest {
    @Test
    void calculatesSchoolFeesAndScholarshipDiscounts() {
        assertEquals(new BigDecimal("1500.00"), Enrollment.feeFor("Primaria", 3));
        assertEquals(new BigDecimal("2000.00"), Enrollment.feeFor("Primaria", 4));
        assertEquals(new BigDecimal("2250.00"),
                Enrollment.feeAfterScholarship(
                        new BigDecimal("3000.00"), new BigDecimal("25")));
    }

    @Test
    void rejectsUnsupportedGradeForLevel() {
        assertThrows(IllegalArgumentException.class,
                () -> Enrollment.feeFor("Primaria", 7));
    }
}
