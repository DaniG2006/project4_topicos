package mx.edu.inscripciones;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.plaf.basic.BasicButtonUI;

public final class PaymentsPanel extends JPanel {
    private static final Color BLACK = new Color(24, 24, 24);
    private static final Color LIGHT_GRAY = new Color(242, 242, 242);
    private static final Color WHITE = Color.WHITE;
    private static final NumberFormat CURRENCY =
            NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-MX"));
    private static final String[] METHODS = {"EFECTIVO", "TRANSFERENCIA", "TARJETA"};

    private final AppUser user;
    private final Runnable onPaymentRecorded;
    private final EnrollmentRepository enrollments = new EnrollmentRepository();
    private final PaymentRepository payments = new PaymentRepository();
    private final JTextField enrollmentNumber = new JTextField(13);
    private final JTextField amountField = new JTextField(10);
    private final JComboBox<String> methodField = new JComboBox<>(
            new String[]{"Efectivo", "Transferencia", "Tarjeta"});
    private final JLabel studentLabel = new JLabel("Selecciona una matrícula para consultar.");
    private final JLabel balanceLabel = new JLabel("Saldo pendiente: —");
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{"Folio", "Matrícula", "Alumno", "Monto", "Saldo", "Método",
                    "Fecha", "Usuario", "Estado"},
            0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);
    private List<Payment> visiblePayments = new ArrayList<>();
    private Enrollment selectedEnrollment;

    public PaymentsPanel(AppUser user, Runnable onPaymentRecorded) {
        this.user = user;
        this.onPaymentRecorded = onPaymentRecorded;
        setLayout(new BorderLayout(0, 12));
        setBackground(LIGHT_GRAY);
        setBorder(BorderFactory.createEmptyBorder(18, 24, 18, 24));

        JPanel lookup = new JPanel(new FlowLayout(FlowLayout.LEADING, 8, 8));
        lookup.setBackground(WHITE);
        lookup.setBorder(BorderFactory.createTitledBorder("Inscripción"));
        lookup.add(new JLabel("Matrícula"));
        lookup.add(enrollmentNumber);
        JButton lookupButton = new JButton("Consultar");
        lookupButton.addActionListener(event -> loadEnrollment());
        styleButton(lookupButton, true);
        lookup.add(lookupButton);
        JButton allButton = new JButton("Mostrar todos los pagos");
        allButton.addActionListener(event -> loadAllPayments());
        styleButton(allButton, false);
        lookup.add(allButton);
        lookup.add(studentLabel);

        JPanel register = new JPanel(new FlowLayout(FlowLayout.LEADING, 8, 8));
        register.setBackground(WHITE);
        register.setBorder(BorderFactory.createTitledBorder("Registrar pago"));
        register.add(new JLabel("Monto"));
        register.add(amountField);
        register.add(new JLabel("Método"));
        register.add(methodField);
        register.add(balanceLabel);
        JButton registerButton = new JButton("Registrar pago");
        registerButton.addActionListener(event -> registerPayment());
        styleButton(registerButton, true);
        register.add(registerButton);
        JButton receiptButton = new JButton("Guardar recibo seleccionado");
        receiptButton.addActionListener(event -> saveSelectedReceipt());
        styleButton(receiptButton, false);
        register.add(receiptButton);
        JButton annulButton = new JButton("Anular pago seleccionado");
        annulButton.setVisible(user.isAdministrator());
        annulButton.addActionListener(event -> annulSelectedPayment());
        styleButton(annulButton, false);
        register.add(annulButton);

        JPanel controls = new JPanel(new GridLayout(0, 1, 0, 8));
        controls.setOpaque(false);
        controls.add(lookup);
        controls.add(register);

        table.setAutoCreateRowSorter(true);
        table.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(30);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setBackground(WHITE);
        table.setForeground(BLACK);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(new Color(220, 220, 220));
        table.setSelectionBackground(new Color(225, 225, 225));
        table.setSelectionForeground(BLACK);
        table.setFillsViewportHeight(true);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setPreferredSize(new Dimension(0, 38));
        table.getTableHeader().setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable source, Object value, boolean selected, boolean focused,
                    int row, int column) {
                JLabel heading = (JLabel) super.getTableCellRendererComponent(
                        source, value, false, false, row, column);
                heading.setOpaque(true);
                heading.setHorizontalAlignment(LEFT);
                heading.setFont(new Font("Segoe UI", Font.BOLD, 13));
                heading.setForeground(WHITE);
                heading.setBackground(BLACK);
                heading.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(
                                0, 0, 1, 1, new Color(90, 90, 90)),
                        BorderFactory.createEmptyBorder(0, 10, 0, 8)));
                return heading;
            }
        });
        int[] columnWidths = {180, 125, 190, 100, 100, 125, 155, 130, 100};
        for (int column = 0; column < columnWidths.length; column++) {
            table.getColumnModel().getColumn(column).setPreferredWidth(columnWidths[column]);
        }
        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setBorder(BorderFactory.createLineBorder(new Color(215, 215, 215)));

        JButton reportButton = new JButton("Exportar reporte de pagos a PDF");
        reportButton.addActionListener(event -> exportPaymentsReport());
        styleButton(reportButton, true);
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.TRAILING));
        footer.setOpaque(false);
        footer.add(reportButton);

        add(controls, BorderLayout.NORTH);
        add(tableScroll, BorderLayout.CENTER);
        add(footer, BorderLayout.SOUTH);
        loadAllPayments();
    }

    private void loadEnrollment() {
        String number = enrollmentNumber.getText().trim();
        if (number.isEmpty()) {
            showError("Escribe una matrícula.");
            return;
        }
        try {
            Optional<Enrollment> result = enrollments.findByEnrollmentNumber(number);
            if (result.isEmpty()) {
                selectedEnrollment = null;
                studentLabel.setText("No se encontró esa inscripción.");
                balanceLabel.setText("Saldo pendiente: —");
                loadTable(List.of());
                return;
            }
            selectedEnrollment = result.get();
            studentLabel.setText(selectedEnrollment.studentName() + " · "
                    + selectedEnrollment.level() + " " + selectedEnrollment.grade());
            loadEnrollmentPayments();
        } catch (SQLException exception) {
            showError("No se pudo consultar la inscripción: " + exception.getMessage());
        }
    }

    private void loadEnrollmentPayments() throws SQLException {
        List<Payment> records = payments.findByEnrollment(selectedEnrollment.id());
        BigDecimal paid = records.stream()
                .filter(payment -> "REGISTRADO".equals(payment.status()))
                .map(Payment::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal balance = PaymentRules.remainingBalance(selectedEnrollment.finalFee(), paid);
        balanceLabel.setText("Saldo pendiente: " + CURRENCY.format(balance));
        loadTable(records);
    }

    private void loadAllPayments() {
        selectedEnrollment = null;
        studentLabel.setText("Consulta global de pagos.");
        balanceLabel.setText("Saldo pendiente: —");
        try {
            loadTable(payments.findAll());
        } catch (SQLException exception) {
            showError("No se pudieron cargar los pagos: " + exception.getMessage());
        }
    }

    private void registerPayment() {
        if (selectedEnrollment == null) {
            showError("Consulta una matrícula antes de registrar un pago.");
            return;
        }
        Payment payment;
        try {
            BigDecimal amount = new BigDecimal(amountField.getText().trim());
            String method = METHODS[methodField.getSelectedIndex()];
            payment = payments.recordPayment(
                    selectedEnrollment.id(), amount, method, user.id());
        } catch (NumberFormatException exception) {
            showError("Escribe un monto válido, por ejemplo 1500.00.");
            return;
        } catch (IllegalArgumentException exception) {
            showError(exception.getMessage());
            return;
        } catch (SecurityException exception) {
            showError(exception.getMessage());
            return;
        } catch (SQLException exception) {
            showError("No se pudo registrar el pago: " + exception.getMessage());
            return;
        }
        amountField.setText("");
        onPaymentRecorded.run();
        try {
            loadEnrollmentPayments();
        } catch (SQLException exception) {
            showError("El pago quedó registrado, pero no se pudo actualizar la lista: "
                    + exception.getMessage());
        }
        saveReceipt(payment);
    }

    private void saveSelectedReceipt() {
        int selectedRow = table.getSelectedRow();
        if (selectedRow < 0) {
            showError("Selecciona un pago para generar su recibo.");
            return;
        }
        Payment payment = visiblePayments.get(table.convertRowIndexToModel(selectedRow));
        saveReceipt(payment);
    }

    private void annulSelectedPayment() {
        int selectedRow = table.getSelectedRow();
        if (selectedRow < 0) {
            showError("Selecciona un pago registrado de la tabla.");
            return;
        }
        Payment payment = visiblePayments.get(table.convertRowIndexToModel(selectedRow));
        if (!"REGISTRADO".equals(payment.status())) {
            showError("Solo se pueden anular pagos que sigan registrados.");
            return;
        }
        String reason = JOptionPane.showInputDialog(
                this,
                "Escribe el motivo de anulación (5 a 255 caracteres):",
                "Anular pago " + payment.folio(),
                JOptionPane.WARNING_MESSAGE);
        if (reason == null) {
            return;
        }
        int confirmation = JOptionPane.showConfirmDialog(
                this,
                "¿Confirmas anular " + payment.folio() + " por "
                        + CURRENCY.format(payment.amount()) + "?\n"
                        + "El registro se conservará y el saldo pendiente se recalculará.",
                "Confirmar anulación",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (confirmation != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            payments.annulPayment(payment.id(), user, reason);
        } catch (IllegalArgumentException | SecurityException exception) {
            showError(exception.getMessage());
            return;
        } catch (SQLException exception) {
            showError("No se pudo anular el pago: " + exception.getMessage());
            return;
        }

        try {
            loadTable(selectedEnrollment == null
                    ? payments.findAll()
                    : payments.findByEnrollment(selectedEnrollment.id()));
            if (selectedEnrollment != null) {
                loadEnrollmentPayments();
            }
            onPaymentRecorded.run();
            JOptionPane.showMessageDialog(
                    this,
                    "El pago fue anulado. Se conservó su registro y el motivo.",
                    "Pago anulado",
                    JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException exception) {
            showError("El pago sí fue anulado, pero no se pudo actualizar la tabla: "
                    + exception.getMessage());
        }
    }

    private void saveReceipt(Payment payment) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Guardar recibo de pago");
        chooser.setFileFilter(new FileNameExtensionFilter("Documento PDF (*.pdf)", "pdf"));
        chooser.setSelectedFile(new File(payment.folio() + ".pdf"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File selected = ensurePdfExtension(chooser.getSelectedFile());
        if (selected.exists() && JOptionPane.showConfirmDialog(
                this, "El archivo ya existe. ¿Deseas reemplazarlo?",
                "Confirmar reemplazo", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            PaymentPdf.save(payment, selected.toPath());
            JOptionPane.showMessageDialog(
                    this, "El recibo se guardó en:\n" + selected.getAbsolutePath(),
                    "Recibo guardado", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException exception) {
            showError("El pago sí quedó registrado, pero no se pudo guardar el recibo: "
                    + exception.getMessage());
        }
    }

    private void exportPaymentsReport() {
        try {
            List<Payment> report = payments.findAll();
            JFileChooser chooser = new JFileChooser();
            chooser.setDialogTitle("Exportar reporte de pagos");
            chooser.setFileFilter(new FileNameExtensionFilter("Documento PDF (*.pdf)", "pdf"));
            chooser.setSelectedFile(new File("Reporte-pagos.pdf"));
            if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
                return;
            }
            File selected = ensurePdfExtension(chooser.getSelectedFile());
            if (selected.exists() && JOptionPane.showConfirmDialog(
                    this, "El archivo ya existe. ¿Deseas reemplazarlo?",
                    "Confirmar reemplazo", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
                return;
            }
            PaymentReportPdf.save(report, selected.toPath());
            JOptionPane.showMessageDialog(
                    this, "El reporte se guardó en:\n" + selected.getAbsolutePath(),
                    "Reporte guardado", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException | IOException exception) {
            showError("No se pudo exportar el reporte: " + exception.getMessage());
        }
    }

    private void loadTable(List<Payment> records) {
        visiblePayments = new ArrayList<>(records);
        tableModel.setRowCount(0);
        for (Payment payment : records) {
            tableModel.addRow(new Object[]{
                    payment.folio(),
                    payment.enrollmentNumber(),
                    payment.studentName(),
                    CURRENCY.format(payment.amount()),
                    CURRENCY.format(payment.balanceAfter()),
                    payment.method(),
                    payment.paidAt().format(
                            java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")),
                    payment.username(),
                    payment.status()
            });
        }
    }

    private static File ensurePdfExtension(File file) {
        if (file.getName().toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            return file;
        }
        return new File(file.getParentFile(), file.getName() + ".pdf");
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(
                this, message, "Pagos", JOptionPane.ERROR_MESSAGE);
    }

    private static void styleButton(JButton button, boolean primary) {
        Color normal = primary ? BLACK : WHITE;
        Color hover = primary ? new Color(65, 65, 65) : new Color(242, 242, 242);
        Color pressed = primary ? new Color(90, 90, 90) : new Color(220, 220, 220);
        Color text = primary ? WHITE : BLACK;
        button.setUI(new BasicButtonUI() {
            @Override
            public void paint(java.awt.Graphics graphics, javax.swing.JComponent component) {
                JButton current = (JButton) component;
                var model = current.getModel();
                Color background = !current.isEnabled()
                        ? new Color(225, 225, 225)
                        : model.isPressed() && model.isArmed()
                                ? pressed
                                : model.isRollover() ? hover : normal;
                Graphics2D drawing = (Graphics2D) graphics.create();
                drawing.setColor(background);
                drawing.fillRoundRect(0, 0, current.getWidth(), current.getHeight(), 8, 8);
                drawing.dispose();
                current.setForeground(current.isEnabled() ? text : new Color(100, 100, 100));
                super.paint(graphics, component);
            }
        });
        button.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 13));
        button.setFocusPainted(false);
        button.setRolloverEnabled(true);
        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        button.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        button.getModel().addChangeListener(event -> button.repaint());
    }
}
