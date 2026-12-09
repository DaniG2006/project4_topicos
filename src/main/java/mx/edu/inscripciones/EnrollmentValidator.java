package mx.edu.inscripciones;

import java.util.Locale;
import java.util.regex.Pattern;

public final class EnrollmentValidator {
    private static final Pattern NAME = Pattern.compile("[\\p{L}\\p{M}][\\p{L}\\p{M} .,'’\\-]*");
    private static final Pattern ENROLLMENT_NUMBER =
            Pattern.compile("[A-Za-z0-9][A-Za-z0-9_-]{2,29}");
    private static final Pattern PHONE_CHARACTERS = Pattern.compile("[+0-9().\\s-]+");
    private static final Pattern RFC = Pattern.compile("[A-Z&Ñ]{3,4}\\d{6}[A-Z0-9]{3}");

    private EnrollmentValidator() {
    }

    public static String studentName(String value) {
        return validateName(value, "El nombre del alumno");
    }

    public static String guardianName(String value) {
        return validateName(value, "El nombre del padre o tutor");
    }

    public static String enrollmentNumber(String value) {
        String normalized = value == null ? "" : value.trim();
        if (!ENROLLMENT_NUMBER.matcher(normalized).matches()) {
            throw new IllegalArgumentException(
                    "La matrícula debe tener entre 3 y 30 caracteres alfanuméricos; "
                            + "solo se permiten guion y guion bajo.");
        }
        return normalized;
    }

    public static String phone(String value) {
        String normalized = value == null ? "" : value.trim();
        if (!PHONE_CHARACTERS.matcher(normalized).matches()) {
            throw new IllegalArgumentException(
                    "El teléfono solo puede contener números, espacios, paréntesis, guiones y +.");
        }
        String digits = normalized.replaceAll("\\D", "");
        if (digits.length() != 10
                && !(digits.length() == 12 && digits.startsWith("52"))) {
            throw new IllegalArgumentException(
                    "El teléfono debe contener 10 dígitos, o 12 si incluye el código de México (52).");
        }
        return normalized;
    }

    public static String rfc(String value) {
        String normalized = value == null ? "" : value.trim().toUpperCase(Locale.ROOT);
        if (!RFC.matcher(normalized).matches()) {
            throw new IllegalArgumentException(
                    "El RFC debe tener 12 caracteres para persona moral o 13 para persona física.");
        }
        return normalized;
    }

    public static String address(String value) {
        String normalized = value == null ? "" : value.trim();
        if (normalized.isEmpty() || normalized.length() > 255 || containsControl(normalized)) {
            throw new IllegalArgumentException(
                    "La dirección es obligatoria y no debe exceder 255 caracteres.");
        }
        return normalized;
    }

    private static String validateName(String value, String label) {
        String normalized = value == null ? "" : value.trim().replaceAll("\\s+", " ");
        if (normalized.length() < 2 || normalized.length() > 120
                || !NAME.matcher(normalized).matches()) {
            throw new IllegalArgumentException(
                    label + " debe tener entre 2 y 120 caracteres y no incluir números.");
        }
        return normalized;
    }

    private static boolean containsControl(String value) {
        return value.chars().anyMatch(Character::isISOControl);
    }
}
