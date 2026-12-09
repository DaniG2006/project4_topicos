package mx.edu.inscripciones;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class UserRepository {
    public boolean isActiveAdministrator(long userId) throws SQLException {
        String sql = """
                SELECT EXISTS(
                    SELECT 1 FROM usuarios_sistema
                    WHERE id = ? AND rol = 'ADMINISTRADOR' AND activo = TRUE
                )
                """;
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return result.getBoolean(1);
            }
        }
    }

    public boolean hasAnyUsers() throws SQLException {
        try (Connection connection = Database.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement("SELECT EXISTS(SELECT 1 FROM usuarios_sistema)");
             ResultSet result = statement.executeQuery()) {
            result.next();
            return result.getBoolean(1);
        }
    }

    public Optional<AppUser> authenticate(String username, char[] password) throws SQLException {
        String sql = """
                SELECT id, usuario, password_hash, rol, activo
                FROM usuarios_sistema
                WHERE usuario = ? AND activo = TRUE
                """;
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, username.trim());
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next() || !PasswordHasher.matches(
                        password, result.getString("password_hash"))) {
                    return Optional.empty();
                }
                return Optional.of(map(result));
            }
        }
    }

    public AppUser createInitialAdministrator(String username, char[] password)
            throws SQLException {
        if (hasAnyUsers()) {
            throw new SQLException("Ya existe una cuenta; la configuración inicial terminó.");
        }
        return insert(username, password, AppRole.ADMINISTRADOR);
    }

    public AppUser createUser(long actingUserId, String username, char[] password, AppRole role)
            throws SQLException {
        String encodedPassword = PasswordHasher.hash(password);
        try (Connection connection = Database.getConnection()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement administrator = connection.prepareStatement(
                        "SELECT id FROM usuarios_sistema "
                                + "WHERE id = ? AND rol = 'ADMINISTRADOR' AND activo = TRUE "
                                + "FOR UPDATE")) {
                    administrator.setLong(1, actingUserId);
                    try (ResultSet result = administrator.executeQuery()) {
                        if (!result.next()) {
                            throw new SecurityException(
                                    "Se requiere una cuenta de administrador activa.");
                        }
                    }
                }
                AppUser created = insert(
                        connection, username, encodedPassword, role);
                connection.commit();
                return created;
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    public List<AppUser> findAll() throws SQLException {
        List<AppUser> users = new ArrayList<>();
        String sql = "SELECT id, usuario, rol, activo FROM usuarios_sistema ORDER BY usuario";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                users.add(map(result));
            }
        }
        return users;
    }

    public void deactivate(long userId, long actingUserId) throws SQLException {
        if (userId == actingUserId) {
            throw new IllegalArgumentException("No puedes desactivar tu propia cuenta.");
        }
        try (Connection connection = Database.getConnection()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement lockAdministrators = connection.prepareStatement(
                        "SELECT id FROM usuarios_sistema "
                                + "WHERE rol = 'ADMINISTRADOR' AND activo = TRUE "
                                + "ORDER BY id FOR UPDATE");
                     ResultSet locked = lockAdministrators.executeQuery()) {
                    boolean actingAdministratorFound = false;
                    while (locked.next()) {
                        actingAdministratorFound |= locked.getLong(1) == actingUserId;
                    }
                    if (!actingAdministratorFound) {
                        throw new SecurityException(
                                "Se requiere una cuenta de administrador activa.");
                    }
                }
                String roleSql = """
                        SELECT rol FROM usuarios_sistema
                        WHERE id = ? AND activo = TRUE FOR UPDATE
                        """;
                try (PreparedStatement roleStatement = connection.prepareStatement(roleSql)) {
                    roleStatement.setLong(1, userId);
                    try (ResultSet result = roleStatement.executeQuery()) {
                        if (!result.next()) {
                            throw new SQLException("La cuenta ya está inactiva o no existe.");
                        }
                        if (AppRole.valueOf(result.getString(1)) == AppRole.ADMINISTRADOR
                                && activeAdministratorCount(connection) <= 1) {
                            throw new IllegalArgumentException(
                                    "Debe quedar al menos un administrador activo.");
                        }
                    }
                }
                try (PreparedStatement update = connection.prepareStatement(
                        "UPDATE usuarios_sistema SET activo = FALSE WHERE id = ?")) {
                    update.setLong(1, userId);
                    update.executeUpdate();
                }
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    private AppUser insert(String username, char[] password, AppRole role) throws SQLException {
        return insert(username, PasswordHasher.hash(password), role);
    }

    private AppUser insert(String username, String encodedPassword, AppRole role)
            throws SQLException {
        try (Connection connection = Database.getConnection()) {
            return insert(connection, username, encodedPassword, role);
        }
    }

    private AppUser insert(
            Connection connection, String username, String encodedPassword, AppRole role)
            throws SQLException {
        String sql = """
                INSERT INTO usuarios_sistema (usuario, password_hash, rol)
                VALUES (?, ?, ?)
                """;
        try (PreparedStatement statement =
                     connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, username.trim());
            statement.setString(2, encodedPassword);
            statement.setString(3, role.name());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("No se pudo obtener el identificador de usuario.");
                }
                return new AppUser(keys.getLong(1), username.trim(), role, true);
            }
        }
    }

    private static int activeAdministratorCount(Connection connection) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT COUNT(*) FROM usuarios_sistema "
                        + "WHERE rol = 'ADMINISTRADOR' AND activo = TRUE");
             ResultSet result = statement.executeQuery()) {
            result.next();
            return result.getInt(1);
        }
    }

    private static AppUser map(ResultSet result) throws SQLException {
        return new AppUser(
                result.getLong("id"),
                result.getString("usuario"),
                AppRole.valueOf(result.getString("rol")),
                result.getBoolean("activo"));
    }
}
