package mx.edu.inscripciones;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.awt.Component;
import java.awt.GridLayout;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

public final class Database {
    private static final String DEFAULT_URL =
            "jdbc:mysql://localhost:3306/escuela_inscripciones?serverTimezone=UTC";
    private static String connectionUrl;
    private static String connectionUser;
    private static String connectionPassword;

    private Database() {
    }

    public static boolean configureAndTest(Component parent) {
        String url = environment("DB_URL", DEFAULT_URL);
        String user = environment("DB_USER", "");
        String password = environment("DB_PASSWORD", "");

        if (user.isBlank()) {
            user = "root";
        } else {
            try {
                testAndConfigure(url, user, password);
                return true;
            } catch (SQLException exception) {
                JOptionPane.showMessageDialog(
                        parent,
                        connectionError(exception),
                        "No se pudo conectar a MySQL",
                        JOptionPane.ERROR_MESSAGE);
            }
        }

        while (true) {
            JTextField userField = new JTextField(user, 20);
            JPasswordField passwordField = new JPasswordField(20);
            JPanel fields = new JPanel(new GridLayout(0, 2, 6, 6));
            fields.add(new JLabel("Usuario de MySQL:"));
            fields.add(userField);
            fields.add(new JLabel("Contraseña:"));
            fields.add(passwordField);

            int choice = JOptionPane.showConfirmDialog(
                    parent,
                    fields,
                    "Conectar con MySQL",
                    JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.PLAIN_MESSAGE);
            if (choice != JOptionPane.OK_OPTION) {
                return false;
            }

            user = userField.getText().trim();
            password = new String(passwordField.getPassword());
            if (user.isBlank()) {
                JOptionPane.showMessageDialog(
                        parent,
                        "Escribe el usuario de MySQL.",
                        "Falta el usuario",
                        JOptionPane.WARNING_MESSAGE);
                continue;
            }

            try {
                testAndConfigure(url, user, password);
                return true;
            } catch (SQLException exception) {
                JOptionPane.showMessageDialog(
                        parent,
                        connectionError(exception),
                        "No se pudo conectar a MySQL",
                        JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    public static Connection getConnection() throws SQLException {
        if (connectionUser == null) {
            throw new SQLException("La conexión con MySQL no se ha configurado.");
        }
        return DriverManager.getConnection(connectionUrl, connectionUser, connectionPassword);
    }

    private static void testAndConfigure(String url, String user, String password)
            throws SQLException {
        try (Connection ignored = DriverManager.getConnection(url, user, password)) {
            connectionUrl = url;
            connectionUser = user;
            connectionPassword = password;
        }
    }

    private static String connectionError(SQLException exception) {
        return "Revisa que MySQL esté iniciado y que el usuario y la contraseña sean correctos."
                + "\nURL: " + environment("DB_URL", DEFAULT_URL)
                + "\nDetalle: " + exception.getMessage();
    }

    private static String environment(String key, String defaultValue) {
        String value = System.getenv(key);
        return value == null ? defaultValue : value;
    }
}
