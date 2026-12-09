package mx.edu.inscripciones;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class EnrollmentRepository {
    private static final String SELECT_COLUMNS = """
            SELECT id, nombre_alumno, nivel, grado, edad, matricula, direccion,
                   nombre_tutor, telefono_tutor, rfc_tutor, actividad_extraescolar,
                   taller_secundaria, porcentaje_beca, monto_base, monto_inscripcion
            FROM inscripciones
            """;

    public void insert(Enrollment enrollment, AppUser actor) throws SQLException {
        String sql = """
                INSERT INTO inscripciones (
                    nombre_alumno, nivel, grado, edad, matricula, direccion,
                    nombre_tutor, telefono_tutor, rfc_tutor, actividad_extraescolar,
                    taller_secundaria, porcentaje_beca, monto_base, monto_inscripcion
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection connection = Database.getConnection()) {
            connection.setAutoCommit(false);
            try {
                requireActiveUser(connection, actor);
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    bindEnrollment(statement, enrollment);
                    statement.executeUpdate();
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

    public void update(Enrollment enrollment, AppUser actor) throws SQLException {
        String sql = """
                UPDATE inscripciones SET
                    nombre_alumno = ?, nivel = ?, grado = ?, edad = ?, matricula = ?,
                    direccion = ?, nombre_tutor = ?, telefono_tutor = ?, rfc_tutor = ?,
                    actividad_extraescolar = ?, taller_secundaria = ?, porcentaje_beca = ?,
                    monto_base = ?, monto_inscripcion = ?
                WHERE id = ?
                """;
        try (Connection connection = Database.getConnection()) {
            connection.setAutoCommit(false);
            try {
                requireActiveUser(connection, actor);
                try (PreparedStatement lockEnrollment = connection.prepareStatement(
                        "SELECT id FROM inscripciones WHERE id = ? FOR UPDATE")) {
                    lockEnrollment.setInt(1, enrollment.id());
                    try (ResultSet result = lockEnrollment.executeQuery()) {
                        if (!result.next()) {
                            throw new SQLException("La inscripción ya no existe.");
                        }
                    }
                }
                BigDecimal paid;
                try (PreparedStatement totalPayments = connection.prepareStatement(
                        "SELECT COALESCE(SUM(monto), 0) FROM pagos WHERE inscripcion_id = ?")) {
                    totalPayments.setInt(1, enrollment.id());
                    try (ResultSet result = totalPayments.executeQuery()) {
                        result.next();
                        paid = result.getBigDecimal(1);
                    }
                }
                PaymentRules.validateFeeCoversPayments(enrollment.finalFee(), paid);
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    bindEnrollment(statement, enrollment);
                    statement.setInt(15, enrollment.id());
                    statement.executeUpdate();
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

    private static void requireActiveUser(Connection connection, AppUser actor)
            throws SQLException {
        if (actor == null) {
            throw new SecurityException("Inicia sesión antes de modificar inscripciones.");
        }
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT id FROM usuarios_sistema WHERE id = ? AND activo = TRUE FOR UPDATE")) {
            statement.setLong(1, actor.id());
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new SecurityException("La cuenta está inactiva.");
                }
            }
        }
    }

    public void delete(int id, AppUser actor) throws SQLException {
        if (actor == null || !actor.isAdministrator() || !actor.active()) {
            throw new SecurityException("Solo un administrador activo puede eliminar inscripciones.");
        }
        try (Connection connection = Database.getConnection()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement authorization = connection.prepareStatement(
                        "SELECT id FROM usuarios_sistema "
                                + "WHERE id = ? AND rol = 'ADMINISTRADOR' AND activo = TRUE "
                                + "FOR UPDATE")) {
                    authorization.setLong(1, actor.id());
                    try (ResultSet result = authorization.executeQuery()) {
                        if (!result.next()) {
                            throw new SecurityException(
                                    "La cuenta ya no tiene permisos de administrador activos.");
                        }
                    }
                }
                try (PreparedStatement statement =
                        connection.prepareStatement("DELETE FROM inscripciones WHERE id = ?")) {
                    statement.setInt(1, id);
                    statement.executeUpdate();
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

    public Optional<Enrollment> findByEnrollmentNumber(String enrollmentNumber) throws SQLException {
        String sql = SELECT_COLUMNS + " WHERE matricula = ?";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, enrollmentNumber);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(map(result)) : Optional.empty();
            }
        }
    }

    public List<Enrollment> findAll() throws SQLException {
        return find(SELECT_COLUMNS + " ORDER BY id DESC", null, null);
    }

    public List<Enrollment> findByGroup(String level, Integer grade) throws SQLException {
        String sql = SELECT_COLUMNS + " WHERE nivel = ?";
        if (grade != null) {
            sql += " AND grado = ?";
        }
        sql += " ORDER BY grado, nombre_alumno";
        return find(sql, level, grade);
    }

    public BigDecimal totalRevenue() throws SQLException {
        String sql = "SELECT COALESCE(SUM(monto_inscripcion), 0) FROM inscripciones";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            result.next();
            return result.getBigDecimal(1);
        }
    }

    private List<Enrollment> find(String sql, String level, Integer grade) throws SQLException {
        List<Enrollment> enrollments = new ArrayList<>();
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            if (level != null) {
                statement.setString(1, level);
                if (grade != null) {
                    statement.setInt(2, grade);
                }
            }
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    enrollments.add(map(result));
                }
            }
        }
        return enrollments;
    }

    private static void bindEnrollment(PreparedStatement statement, Enrollment enrollment)
            throws SQLException {
        statement.setString(1, enrollment.studentName());
        statement.setString(2, enrollment.level());
        statement.setInt(3, enrollment.grade());
        statement.setInt(4, enrollment.age());
        statement.setString(5, enrollment.enrollmentNumber());
        statement.setString(6, enrollment.address());
        statement.setString(7, enrollment.guardianName());
        statement.setString(8, enrollment.guardianPhone());
        statement.setString(9, enrollment.guardianRfc());
        statement.setString(10, enrollment.extracurricularActivity());
        statement.setString(11, enrollment.secondaryWorkshop());
        statement.setBigDecimal(12, enrollment.scholarshipPercent());
        statement.setBigDecimal(13, enrollment.baseFee());
        statement.setBigDecimal(14, enrollment.finalFee());
    }

    private static Enrollment map(ResultSet result) throws SQLException {
        return new Enrollment(
                result.getInt("id"),
                result.getString("nombre_alumno"),
                result.getString("nivel"),
                result.getInt("grado"),
                result.getInt("edad"),
                result.getString("matricula"),
                result.getString("direccion"),
                result.getString("nombre_tutor"),
                result.getString("telefono_tutor"),
                result.getString("rfc_tutor"),
                result.getString("actividad_extraescolar"),
                result.getString("taller_secundaria"),
                result.getBigDecimal("porcentaje_beca"),
                result.getBigDecimal("monto_base"),
                result.getBigDecimal("monto_inscripcion"));
    }
}
