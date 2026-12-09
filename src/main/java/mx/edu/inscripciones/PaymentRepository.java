package mx.edu.inscripciones;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class PaymentRepository {
    private static final String PAYMENT_SELECT = """
            SELECT p.id, p.inscripcion_id, p.folio, p.monto, p.saldo_despues,
                   p.metodo_pago, p.pagado_en, u.usuario, p.estado,
                   p.motivo_anulacion, p.anulado_en, anulador.usuario AS anulador,
                   i.matricula, i.nombre_alumno
            FROM pagos p
            JOIN usuarios_sistema u ON u.id = p.usuario_id
            LEFT JOIN usuarios_sistema anulador ON anulador.id = p.anulado_por
            JOIN inscripciones i ON i.id = p.inscripcion_id
            """;

    public Payment recordPayment(
            int enrollmentId, BigDecimal amount, String method, long userId) throws SQLException {
        if (!List.of("EFECTIVO", "TRANSFERENCIA", "TARJETA").contains(method)) {
            throw new IllegalArgumentException("Selecciona un método de pago válido.");
        }

        try (Connection connection = Database.getConnection()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement userStatement = connection.prepareStatement(
                        "SELECT id FROM usuarios_sistema WHERE id = ? AND activo = TRUE FOR UPDATE")) {
                    userStatement.setLong(1, userId);
                    try (ResultSet user = userStatement.executeQuery()) {
                        if (!user.next()) {
                            throw new SecurityException(
                                    "La cuenta está inactiva y no puede registrar pagos.");
                        }
                    }
                }
                BigDecimal total;
                String enrollmentSql = """
                        SELECT monto_inscripcion
                        FROM inscripciones
                        WHERE id = ?
                        FOR UPDATE
                        """;
                try (PreparedStatement statement = connection.prepareStatement(enrollmentSql)) {
                    statement.setInt(1, enrollmentId);
                    try (ResultSet result = statement.executeQuery()) {
                        if (!result.next()) {
                            throw new IllegalArgumentException("No se encontró la inscripción.");
                        }
                        total = result.getBigDecimal(1);
                    }
                }

                BigDecimal paid = paidTotal(connection, enrollmentId);
                BigDecimal remaining = PaymentRules.remainingBalance(total, paid);
                BigDecimal normalizedAmount = PaymentRules.validateAmount(amount, remaining);
                BigDecimal newBalance = remaining.subtract(normalizedAmount)
                        .setScale(2, java.math.RoundingMode.UNNECESSARY);
                String folio = "REC-" + UUID.randomUUID().toString().toUpperCase();
                String insertSql = """
                        INSERT INTO pagos (
                            inscripcion_id, folio, monto, saldo_despues, metodo_pago, usuario_id
                        ) VALUES (?, ?, ?, ?, ?, ?)
                        """;
                long paymentId;
                try (PreparedStatement statement = connection.prepareStatement(
                        insertSql, Statement.RETURN_GENERATED_KEYS)) {
                    statement.setInt(1, enrollmentId);
                    statement.setString(2, folio);
                    statement.setBigDecimal(3, normalizedAmount);
                    statement.setBigDecimal(4, newBalance);
                    statement.setString(5, method);
                    statement.setLong(6, userId);
                    statement.executeUpdate();
                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("No se pudo obtener el folio del pago.");
                        }
                        paymentId = keys.getLong(1);
                    }
                }
                Payment payment = findById(connection, paymentId);
                connection.commit();
                return payment;
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    public List<Payment> findAll() throws SQLException {
        List<Payment> payments = new ArrayList<>();
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     PAYMENT_SELECT + " ORDER BY p.pagado_en DESC, p.id DESC");
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                payments.add(map(result));
            }
        }
        return payments;
    }

    public BigDecimal totalPaid() throws SQLException {
        String sql = "SELECT COALESCE(SUM(monto), 0) FROM pagos WHERE estado = 'REGISTRADO'";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            result.next();
            return result.getBigDecimal(1);
        }
    }

    public List<Payment> findByEnrollment(int enrollmentId) throws SQLException {
        List<Payment> payments = new ArrayList<>();
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     PAYMENT_SELECT + " WHERE p.inscripcion_id = ? ORDER BY p.pagado_en DESC");
        ) {
            statement.setInt(1, enrollmentId);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    payments.add(map(result));
                }
            }
        }
        return payments;
    }

    public void annulPayment(long paymentId, AppUser actor, String reason) throws SQLException {
        if (actor == null || !actor.isAdministrator() || !actor.active()) {
            throw new SecurityException("Solo un administrador activo puede anular pagos.");
        }
        String normalizedReason = reason == null ? "" : reason.trim();
        if (normalizedReason.length() < 5 || normalizedReason.length() > 255) {
            throw new IllegalArgumentException(
                    "Escribe un motivo de anulación de entre 5 y 255 caracteres.");
        }

        try (Connection connection = Database.getConnection()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement userStatement = connection.prepareStatement(
                        "SELECT id FROM usuarios_sistema "
                                + "WHERE id = ? AND rol = 'ADMINISTRADOR' AND activo = TRUE "
                                + "FOR UPDATE")) {
                    userStatement.setLong(1, actor.id());
                    try (ResultSet user = userStatement.executeQuery()) {
                        if (!user.next()) {
                            throw new SecurityException(
                                    "La cuenta ya no tiene permisos de administrador activos.");
                        }
                    }
                }

                String enrollmentLock = """
                        SELECT inscripcion_id FROM pagos WHERE id = ? FOR UPDATE
                        """;
                long enrollmentId;
                try (PreparedStatement statement = connection.prepareStatement(enrollmentLock)) {
                    statement.setLong(1, paymentId);
                    try (ResultSet result = statement.executeQuery()) {
                        if (!result.next()) {
                            throw new IllegalArgumentException("No se encontró el pago seleccionado.");
                        }
                        enrollmentId = result.getLong(1);
                    }
                }
                try (PreparedStatement enrollment = connection.prepareStatement(
                        "SELECT id FROM inscripciones WHERE id = ? FOR UPDATE")) {
                    enrollment.setLong(1, enrollmentId);
                    try (ResultSet result = enrollment.executeQuery()) {
                        if (!result.next()) {
                            throw new SQLException("No se encontró la inscripción del pago.");
                        }
                    }
                }

                String updateSql = """
                        UPDATE pagos
                        SET estado = 'ANULADO', motivo_anulacion = ?,
                            anulado_en = CURRENT_TIMESTAMP, anulado_por = ?
                        WHERE id = ? AND estado = 'REGISTRADO'
                        """;
                try (PreparedStatement update = connection.prepareStatement(updateSql)) {
                    update.setString(1, normalizedReason);
                    update.setLong(2, actor.id());
                    update.setLong(3, paymentId);
                    if (update.executeUpdate() != 1) {
                        throw new IllegalArgumentException("El pago ya fue anulado.");
                    }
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

    private Payment findById(Connection connection, long paymentId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                PAYMENT_SELECT + " WHERE p.id = ?")) {
            statement.setLong(1, paymentId);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new SQLException("No se pudo volver a cargar el recibo del pago.");
                }
                return map(result);
            }
        }
    }

    private static BigDecimal paidTotal(Connection connection, int enrollmentId)
            throws SQLException {
        String sql = """
                SELECT COALESCE(SUM(monto), 0) FROM pagos
                WHERE inscripcion_id = ? AND estado = 'REGISTRADO'
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, enrollmentId);
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return result.getBigDecimal(1);
            }
        }
    }

    private static Payment map(ResultSet result) throws SQLException {
        Timestamp timestamp = result.getTimestamp("pagado_en");
        LocalDateTime paidAt = timestamp == null ? null : timestamp.toLocalDateTime();
        Timestamp annulledTimestamp = result.getTimestamp("anulado_en");
        LocalDateTime annulledAt = annulledTimestamp == null
                ? null : annulledTimestamp.toLocalDateTime();
        return new Payment(
                result.getLong("id"),
                result.getLong("inscripcion_id"),
                result.getString("folio"),
                result.getBigDecimal("monto"),
                result.getBigDecimal("saldo_despues"),
                result.getString("metodo_pago"),
                paidAt,
                result.getString("usuario"),
                result.getString("matricula"),
                result.getString("nombre_alumno"),
                result.getString("estado"),
                result.getString("motivo_anulacion"),
                annulledAt,
                result.getString("anulador"));
    }
}
