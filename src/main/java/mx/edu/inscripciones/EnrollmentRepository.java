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

    public void insert(Enrollment enrollment) throws SQLException {
        String sql = """
                INSERT INTO inscripciones (
                    nombre_alumno, nivel, grado, edad, matricula, direccion,
                    nombre_tutor, telefono_tutor, rfc_tutor, actividad_extraescolar,
                    taller_secundaria, porcentaje_beca, monto_base, monto_inscripcion
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bindEnrollment(statement, enrollment);
            statement.executeUpdate();
        }
    }

    public void update(Enrollment enrollment) throws SQLException {
        String sql = """
                UPDATE inscripciones SET
                    nombre_alumno = ?, nivel = ?, grado = ?, edad = ?, matricula = ?,
                    direccion = ?, nombre_tutor = ?, telefono_tutor = ?, rfc_tutor = ?,
                    actividad_extraescolar = ?, taller_secundaria = ?, porcentaje_beca = ?,
                    monto_base = ?, monto_inscripcion = ?
                WHERE id = ?
                """;
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bindEnrollment(statement, enrollment);
            statement.setInt(15, enrollment.id());
            statement.executeUpdate();
        }
    }

    public void delete(int id) throws SQLException {
        try (Connection connection = Database.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement("DELETE FROM inscripciones WHERE id = ?")) {
            statement.setInt(1, id);
            statement.executeUpdate();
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
