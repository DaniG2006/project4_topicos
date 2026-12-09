package mx.edu.inscripciones;

import java.sql.SQLException;
import java.util.Optional;

public final class AuthService {
    private final UserRepository users;

    public AuthService(UserRepository users) {
        this.users = users;
    }

    public boolean needsInitialAdministrator() throws SQLException {
        return !users.hasAnyUsers();
    }

    public AppUser createInitialAdministrator(String username, char[] password)
            throws SQLException {
        validateUsername(username);
        PasswordHasher.validateStrength(password);
        return users.createInitialAdministrator(username, password);
    }

    public AppUser createUser(AppUser actor, String username, char[] password, AppRole role)
            throws SQLException {
        requireAdministrator(actor);
        validateUsername(username);
        PasswordHasher.validateStrength(password);
        return users.createUser(actor.id(), username, password, role);
    }

    public Optional<AppUser> authenticate(String username, char[] password) throws SQLException {
        return users.authenticate(username, password);
    }

    public java.util.List<AppUser> listUsers() throws SQLException {
        return users.findAll();
    }

    public void deactivateUser(AppUser actor, long userId) throws SQLException {
        requireAdministrator(actor);
        users.deactivate(userId, actor.id());
    }

    private void requireAdministrator(AppUser actor) throws SQLException {
        if (actor == null || !actor.isAdministrator() || !actor.active()) {
            throw new SecurityException("Se requiere una cuenta de administrador activa.");
        }
        if (!users.isActiveAdministrator(actor.id())) {
            throw new SecurityException("La cuenta ya no tiene permisos de administrador activos.");
        }
    }

    private static void validateUsername(String username) {
        String normalized = username == null ? "" : username.trim();
        if (!normalized.matches("[A-Za-z0-9._-]{3,50}")) {
            throw new IllegalArgumentException(
                    "El usuario debe tener 3–50 caracteres: letras, números, punto, guion o guion bajo.");
        }
    }
}
