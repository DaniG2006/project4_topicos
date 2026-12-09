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
import java.util.Arrays;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.plaf.basic.BasicButtonUI;

public final class SystemLoginFrame extends JFrame {
    private static final Color BLACK = new Color(24, 24, 24);
    private static final Color DARK_GRAY = new Color(65, 65, 65);
    private static final Color GRAY = new Color(90, 90, 90);
    private static final Color LIGHT_GRAY = new Color(242, 242, 242);
    private static final Color WHITE = Color.WHITE;

    private final AuthService auth = new AuthService(new UserRepository());
    private final JTextField usernameField = new JTextField(22);
    private final JPasswordField passwordField = new JPasswordField(22);
    private final JPasswordField confirmationField = new JPasswordField(22);
    private final JLabel confirmationLabel = new JLabel("Confirmar contraseña");
    private final JLabel statusLabel = new JLabel("Verificando configuración...");
    private final JButton submitButton = new JButton();
    private final Consumer<AppUser> onLogin;
    private boolean initialSetup;

    public SystemLoginFrame(Consumer<AppUser> onLogin) {
        super("Acceso al sistema de inscripciones");
        this.onLogin = onLogin;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);
        setSize(470, 390);
        setLocationRelativeTo(null);

        JPanel header = new JPanel(new BorderLayout(0, 5));
        header.setBackground(BLACK);
        header.setBorder(BorderFactory.createEmptyBorder(22, 28, 22, 28));
        JLabel title = new JLabel("Inscripciones escolares");
        title.setForeground(WHITE);
        title.setFont(new Font("Segoe UI", Font.BOLD, 24));
        JLabel subtitle = new JLabel("Acceso personal · Administrador y Capturista");
        subtitle.setForeground(new Color(220, 220, 220));
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        header.add(title, BorderLayout.NORTH);
        header.add(subtitle, BorderLayout.SOUTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(WHITE);
        form.setBorder(BorderFactory.createEmptyBorder(22, 28, 20, 28));
        addField(form, "Usuario", usernameField, 0);
        addField(form, "Contraseña", passwordField, 1);
        addField(form, confirmationLabel, confirmationField, 2);
        confirmationLabel.setVisible(false);
        confirmationField.setVisible(false);
        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        statusLabel.setForeground(GRAY);
        GridBagConstraints status = new GridBagConstraints();
        status.gridx = 0;
        status.gridy = 3;
        status.gridwidth = 2;
        status.anchor = GridBagConstraints.WEST;
        status.insets = new Insets(8, 0, 10, 0);
        form.add(statusLabel, status);
        configureButton();
        GridBagConstraints button = new GridBagConstraints();
        button.gridx = 0;
        button.gridy = 4;
        button.gridwidth = 2;
        button.fill = GridBagConstraints.HORIZONTAL;
        form.add(submitButton, button);
        getRootPane().setDefaultButton(submitButton);

        JPanel content = new JPanel(new BorderLayout());
        content.setBackground(LIGHT_GRAY);
        content.setBorder(BorderFactory.createLineBorder(new Color(215, 215, 215)));
        content.add(header, BorderLayout.NORTH);
        content.add(form, BorderLayout.CENTER);
        setContentPane(content);
        setMinimumSize(new Dimension(470, 390));

        setFormEnabled(false);
        submitButton.setText("Cargando...");
        initializeMode();
    }

    private void initializeMode() {
        new SwingWorker<Boolean, Void>() {
            @Override
            protected Boolean doInBackground() throws SQLException {
                return auth.needsInitialAdministrator();
            }

            @Override
            protected void done() {
                try {
                    initialSetup = get();
                    confirmationLabel.setVisible(initialSetup);
                    confirmationField.setVisible(initialSetup);
                    statusLabel.setText(initialSetup
                            ? "Crea la primera cuenta con rol de administrador."
                                    + " Usa 10+ caracteres, mayúsculas, minúsculas y números."
                            : "Ingresa tu cuenta del sistema.");
                    submitButton.setText(initialSetup
                            ? "Crear cuenta administrador" : "Iniciar sesión");
                    setFormEnabled(true);
                    pack();
                    setSize(470, Math.max(390, getHeight()));
                    setLocationRelativeTo(null);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    showError("Se interrumpió la verificación de cuentas.");
                } catch (ExecutionException exception) {
                    showError("No se pudieron consultar las cuentas: "
                            + exception.getCause().getMessage());
                }
            }
        }.execute();
    }

    private void submit() {
        String username = usernameField.getText().trim();
        char[] password = passwordField.getPassword();
        char[] confirmation = confirmationField.getPassword();
        if (initialSetup && !Arrays.equals(password, confirmation)) {
            Arrays.fill(password, '\0');
            Arrays.fill(confirmation, '\0');
            showError("Las contraseñas no coinciden.");
            confirmationField.requestFocusInWindow();
            return;
        }

        setFormEnabled(false);
        statusLabel.setText(initialSetup ? "Creando administrador..." : "Verificando acceso...");
        new SwingWorker<AppUser, Void>() {
            @Override
            protected AppUser doInBackground() throws Exception {
                try {
                    if (initialSetup) {
                        return auth.createInitialAdministrator(username, password);
                    }
                    Optional<AppUser> user = auth.authenticate(username, password);
                    return user.orElseThrow(() ->
                            new IllegalArgumentException("Usuario o contraseña incorrectos."));
                } finally {
                    Arrays.fill(password, '\0');
                    Arrays.fill(confirmation, '\0');
                }
            }

            @Override
            protected void done() {
                setFormEnabled(true);
                try {
                    AppUser user = get();
                    dispose();
                    onLogin.accept(user);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    showError("Se interrumpió la verificación del acceso.");
                } catch (ExecutionException exception) {
                    Throwable cause = exception.getCause();
                    showError(cause.getMessage() == null
                            ? "No se pudo completar el acceso." : cause.getMessage());
                    passwordField.setText("");
                    confirmationField.setText("");
                    passwordField.requestFocusInWindow();
                }
            }
        }.execute();
    }

    private void setFormEnabled(boolean enabled) {
        usernameField.setEnabled(enabled);
        passwordField.setEnabled(enabled);
        confirmationField.setEnabled(enabled);
        submitButton.setEnabled(enabled);
    }

    private void showError(String message) {
        statusLabel.setText(message);
        JOptionPane.showMessageDialog(this, message, "Acceso al sistema", JOptionPane.ERROR_MESSAGE);
    }

    private void configureButton() {
        submitButton.setUI(new BasicButtonUI() {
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
        submitButton.setFont(new Font("Segoe UI", Font.BOLD, 14));
        submitButton.setForeground(WHITE);
        submitButton.setFocusPainted(false);
        submitButton.setRolloverEnabled(true);
        submitButton.setOpaque(false);
        submitButton.setContentAreaFilled(false);
        submitButton.setBorder(BorderFactory.createEmptyBorder(10, 18, 10, 18));
        submitButton.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        submitButton.getModel().addChangeListener(event -> submitButton.repaint());
        submitButton.addActionListener(event -> submit());
    }

    private static void addField(
            JPanel form, String labelText, JTextField field, int row) {
        addField(form, new JLabel(labelText), field, row);
    }

    private static void addField(
            JPanel form, JLabel label, JTextField field, int row) {
        label.setFont(new Font("Segoe UI", Font.BOLD, 13));
        GridBagConstraints labelConstraints = new GridBagConstraints();
        labelConstraints.gridx = 0;
        labelConstraints.gridy = row;
        labelConstraints.anchor = GridBagConstraints.WEST;
        labelConstraints.insets = new Insets(0, 0, 7, 12);
        form.add(label, labelConstraints);

        field.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        GridBagConstraints fieldConstraints = new GridBagConstraints();
        fieldConstraints.gridx = 1;
        fieldConstraints.gridy = row;
        fieldConstraints.weightx = 1;
        fieldConstraints.fill = GridBagConstraints.HORIZONTAL;
        fieldConstraints.insets = new Insets(0, 0, 7, 0);
        form.add(field, fieldConstraints);
    }
}
