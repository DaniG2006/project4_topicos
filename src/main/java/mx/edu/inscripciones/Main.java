package mx.edu.inscripciones;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception exception) {
                JOptionPane.showMessageDialog(
                        null,
                        "No se pudo aplicar el estilo del sistema: " + exception.getMessage(),
                        "Aviso",
                        JOptionPane.WARNING_MESSAGE);
            }
            if (!Database.configureAndTest(null)) {
                return;
            }
            new EnrollmentFrame().setVisible(true);
        });
    }
}
