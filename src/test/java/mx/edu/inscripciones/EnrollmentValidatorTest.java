package mx.edu.inscripciones;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class EnrollmentValidatorTest {
    @Test
    void acceptsAccentedNamesAndNormalizesWhitespace() {
        assertEquals("José María López",
                EnrollmentValidator.studentName("  José   María López "));
    }

    @Test
    void rejectsDigitsInNames() {
        assertThrows(IllegalArgumentException.class,
                () -> EnrollmentValidator.guardianName("Tutor 123"));
    }

    @Test
    void validatesEnrollmentNumberPhoneAndRfc() {
        assertEquals("A-104", EnrollmentValidator.enrollmentNumber(" A-104 "));
        assertEquals("+52 (55) 1234-5678",
                EnrollmentValidator.phone("+52 (55) 1234-5678"));
        assertEquals("GODE561231GR8", EnrollmentValidator.rfc("gode561231gr8"));
    }

    @Test
    void rejectsMalformedContactData() {
        assertThrows(IllegalArgumentException.class, () -> EnrollmentValidator.phone("55ABC"));
        assertThrows(IllegalArgumentException.class, () -> EnrollmentValidator.rfc("RFC-INVALID"));
        assertThrows(IllegalArgumentException.class,
                () -> EnrollmentValidator.enrollmentNumber("id con espacios"));
    }
}
