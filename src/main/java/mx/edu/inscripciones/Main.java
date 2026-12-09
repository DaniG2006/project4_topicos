package mx.edu.inscripciones;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (ClassNotFoundException | InstantiationException
                    | IllegalAccessException | UnsupportedLookAndFeelException exception) {
                JOptionPane.showMessageDialog(
                        null,
                        "No se pudo aplicar el estilo del sistema: " + exception.getMessage(),
                        "Aviso",
                        JOptionPane.WARNING_MESSAGE);
            }
            showDatabaseLoginFrame();
        });
    }

    private static void showDatabaseLoginFrame() {
        new LoginFrame(Main::showApplicationLogin).setVisible(true);
    }

    private static void showApplicationLogin() {
        new SystemLoginFrame(user -> new EnrollmentFrame(user, Main::showApplicationLogin)
                .setVisible(true)).setVisible(true);
    }
}
