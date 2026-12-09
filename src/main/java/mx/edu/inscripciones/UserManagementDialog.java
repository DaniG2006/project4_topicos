package mx.edu.inscripciones;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.sql.SQLException;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

public final class UserManagementDialog extends JDialog {
    private final AuthService auth;
    private final AppUser administrator;
    private final JTextField usernameField = new JTextField(16);
    private final JPasswordField passwordField = new JPasswordField(16);
    private final JPasswordField confirmationField = new JPasswordField(16);
    private final JComboBox<AppRole> roleField = new JComboBox<>(AppRole.values());
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"Usuario", "Rol", "Estado"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private List<AppUser> users = List.of();

    public UserManagementDialog(JFrame owner, AppUser administrator, AuthService auth) {
        super(owner, "Administrar usuarios", true);
        this.administrator = administrator;
        this.auth = auth;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(700, 470);
        setLocationRelativeTo(owner);

        JPanel createPanel = new JPanel(new GridLayout(0, 2, 8, 8));
        createPanel.setBorder(BorderFactory.createTitledBorder("Crear cuenta"));
        createPanel.add(new JLabel("Usuario"));
        createPanel.add(usernameField);
        createPanel.add(new JLabel("Contraseña"));
        createPanel.add(passwordField);
        createPanel.add(new JLabel("Confirmar contraseña"));
        createPanel.add(confirmationField);
        createPanel.add(new JLabel("Rol"));
        roleField.setRenderer(new DefaultListCellRenderer() {
            @Override
            public java.awt.Component getListCellRendererComponent(
                    JList<?> list, Object value, int index, boolean selected, boolean focus) {
                super.getListCellRendererComponent(list, value, index, selected, focus);
                if (value instanceof AppRole role) {
                    setText(role.label());
                }
                return this;
            }
        });
        createPanel.add(roleField);
        JButton createButton = new JButton("Crear usuario");
        createButton.addActionListener(event -> createUser());
        createPanel.add(new JLabel());
        createPanel.add(createButton);

        table.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);
        JScrollPane tableScroll = new JScrollPane(table);
        JButton deactivateButton = new JButton("Desactivar seleccionado");
        deactivateButton.addActionListener(event -> deactivateSelected());
        JButton closeButton = new JButton("Cerrar");
        closeButton.addActionListener(event -> dispose());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.TRAILING));
        actions.add(deactivateButton);
        actions.add(closeButton);

        add(createPanel, BorderLayout.NORTH);
        add(tableScroll, BorderLayout.CENTER);
        add(actions, BorderLayout.SOUTH);
        refreshUsers();
    }

    private void createUser() {
        char[] password = passwordField.getPassword();
        char[] confirmation = confirmationField.getPassword();
        if (!java.util.Arrays.equals(password, confirmation)) {
            java.util.Arrays.fill(password, '\0');
            java.util.Arrays.fill(confirmation, '\0');
            showError("Las contraseñas no coinciden.");
            return;
        }
        try {
            auth.createUser(
                    administrator,
                    usernameField.getText(),
                    password,
                    (AppRole) roleField.getSelectedItem());
            usernameField.setText("");
            passwordField.setText("");
            confirmationField.setText("");
            refreshUsers();
            JOptionPane.showMessageDialog(
                    this, "La cuenta se creó correctamente.", "Usuario creado",
                    JOptionPane.INFORMATION_MESSAGE);
        } catch (IllegalArgumentException exception) {
            showError(exception.getMessage());
        } catch (SecurityException exception) {
            showError(exception.getMessage());
        } catch (SQLException exception) {
            if (exception.getErrorCode() == 1062) {
                showError("Ese nombre de usuario ya está registrado.");
            } else {
                showError("No se pudo crear la cuenta: " + exception.getMessage());
            }
        } finally {
            java.util.Arrays.fill(password, '\0');
            java.util.Arrays.fill(confirmation, '\0');
        }
    }

    private void deactivateSelected() {
        int selectedRow = table.getSelectedRow();
        if (selectedRow < 0) {
            showError("Selecciona una cuenta de la lista.");
            return;
        }
        AppUser selected = users.get(table.convertRowIndexToModel(selectedRow));
        if (!selected.active()) {
            showError("Esa cuenta ya está desactivada.");
            return;
        }
        int choice = JOptionPane.showConfirmDialog(
                this,
                "¿Desactivar la cuenta de " + selected.username() + "?",
                "Confirmar desactivación",
                JOptionPane.YES_NO_OPTION);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            auth.deactivateUser(administrator, selected.id());
            refreshUsers();
        } catch (IllegalArgumentException | SecurityException | SQLException exception) {
            showError(exception.getMessage());
        }
    }

    private void refreshUsers() {
        try {
            users = auth.listUsers();
            model.setRowCount(0);
            for (AppUser user : users) {
                model.addRow(new Object[]{
                        user.username(),
                        user.role().label(),
                        user.active() ? "Activo" : "Inactivo"
                });
            }
        } catch (SQLException exception) {
            showError("No se pudieron cargar las cuentas: " + exception.getMessage());
        }
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(
                this, message, "Administración de usuarios", JOptionPane.ERROR_MESSAGE);
    }
}
