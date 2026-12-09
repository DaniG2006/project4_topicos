package mx.edu.inscripciones;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.sql.SQLException;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.SwingUtilities;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.plaf.basic.BasicButtonUI;

public final class LoginFrame extends JFrame {
    private static final Color BLACK = new Color(24, 24, 24);
    private static final Color DARK_GRAY = new Color(65, 65, 65);
    private static final Color LIGHT_GRAY = new Color(242, 242, 242);
    private static final Color LINE_GRAY = new Color(215, 215, 215);
    private static final Color WHITE = Color.WHITE;

    private final JTextField usernameField = new JTextField(22);
    private final JPasswordField passwordField = new JPasswordField(22);
    private final JButton loginButton = new JButton("Iniciar sesión");
    private final JLabel statusLabel = new JLabel("Conecta la aplicación con la base de datos.");
    private final Runnable onLogin;

    public LoginFrame(Runnable onLogin) {
        super("Conexión de la aplicación a MySQL");
        this.onLogin = onLogin;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);
        setSize(440, 350);
        setLocationRelativeTo(null);

        JPanel header = new JPanel(new BorderLayout(0, 6));
        header.setBackground(BLACK);
        header.setBorder(BorderFactory.createEmptyBorder(22, 28, 22, 28));
        JLabel title = new JLabel("Configuración de conexión");
        title.setForeground(WHITE);
        title.setFont(new Font("Segoe UI", Font.BOLD, 24));
        JLabel subtitle = new JLabel("Esta cuenta técnica no es tu usuario del sistema.");
        subtitle.setForeground(new Color(220, 220, 220));
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        JPanel titles = new JPanel(new BorderLayout(0, 4));
        titles.setOpaque(false);
        titles.add(title, BorderLayout.NORTH);
        titles.add(subtitle, BorderLayout.SOUTH);
        header.add(titles, BorderLayout.CENTER);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(WHITE);
        form.setBorder(BorderFactory.createEmptyBorder(22, 28, 18, 28));
        usernameField.setText(environment("DB_USER", "root"));
        passwordField.setText(environment("DB_PASSWORD", ""));
        addField(form, "Usuario de base de datos", usernameField, 0);
        addField(form, "Contraseña de base de datos", passwordField, 1);
        statusLabel.setForeground(new Color(90, 90, 90));
        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        GridBagConstraints status = new GridBagConstraints();
        status.gridx = 0;
        status.gridy = 2;
        status.gridwidth = 2;
        status.anchor = GridBagConstraints.WEST;
        status.insets = new Insets(8, 0, 10, 0);
        form.add(statusLabel, status);
        styleLoginButton();
        loginButton.addActionListener(event -> attemptLogin());
        GridBagConstraints button = new GridBagConstraints();
        button.gridx = 0;
        button.gridy = 3;
        button.gridwidth = 2;
        button.fill = GridBagConstraints.HORIZONTAL;
        button.insets = new Insets(2, 0, 0, 0);
        form.add(loginButton, button);
        getRootPane().setDefaultButton(loginButton);

        JPanel content = new JPanel(new BorderLayout());
        content.setBackground(LIGHT_GRAY);
        content.setBorder(BorderFactory.createLineBorder(LINE_GRAY));
        content.add(header, BorderLayout.NORTH);
        content.add(form, BorderLayout.CENTER);
        setContentPane(content);
        setMinimumSize(new Dimension(440, 350));
        if (!environment("DB_USER", "").isBlank()) {
            SwingUtilities.invokeLater(this::attemptLogin);
        }
    }

    private void attemptLogin() {
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());
        if (username.isBlank()) {
            JOptionPane.showMessageDialog(
                    this,
                    "Escribe el usuario de base de datos.",
                    "Falta el usuario",
                    JOptionPane.WARNING_MESSAGE);
            usernameField.requestFocusInWindow();
            return;
        }

        setLoginInProgress(true);
        statusLabel.setText("Verificando conexión...");
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws SQLException {
                Database.configureAndTest(username, password);
                Database.initializeSchema();
                return null;
            }

            @Override
            protected void done() {
                setLoginInProgress(false);
                try {
                    get();
                    dispose();
                    onLogin.run();
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    showConnectionError("La verificación de conexión fue interrumpida.");
                } catch (ExecutionException exception) {
                    Throwable cause = exception.getCause();
                    String detail = cause instanceof SQLException
                            ? cause.getMessage()
                            : cause.toString();
                    showConnectionError(detail);
                }
            }
        }.execute();
    }

    private void setLoginInProgress(boolean inProgress) {
        loginButton.setEnabled(!inProgress);
        usernameField.setEnabled(!inProgress);
        passwordField.setEnabled(!inProgress);
    }

    private void styleLoginButton() {
        loginButton.setUI(new BasicButtonUI() {
            @Override
            public void paint(Graphics graphics, javax.swing.JComponent component) {
                JButton button = (JButton) component;
                var model = button.getModel();
                Color background = !button.isEnabled()
                        ? LIGHT_GRAY
                        : model.isPressed() && model.isArmed()
                                ? DARK_GRAY
                                : model.isRollover() ? DARK_GRAY : BLACK;
                Graphics2D drawing = (Graphics2D) graphics.create();
                drawing.setColor(background);
                drawing.fillRoundRect(0, 0, button.getWidth(), button.getHeight(), 8, 8);
                drawing.dispose();
                button.setForeground(button.isEnabled() ? WHITE : DARK_GRAY);
                super.paint(graphics, component);
            }
        });
        loginButton.setFont(new Font("Segoe UI", Font.BOLD, 14));
        loginButton.setFocusPainted(false);
        loginButton.setRolloverEnabled(true);
        loginButton.setOpaque(false);
        loginButton.setContentAreaFilled(false);
        loginButton.setBorder(BorderFactory.createEmptyBorder(10, 18, 10, 18));
        loginButton.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        loginButton.getModel().addChangeListener(event -> loginButton.repaint());
    }

    private void showConnectionError(String detail) {
        statusLabel.setText("No se pudo establecer la conexión.");
        JOptionPane.showMessageDialog(
                this,
                "Verifica que MySQL esté iniciado, que la base "
                        + "escuela_inscripciones exista y que las credenciales sean correctas."
                        + "\nDetalle: " + detail,
                "No se pudo conectar a MySQL",
                JOptionPane.ERROR_MESSAGE);
        passwordField.requestFocusInWindow();
    }

    private static void addField(JPanel form, String labelText, JTextField field, int row) {
        GridBagConstraints label = new GridBagConstraints();
        label.gridx = 0;
        label.gridy = row;
        label.anchor = GridBagConstraints.WEST;
        label.insets = new Insets(0, 0, 6, 12);
        JLabel text = new JLabel(labelText);
        text.setFont(new Font("Segoe UI", Font.BOLD, 13));
        form.add(text, label);

        GridBagConstraints input = new GridBagConstraints();
        input.gridx = 1;
        input.gridy = row;
        input.weightx = 1;
        input.fill = GridBagConstraints.HORIZONTAL;
        input.insets = new Insets(0, 0, 6, 0);
        field.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        form.add(field, input);
    }

    private static String environment(String key, String defaultValue) {
        String value = System.getenv(key);
        return value == null ? defaultValue : value;
    }
}
