package mx.edu.inscripciones;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.plaf.basic.BasicTabbedPaneUI;

public final class EnrollmentFrame extends JFrame {
    private static final Color BLACK = new Color(24, 24, 24);
    private static final Color DARK_GRAY = new Color(65, 65, 65);
    private static final Color MID_GRAY = new Color(125, 125, 125);
    private static final Color LINE_GRAY = new Color(215, 215, 215);
    private static final Color LIGHT_GRAY = new Color(242, 242, 242);
    private static final Color WHITE = Color.WHITE;
    private static final Font BODY_FONT = new Font("Segoe UI", Font.PLAIN, 14);
    private static final Font LABEL_FONT = new Font("Segoe UI", Font.BOLD, 13);
    private static final Font TITLE_FONT = new Font("Segoe UI", Font.BOLD, 24);
    private static final String[] LEVELS = {"Primaria", "Secundaria", "Preparatoria"};
    private static final NumberFormat CURRENCY =
            NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-MX"));

    private final EnrollmentRepository repository = new EnrollmentRepository();
    private final JTextField studentName = new JTextField(22);
    private final JComboBox<String> level = new JComboBox<>(LEVELS);
    private final JComboBox<Integer> grade = new JComboBox<>();
    private final JSpinner age = new JSpinner(new SpinnerNumberModel(6, 1, 100, 1));
    private final JTextField enrollmentNumber = new JTextField(22);
    private final JTextField address = new JTextField(22);
    private final JTextField guardianName = new JTextField(22);
    private final JTextField guardianPhone = new JTextField(22);
    private final JTextField guardianRfc = new JTextField(22);
    private final JComboBox<String> extracurricular = new JComboBox<>(
            new String[]{"Seleccionar...", "Ajedrez", "Fútbol", "Otra actividad"});
    private final JTextField secondaryWorkshop = new JTextField(22);
    private final JSpinner scholarship = new JSpinner(
            new SpinnerNumberModel(0.0, 0.0, 100.0, 5.0));
    private final JLabel feeLabel = new JLabel();
    private final JLabel revenueLabel = new JLabel("Pagos recibidos: ...");
    private final JTextField searchNumber = new JTextField(14);
    private final JComboBox<String> groupLevel = new JComboBox<>(
            new String[]{"Todos los niveles", "Primaria", "Secundaria", "Preparatoria"});
    private final JComboBox<String> groupGrade = new JComboBox<>();
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{"Matrícula", "Alumno", "Nivel", "Grado", "Inscripción"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);
    private final JTabbedPane tabs = new JTabbedPane();
    private final JButton saveButton = new JButton("Guardar inscripción");
    private final AppUser currentUser;
    private final AuthService authService = new AuthService(new UserRepository());
    private final Runnable onLogout;
    private List<Enrollment> visibleEnrollments = List.of();
    private int selectedId = -1;

    public EnrollmentFrame(AppUser currentUser, Runnable onLogout) {
        super("Sistema de inscripciones escolares");
        this.currentUser = currentUser;
        this.onLogout = onLogout;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(900, 650));
        setSize(1120, 780);
        setLocationRelativeTo(null);
        getContentPane().setBackground(LIGHT_GRAY);

        JPanel header = new JPanel(new BorderLayout(16, 0));
        header.setBackground(BLACK);
        header.setBorder(BorderFactory.createEmptyBorder(18, 26, 18, 26));
        JPanel titleBlock = new JPanel();
        titleBlock.setOpaque(false);
        titleBlock.setLayout(new BoxLayout(titleBlock, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Inscripciones escolares");
        title.setFont(TITLE_FONT);
        title.setForeground(WHITE);
        JLabel subtitle = new JLabel("Sesión: " + currentUser.username()
                + " · " + currentUser.role().label());
        subtitle.setFont(BODY_FONT);
        subtitle.setForeground(new Color(220, 220, 220));
        titleBlock.add(title);
        titleBlock.add(Box.createVerticalStrut(3));
        titleBlock.add(subtitle);
        JPanel revenueCard = new JPanel();
        revenueCard.setBackground(DARK_GRAY);
        revenueCard.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        revenueLabel.setForeground(WHITE);
        revenueLabel.setFont(LABEL_FONT);
        revenueCard.add(revenueLabel);
        JButton usersButton = new JButton("Administrar usuarios");
        styleButton(usersButton, false);
        usersButton.setVisible(currentUser.isAdministrator());
        usersButton.addActionListener(event ->
                new UserManagementDialog(this, currentUser, authService).setVisible(true));
        JButton logoutButton = new JButton("Cerrar sesión");
        styleButton(logoutButton, false);
        logoutButton.addActionListener(event -> {
            dispose();
            this.onLogout.run();
        });
        JPanel headerActions = new JPanel(new FlowLayout(FlowLayout.TRAILING, 10, 0));
        headerActions.setOpaque(false);
        headerActions.add(revenueCard);
        headerActions.add(usersButton);
        headerActions.add(logoutButton);
        header.add(titleBlock, BorderLayout.CENTER);
        header.add(headerActions, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        tabs.setFont(LABEL_FONT);
        tabs.setBackground(LIGHT_GRAY);
        tabs.setForeground(DARK_GRAY);
        tabs.setUI(new BasicTabbedPaneUI() {
            @Override
            protected void installDefaults() {
                super.installDefaults();
                focus = BLACK;
                lightHighlight = WHITE;
                highlight = WHITE;
                shadow = LINE_GRAY;
                darkShadow = LINE_GRAY;
            }

            @Override
            protected void paintTabBackground(
                    Graphics graphics, int tabPlacement, int tabIndex,
                    int x, int y, int width, int height, boolean selected) {
                graphics.setColor(selected ? WHITE : LIGHT_GRAY);
                graphics.fillRect(x, y, width, height);
            }
        });
        tabs.setBorder(BorderFactory.createEmptyBorder(10, 20, 0, 20));
        tabs.addTab("  Nueva inscripción  ", createEnrollmentPanel());
        tabs.addTab("  Consultar alumnos  ", createQueriesPanel());
        tabs.addTab("  Pagos  ", new PaymentsPanel(currentUser, this::refreshRevenueTotal));
        add(tabs, BorderLayout.CENTER);

        level.addActionListener(event -> updateGradeOptions());
        grade.addActionListener(event -> updateFeeLabel());
        scholarship.addChangeListener(event -> updateFeeLabel());
        groupLevel.addActionListener(event -> updateGroupGradeOptions());
        updateGradeOptions();
        updateGroupGradeOptions();
        styleComponentTree(getContentPane());
        refreshData();
    }

    private JPanel createEnrollmentPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setBackground(LIGHT_GRAY);
        panel.setBorder(BorderFactory.createEmptyBorder(18, 24, 18, 24));

        JPanel formContent = new JPanel();
        formContent.setBackground(LIGHT_GRAY);
        formContent.setLayout(new BoxLayout(formContent, BoxLayout.Y_AXIS));
        formContent.add(createFormSection(
                "01  Datos del alumno",
                "Información escolar y de contacto del estudiante.",
                new String[]{"Nombre completo", "Matrícula", "Nivel escolar",
                        "Grado", "Edad", "Dirección"},
                studentName, enrollmentNumber, level, grade, age, address));
        formContent.add(Box.createVerticalStrut(12));
        formContent.add(createFormSection(
                "02  Padre o tutor",
                "Datos de contacto de la persona responsable.",
                new String[]{"Nombre del padre o tutor", "Teléfono", "RFC"},
                guardianName, guardianPhone, guardianRfc));
        formContent.add(Box.createVerticalStrut(12));
        formContent.add(createFormSection(
                "03  Actividades y pago",
                "Completa solo los datos correspondientes al nivel escolar.",
                new String[]{"Actividad extraescolar · preparatoria",
                        "Taller · secundaria (opcional)", "Beca o descuento (%)", "Monto de inscripción"},
                extracurricular, secondaryWorkshop, scholarship, feeLabel));
        JScrollPane formScroll = new JScrollPane(formContent);
        formScroll.setBorder(BorderFactory.createEmptyBorder());
        formScroll.getViewport().setBackground(LIGHT_GRAY);
        formScroll.getVerticalScrollBar().setUnitIncrement(18);

        JPanel buttons = new JPanel(new BorderLayout());
        buttons.setBackground(LIGHT_GRAY);
        buttons.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, LINE_GRAY),
                BorderFactory.createEmptyBorder(12, 0, 0, 0)));
        JButton clearButton = new JButton("Limpiar / nuevo");
        clearButton.addActionListener(event -> clearForm());
        saveButton.addActionListener(this::saveEnrollment);
        styleButton(clearButton, false);
        styleButton(saveButton, true);
        buttons.add(clearButton, BorderLayout.WEST);
        buttons.add(saveButton, BorderLayout.EAST);

        panel.add(formScroll, BorderLayout.CENTER);
        panel.add(buttons, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel createQueriesPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 14));
        panel.setBackground(LIGHT_GRAY);
        panel.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        JLabel heading = new JLabel("Consulta de alumnos");
        heading.setFont(new Font("Segoe UI", Font.BOLD, 20));
        heading.setForeground(BLACK);
        JLabel helper = new JLabel("Busca por matrícula o filtra los registros por grupo.");
        helper.setForeground(MID_GRAY);
        top.add(heading);
        top.add(Box.createVerticalStrut(4));
        top.add(helper);
        top.add(Box.createVerticalStrut(14));

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEADING, 12, 0));
        filters.setOpaque(false);
        JPanel searchCard = filterCard("Búsqueda individual");
        searchCard.add(new JLabel("Matrícula"));
        searchNumber.setColumns(13);
        searchCard.add(searchNumber);
        JButton searchButton = new JButton("Buscar");
        searchButton.addActionListener(event -> searchByNumber());
        styleButton(searchButton, true);
        searchCard.add(searchButton);
        JPanel groupCard = filterCard("Filtro por grupo");
        groupCard.add(groupLevel);
        groupCard.add(groupGrade);
        JButton filterButton = new JButton("Listar grupo");
        filterButton.addActionListener(event -> filterByGroup());
        styleButton(filterButton, true);
        groupCard.add(filterButton);
        JButton allButton = new JButton("Mostrar todos");
        allButton.addActionListener(event -> {
            searchNumber.setText("");
            groupLevel.setSelectedIndex(0);
            reloadTable(repository::findAll);
        });
        styleButton(allButton, false);
        groupCard.add(allButton);
        filters.add(searchCard);
        filters.add(groupCard);
        top.add(filters);

        table.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);
        table.setRowHeight(34);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(LINE_GRAY);
        table.setSelectionBackground(new Color(225, 225, 225));
        table.setSelectionForeground(BLACK);
        table.setFillsViewportHeight(true);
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
                heading.setFont(LABEL_FONT);
                heading.setForeground(WHITE);
                heading.setBackground(BLACK);
                heading.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 1, new Color(90, 90, 90)),
                        BorderFactory.createEmptyBorder(0, 12, 0, 8)));
                return heading;
            }
        });
        table.getColumnModel().getColumn(0).setPreferredWidth(150);
        table.getColumnModel().getColumn(1).setPreferredWidth(270);
        table.getColumnModel().getColumn(2).setPreferredWidth(170);
        table.getColumnModel().getColumn(3).setPreferredWidth(100);
        table.getColumnModel().getColumn(4).setPreferredWidth(180);
        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setBorder(BorderFactory.createLineBorder(LINE_GRAY));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.TRAILING));
        actions.setOpaque(false);
        JButton editButton = new JButton("Editar seleccionado");
        JButton consultButton = new JButton("Consultar / imprimir ficha");
        JButton deleteButton = new JButton("Eliminar seleccionado");
        editButton.addActionListener(event -> editSelected());
        consultButton.addActionListener(event -> consultSelected());
        deleteButton.addActionListener(event -> deleteSelected());
        styleButton(editButton, false);
        styleButton(consultButton, false);
        styleButton(deleteButton, true);
        deleteButton.setVisible(currentUser.isAdministrator());
        actions.add(editButton);
        actions.add(consultButton);
        actions.add(deleteButton);
        JButton reportButton = new JButton("Exportar lista PDF");
        reportButton.addActionListener(event -> exportEnrollmentReport());
        styleButton(reportButton, true);
        actions.add(reportButton);

        panel.add(top, BorderLayout.NORTH);
        panel.add(tableScroll, BorderLayout.CENTER);
        panel.add(actions, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel createFormSection(
            String title, String description, String[] labels, Component... fields) {
        JPanel section = new JPanel(new BorderLayout(0, 10));
        section.setBackground(WHITE);
        section.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE_GRAY),
                BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        JPanel heading = new JPanel();
        heading.setBackground(WHITE);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 16));
        titleLabel.setForeground(BLACK);
        JLabel descriptionLabel = new JLabel(description);
        descriptionLabel.setFont(BODY_FONT);
        descriptionLabel.setForeground(MID_GRAY);
        heading.add(titleLabel);
        heading.add(Box.createVerticalStrut(3));
        heading.add(descriptionLabel);

        JPanel grid = new JPanel(new GridBagLayout());
        grid.setBackground(WHITE);
        for (int index = 0; index < fields.length; index++) {
            GridBagConstraints constraints = new GridBagConstraints();
            constraints.gridx = index % 2;
            constraints.gridy = index / 2;
            constraints.weightx = 1;
            constraints.fill = GridBagConstraints.HORIZONTAL;
            constraints.anchor = GridBagConstraints.NORTHWEST;
            constraints.insets = new Insets(4, 0, 8, index % 2 == 0 ? 14 : 0);
            JLabel fieldLabel = new JLabel(labels[index]);
            fieldLabel.setFont(LABEL_FONT);
            fieldLabel.setForeground(DARK_GRAY);
            JPanel fieldPanel = new JPanel(new BorderLayout(0, 5));
            fieldPanel.setBackground(WHITE);
            fieldPanel.add(fieldLabel, BorderLayout.NORTH);
            fieldPanel.add(fields[index], BorderLayout.CENTER);
            grid.add(fieldPanel, constraints);
        }
        GridBagConstraints filler = new GridBagConstraints();
        filler.gridx = fields.length % 2;
        filler.gridy = fields.length / 2;
        filler.weightx = 1;
        filler.fill = GridBagConstraints.HORIZONTAL;
        grid.add(Box.createHorizontalGlue(), filler);

        section.add(heading, BorderLayout.NORTH);
        section.add(grid, BorderLayout.CENTER);
        section.setAlignmentX(Component.LEFT_ALIGNMENT);
        return section;
    }

    private JPanel filterCard(String title) {
        JPanel card = new JPanel(new FlowLayout(FlowLayout.LEADING, 8, 10));
        card.setBackground(WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE_GRAY),
                BorderFactory.createTitledBorder(title)));
        return card;
    }

    private void styleComponentTree(Component component) {
        if (component instanceof JTextField field) {
            field.setFont(BODY_FONT);
            field.setBackground(WHITE);
            field.setForeground(BLACK);
            field.setCaretColor(BLACK);
            field.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(LINE_GRAY),
                    BorderFactory.createEmptyBorder(7, 9, 7, 9)));
            field.setPreferredSize(new Dimension(Math.max(150, field.getPreferredSize().width), 38));
        } else if (component instanceof JComboBox<?> combo) {
            combo.setFont(BODY_FONT);
            combo.setBackground(WHITE);
            combo.setForeground(BLACK);
            combo.setPreferredSize(new Dimension(Math.max(145, combo.getPreferredSize().width), 38));
        } else if (component instanceof JSpinner spinner) {
            spinner.setFont(BODY_FONT);
            spinner.setBackground(WHITE);
            spinner.setForeground(BLACK);
            spinner.setPreferredSize(new Dimension(150, 38));
        } else if (component instanceof JTable dataTable) {
            dataTable.setFont(BODY_FONT);
            dataTable.setBackground(WHITE);
            dataTable.setForeground(DARK_GRAY);
            dataTable.getTableHeader().setFont(LABEL_FONT);
            dataTable.getTableHeader().setBackground(BLACK);
            dataTable.getTableHeader().setForeground(WHITE);
        } else if (component == feeLabel) {
            feeLabel.setFont(LABEL_FONT);
            feeLabel.setForeground(BLACK);
        }
        if (component instanceof java.awt.Container container) {
            for (Component child : container.getComponents()) {
                styleComponentTree(child);
            }
        }
    }

    private void styleButton(JButton button, boolean primary) {
        Color normal = primary ? BLACK : WHITE;
        Color hover = primary ? DARK_GRAY : LIGHT_GRAY;
        Color pressed = primary ? new Color(90, 90, 90) : new Color(220, 220, 220);
        Color text = primary ? WHITE : BLACK;
        button.setUI(new BasicButtonUI() {
            @Override
            public void paint(Graphics graphics, javax.swing.JComponent component) {
                JButton current = (JButton) component;
                var model = current.getModel();
                Color background = model.isPressed() && model.isArmed()
                        ? pressed
                        : model.isRollover() ? hover : normal;
                Graphics2D drawing = (Graphics2D) graphics.create();
                drawing.setColor(background);
                drawing.fillRect(0, 0, current.getWidth(), current.getHeight());
                drawing.setColor(model.isRollover() ? MID_GRAY : (primary ? BLACK : LINE_GRAY));
                drawing.drawRect(0, 0, current.getWidth() - 1, current.getHeight() - 1);
                drawing.dispose();
                current.setForeground(text);
                super.paint(graphics, component);
            }
        });
        button.setFont(LABEL_FONT);
        button.setFocusPainted(false);
        button.setRolloverEnabled(true);
        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        button.setPreferredSize(new Dimension(
                Math.max(button.getPreferredSize().width + 8, 104), 40));
        button.setForeground(text);
        button.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
        button.getModel().addChangeListener(event -> button.repaint());
    }

    private void updateGradeOptions() {
        String selectedLevel = (String) level.getSelectedItem();
        int count = "Primaria".equals(selectedLevel) ? 6 : 3;
        Integer previous = (Integer) grade.getSelectedItem();
        grade.removeAllItems();
        for (int current = 1; current <= count; current++) {
            grade.addItem(current);
        }
        if (previous != null && previous <= count) {
            grade.setSelectedItem(previous);
        }
        extracurricular.setEnabled("Preparatoria".equals(selectedLevel));
        secondaryWorkshop.setEnabled("Secundaria".equals(selectedLevel));
        updateFeeLabel();
    }

    private void updateGroupGradeOptions() {
        String selectedLevel = (String) groupLevel.getSelectedItem();
        int count = "Primaria".equals(selectedLevel) ? 6 : 3;
        groupGrade.removeAllItems();
        groupGrade.addItem("Todos");
        if (!"Todos los niveles".equals(selectedLevel)) {
            for (int current = 1; current <= count; current++) {
                groupGrade.addItem(Integer.toString(current));
            }
            groupGrade.setEnabled(true);
        } else {
            groupGrade.setEnabled(false);
        }
    }

    private void updateFeeLabel() {
        if (grade.getSelectedItem() == null) {
            return;
        }
        String selectedLevel = (String) level.getSelectedItem();
        int selectedGrade = (Integer) grade.getSelectedItem();
        BigDecimal base = Enrollment.feeFor(selectedLevel, selectedGrade);
        BigDecimal percent = BigDecimal.valueOf((Double) scholarship.getValue());
        feeLabel.setText(CURRENCY.format(Enrollment.feeAfterScholarship(base, percent))
                + " (base: " + CURRENCY.format(base) + ")");
    }

    private void saveEnrollment(ActionEvent event) {
        try {
            Enrollment enrollment = readForm();
            if (selectedId < 0) {
                repository.insert(enrollment, currentUser);
                showMessage("La inscripción se guardó correctamente.", "Registro guardado");
            } else {
                Enrollment updated = withId(enrollment, selectedId);
                repository.update(updated, currentUser);
                showMessage("Los datos se actualizaron correctamente.", "Registro actualizado");
            }
            clearForm();
            refreshData();
        } catch (IllegalArgumentException exception) {
            showError(exception.getMessage());
        } catch (SecurityException exception) {
            showError(exception.getMessage());
        } catch (SQLException exception) {
            if (exception.getErrorCode() == 1062) {
                showError("Ya existe una inscripción con esa matrícula.");
            } else {
                showDatabaseError(exception);
            }
        }
    }

    private Enrollment readForm() {
        String name = EnrollmentValidator.studentName(studentName.getText());
        String number = EnrollmentValidator.enrollmentNumber(enrollmentNumber.getText());
        String studentAddress = EnrollmentValidator.address(address.getText());
        String tutor = EnrollmentValidator.guardianName(guardianName.getText());
        String phone = EnrollmentValidator.phone(guardianPhone.getText());
        String rfc = EnrollmentValidator.rfc(guardianRfc.getText());
        String selectedLevel = (String) level.getSelectedItem();
        int selectedGrade = (Integer) grade.getSelectedItem();
        BigDecimal percent = BigDecimal.valueOf((Double) scholarship.getValue());
        BigDecimal base = Enrollment.feeFor(selectedLevel, selectedGrade);
        String activity = null;
        if ("Preparatoria".equals(selectedLevel)) {
            activity = (String) extracurricular.getSelectedItem();
            if (activity == null || "Seleccionar...".equals(activity)) {
                throw new IllegalArgumentException(
                        "Selecciona una actividad extraescolar para preparatoria.");
            }
        }
        String workshop = "Secundaria".equals(selectedLevel)
                ? optional(secondaryWorkshop.getText()) : null;

        return new Enrollment(
                selectedId,
                name,
                selectedLevel,
                selectedGrade,
                (Integer) age.getValue(),
                number,
                studentAddress,
                tutor,
                phone,
                rfc,
                activity,
                workshop,
                percent,
                base,
                Enrollment.feeAfterScholarship(base, percent));
    }

    private static String optional(String value) {
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static Enrollment withId(Enrollment enrollment, int id) {
        return new Enrollment(
                id,
                enrollment.studentName(),
                enrollment.level(),
                enrollment.grade(),
                enrollment.age(),
                enrollment.enrollmentNumber(),
                enrollment.address(),
                enrollment.guardianName(),
                enrollment.guardianPhone(),
                enrollment.guardianRfc(),
                enrollment.extracurricularActivity(),
                enrollment.secondaryWorkshop(),
                enrollment.scholarshipPercent(),
                enrollment.baseFee(),
                enrollment.finalFee());
    }

    private void searchByNumber() {
        String number = searchNumber.getText().trim();
        if (number.isEmpty()) {
            showError("Escribe una matrícula para realizar la búsqueda.");
            return;
        }
        try {
            Optional<Enrollment> result = repository.findByEnrollmentNumber(number);
            if (result.isPresent()) {
                loadTable(List.of(result.get()));
            } else {
                loadTable(List.of());
                showMessage("No se encontró una inscripción con esa matrícula.", "Sin resultados");
            }
        } catch (SQLException exception) {
            showDatabaseError(exception);
        }
    }

    private void filterByGroup() {
        String selectedLevel = (String) groupLevel.getSelectedItem();
        if ("Todos los niveles".equals(selectedLevel)) {
            reloadTable(repository::findAll);
            return;
        }
        String gradeText = (String) groupGrade.getSelectedItem();
        Integer selectedGrade = "Todos".equals(gradeText) ? null : Integer.valueOf(gradeText);
        reloadTable(() -> repository.findByGroup(selectedLevel, selectedGrade));
    }

    private void editSelected() {
        Enrollment enrollment = selectedEnrollment();
        if (enrollment == null) {
            return;
        }
        selectedId = enrollment.id();
        studentName.setText(enrollment.studentName());
        level.setSelectedItem(enrollment.level());
        grade.setSelectedItem(enrollment.grade());
        age.setValue(enrollment.age());
        enrollmentNumber.setText(enrollment.enrollmentNumber());
        address.setText(enrollment.address());
        guardianName.setText(enrollment.guardianName());
        guardianPhone.setText(enrollment.guardianPhone());
        guardianRfc.setText(enrollment.guardianRfc());
        extracurricular.setSelectedItem(enrollment.extracurricularActivity() == null
                ? "Seleccionar..." : enrollment.extracurricularActivity());
        secondaryWorkshop.setText(enrollment.secondaryWorkshop() == null
                ? "" : enrollment.secondaryWorkshop());
        scholarship.setValue(enrollment.scholarshipPercent().doubleValue());
        saveButton.setText("Guardar cambios");
        updateFeeLabel();
        tabs.setSelectedIndex(0);
    }

    private void consultSelected() {
        Enrollment enrollment = selectedEnrollment();
        if (enrollment == null) {
            return;
        }
        JTextArea details = new JTextArea(formatEnrollment(enrollment), 18, 42);
        details.setEditable(false);
        details.setFont(BODY_FONT);
        details.setForeground(BLACK);
        details.setBackground(WHITE);
        details.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        details.setCaretPosition(0);
        int choice = JOptionPane.showOptionDialog(
                this,
                new JScrollPane(details),
                "Resumen de inscripción",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.INFORMATION_MESSAGE,
                null,
                new String[]{"Guardar como PDF", "Imprimir", "Cerrar"},
                "Cerrar");
        if (choice == 0) {
            saveEnrollmentAsPdf(enrollment);
        } else if (choice == 1) {
            java.awt.print.PrinterJob printJob = java.awt.print.PrinterJob.getPrinterJob();
            printJob.setJobName("Ficha de inscripción - " + enrollment.enrollmentNumber());
            printJob.setPrintable(details.getPrintable(null, null));
            if (!printJob.printDialog()) {
                return;
            }
            try {
                printJob.print();
            } catch (java.awt.print.PrinterException exception) {
                showError("No se pudo imprimir la ficha: " + exception.getMessage());
            }
        }
    }

    private void saveEnrollmentAsPdf(Enrollment enrollment) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Guardar ficha de inscripción como PDF");
        chooser.setFileFilter(new FileNameExtensionFilter("Documento PDF (*.pdf)", "pdf"));
        String safeNumber = enrollment.enrollmentNumber().replaceAll("[^A-Za-z0-9_-]", "_");
        chooser.setSelectedFile(new File("Inscripcion-" + safeNumber + ".pdf"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File selectedFile = chooser.getSelectedFile();
        if (!selectedFile.getName().toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            selectedFile = new File(selectedFile.getParentFile(), selectedFile.getName() + ".pdf");
        }
        if (selectedFile.exists()) {
            int overwrite = JOptionPane.showConfirmDialog(
                    this,
                    "El archivo ya existe. ¿Deseas reemplazarlo?",
                    "Confirmar reemplazo",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.WARNING_MESSAGE);
            if (overwrite != JOptionPane.YES_OPTION) {
                return;
            }
        }

        try {
            EnrollmentPdf.save(enrollment, selectedFile.toPath());
            showMessage("La ficha se guardó correctamente en:\n"
                    + selectedFile.getAbsolutePath(), "PDF guardado");
        } catch (IOException exception) {
            showError("No se pudo guardar el PDF: " + exception.getMessage());
        }
    }

    private void deleteSelected() {
        if (!currentUser.isAdministrator()) {
            showError("Solo un administrador puede eliminar inscripciones.");
            return;
        }
        Enrollment enrollment = selectedEnrollment();
        if (enrollment == null) {
            return;
        }
        int confirmation = JOptionPane.showConfirmDialog(
                this,
                "¿Eliminar la inscripción de " + enrollment.studentName() + "?",
                "Confirmar eliminación",
                JOptionPane.YES_NO_OPTION);
        if (confirmation != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            repository.delete(enrollment.id(), currentUser);
            if (selectedId == enrollment.id()) {
                clearForm();
            }
            refreshData();
        } catch (SecurityException exception) {
            showError(exception.getMessage());
        } catch (SQLException exception) {
            if (exception.getErrorCode() == 1451) {
                showError("No se puede eliminar esta inscripción porque ya tiene pagos registrados.");
            } else {
                showDatabaseError(exception);
            }
        }
    }

    private void exportEnrollmentReport() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Exportar listado de inscripciones");
        chooser.setFileFilter(new FileNameExtensionFilter("Documento PDF (*.pdf)", "pdf"));
        chooser.setSelectedFile(new File("Reporte-inscripciones.pdf"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File selectedFile = chooser.getSelectedFile();
        if (!selectedFile.getName().toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            selectedFile = new File(selectedFile.getParentFile(),
                    selectedFile.getName() + ".pdf");
        }
        if (selectedFile.exists() && JOptionPane.showConfirmDialog(
                this, "El archivo ya existe. ¿Deseas reemplazarlo?",
                "Confirmar reemplazo", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            EnrollmentReportPdf.save(visibleEnrollments, selectedFile.toPath());
            showMessage("El reporte se guardó en:\n" + selectedFile.getAbsolutePath(),
                    "Reporte guardado");
        } catch (IOException exception) {
            showError("No se pudo guardar el reporte: " + exception.getMessage());
        }
    }

    private Enrollment selectedEnrollment() {
        int selectedRow = table.getSelectedRow();
        if (selectedRow < 0) {
            showError("Selecciona una inscripción de la tabla.");
            return null;
        }
        int modelRow = table.convertRowIndexToModel(selectedRow);
        return visibleEnrollments.get(modelRow);
    }

    private void refreshData() {
        reloadTable(repository::findAll);
        refreshRevenueTotal();
    }

    private void refreshRevenueTotal() {
        try {
            revenueLabel.setText("Pagos recibidos: "
                    + CURRENCY.format(new PaymentRepository().totalPaid()));
        } catch (SQLException exception) {
            revenueLabel.setText("Pagos recibidos: no disponibles");
            showDatabaseError(exception);
        }
    }

    private void reloadTable(SqlQuery query) {
        try {
            loadTable(query.run());
        } catch (SQLException exception) {
            showDatabaseError(exception);
        }
    }

    private void loadTable(List<Enrollment> enrollments) {
        visibleEnrollments = enrollments;
        tableModel.setRowCount(0);
        for (Enrollment enrollment : enrollments) {
            tableModel.addRow(new Object[]{
                    enrollment.enrollmentNumber(),
                    enrollment.studentName(),
                    enrollment.level(),
                    enrollment.grade(),
                    CURRENCY.format(enrollment.finalFee())
            });
        }
    }

    private void clearForm() {
        selectedId = -1;
        saveButton.setText("Guardar inscripción");
        studentName.setText("");
        level.setSelectedItem("Primaria");
        grade.setSelectedItem(1);
        age.setValue(6);
        enrollmentNumber.setText("");
        address.setText("");
        guardianName.setText("");
        guardianPhone.setText("");
        guardianRfc.setText("");
        extracurricular.setSelectedIndex(0);
        secondaryWorkshop.setText("");
        scholarship.setValue(0.0);
        updateFeeLabel();
    }

    private static String formatEnrollment(Enrollment enrollment) {
        return """
                FICHA DE INSCRIPCIÓN

                Matrícula: %s
                Alumno: %s
                Nivel: %s
                Grado: %d
                Edad: %d
                Dirección: %s

                Padre o tutor: %s
                Teléfono: %s
                RFC: %s

                Actividad extraescolar: %s
                Taller de secundaria: %s
                Beca: %s%%
                Monto base: %s
                Monto de inscripción: %s
                """.formatted(
                enrollment.enrollmentNumber(),
                enrollment.studentName(),
                enrollment.level(),
                enrollment.grade(),
                enrollment.age(),
                enrollment.address(),
                enrollment.guardianName(),
                enrollment.guardianPhone(),
                enrollment.guardianRfc(),
                displayOptional(enrollment.extracurricularActivity()),
                displayOptional(enrollment.secondaryWorkshop()),
                enrollment.scholarshipPercent().stripTrailingZeros().toPlainString(),
                CURRENCY.format(enrollment.baseFee()),
                CURRENCY.format(enrollment.finalFee()));
    }

    private static String displayOptional(String value) {
        return value == null || value.isBlank() ? "No aplica" : value;
    }

    private void showDatabaseError(SQLException exception) {
        showError("Error al acceder a MySQL: " + exception.getMessage());
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    private void showMessage(String message, String title) {
        JOptionPane.showMessageDialog(this, message, title, JOptionPane.INFORMATION_MESSAGE);
    }

    @FunctionalInterface
    private interface SqlQuery {
        List<Enrollment> run() throws SQLException;
    }
}
