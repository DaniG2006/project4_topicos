package mx.edu.inscripciones;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Locale;
import java.util.Set;

public final class Database {
    private static final String DEFAULT_URL =
            "jdbc:mysql://localhost:3306/escuela_inscripciones?serverTimezone=UTC";
    private static String connectionUrl;
    private static String connectionUser;
    private static String connectionPassword;

    private Database() {
    }

    public static void configureAndTest(String user, String password) throws SQLException {
        String url = environment("DB_URL", DEFAULT_URL);
        testAndConfigure(url, user, password);
    }

    public static void initializeSchema() throws SQLException {
        String createUsers = """
                CREATE TABLE IF NOT EXISTS usuarios_sistema (
                    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
                    usuario VARCHAR(50) NOT NULL,
                    password_hash VARCHAR(255) NOT NULL,
                    rol ENUM('ADMINISTRADOR', 'CAPTURISTA') NOT NULL,
                    activo BOOLEAN NOT NULL DEFAULT TRUE,
                    creado_en TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    UNIQUE KEY uq_usuarios_sistema_usuario (usuario)
                )
                """;
        String createPayments = """
                CREATE TABLE IF NOT EXISTS pagos (
                    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
                    inscripcion_id INT NOT NULL,
                    folio VARCHAR(40) NOT NULL,
                    monto DECIMAL(10, 2) NOT NULL,
                    saldo_despues DECIMAL(10, 2) NOT NULL,
                    metodo_pago ENUM('EFECTIVO', 'TRANSFERENCIA', 'TARJETA') NOT NULL,
                    pagado_en TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    estado ENUM('REGISTRADO', 'ANULADO') NOT NULL DEFAULT 'REGISTRADO',
                    motivo_anulacion VARCHAR(255) NULL,
                    anulado_en TIMESTAMP NULL,
                    usuario_id BIGINT NOT NULL,
                    anulado_por BIGINT NULL,
                    UNIQUE KEY uq_pagos_folio (folio),
                    CONSTRAINT chk_pagos_monto CHECK (monto > 0),
                    CONSTRAINT fk_pagos_inscripcion FOREIGN KEY (inscripcion_id)
                        REFERENCES inscripciones (id) ON DELETE RESTRICT,
                    CONSTRAINT fk_pagos_usuario FOREIGN KEY (usuario_id)
                        REFERENCES usuarios_sistema (id) ON DELETE RESTRICT,
                    CONSTRAINT fk_pagos_anulador FOREIGN KEY (anulado_por)
                        REFERENCES usuarios_sistema (id) ON DELETE RESTRICT,
                    INDEX ix_pagos_inscripcion_fecha (inscripcion_id, pagado_en),
                    INDEX ix_pagos_fecha (pagado_en)
                )
                """;
        try (Connection connection = getConnection();
             Statement statement = connection.createStatement()) {
            statement.execute(createUsers);
            statement.execute(createPayments);
            ensureColumn(connection, statement, "estado",
                    "ALTER TABLE pagos ADD COLUMN estado "
                            + "ENUM('REGISTRADO', 'ANULADO') NOT NULL DEFAULT 'REGISTRADO'");
            ensureColumn(connection, statement, "motivo_anulacion",
                    "ALTER TABLE pagos ADD COLUMN motivo_anulacion VARCHAR(255) NULL");
            ensureColumn(connection, statement, "anulado_en",
                    "ALTER TABLE pagos ADD COLUMN anulado_en TIMESTAMP NULL");
            ensureColumn(connection, statement, "anulado_por",
                    "ALTER TABLE pagos ADD COLUMN anulado_por BIGINT NULL");
            ensureForeignKey(connection, statement, "fk_pagos_anulador");
        }
    }

    private static void ensureColumn(
            Connection connection, Statement statement, String column, String alterSql)
            throws SQLException {
        Set<String> columns = new java.util.HashSet<>();
        DatabaseMetaData metadata = connection.getMetaData();
        try (ResultSet result = metadata.getColumns(
                connection.getCatalog(), null, "pagos", null)) {
            while (result.next()) {
                columns.add(result.getString("COLUMN_NAME").toLowerCase(Locale.ROOT));
            }
        }
        if (!columns.contains(column.toLowerCase(Locale.ROOT))) {
            statement.execute(alterSql);
        }
    }

    private static void ensureForeignKey(
            Connection connection, Statement statement, String constraintName)
            throws SQLException {
        DatabaseMetaData metadata = connection.getMetaData();
        try (ResultSet keys = metadata.getImportedKeys(
                connection.getCatalog(), null, "pagos")) {
            while (keys.next()) {
                if (constraintName.equalsIgnoreCase(keys.getString("FK_NAME"))) {
                    return;
                }
            }
        }
        statement.execute("ALTER TABLE pagos ADD CONSTRAINT " + constraintName
                + " FOREIGN KEY (anulado_por) REFERENCES usuarios_sistema (id) "
                + "ON DELETE RESTRICT");
    }

    public static Connection getConnection() throws SQLException {
        if (connectionUser == null) {
            throw new SQLException("La conexión con MySQL no se ha configurado.");
        }
        return DriverManager.getConnection(connectionUrl, connectionUser, connectionPassword);
    }

    public static void clearConfiguration() {
        connectionUrl = null;
        connectionUser = null;
        connectionPassword = null;
    }

    private static void testAndConfigure(String url, String user, String password)
            throws SQLException {
        try (Connection ignored = DriverManager.getConnection(url, user, password)) {
            connectionUrl = url;
            connectionUser = user;
            connectionPassword = password;
        }
    }

    private static String environment(String key, String defaultValue) {
        String value = System.getenv(key);
        return value == null ? defaultValue : value;
    }
}
