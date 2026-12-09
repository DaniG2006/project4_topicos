package mx.edu.inscripciones;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PasswordHasherTest {
    @Test
    void hashesPasswordsWithUniqueSaltsAndVerifiesCredentials() {
        char[] password = "Escuela2026".toCharArray();
        String firstHash = PasswordHasher.hash(password);
        String secondHash = PasswordHasher.hash(password);

        assertNotEquals(firstHash, secondHash);
        assertTrue(PasswordHasher.matches(password, firstHash));
        assertFalse(PasswordHasher.matches("OtraClave2026".toCharArray(), firstHash));
    }

    @Test
    void enforcesPasswordStrength() {
        assertThrows(IllegalArgumentException.class,
                () -> PasswordHasher.validateStrength("debil".toCharArray()));
        PasswordHasher.validateStrength("FuerteClave2026".toCharArray());
    }
}
