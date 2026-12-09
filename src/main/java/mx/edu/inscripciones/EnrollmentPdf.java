package mx.edu.inscripciones;

import java.awt.Color;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType0Font;

public final class EnrollmentPdf {
    private static final float MARGIN = 48;
    private static final float CONTENT_WIDTH = PDRectangle.A4.getWidth() - MARGIN * 2;
    private static final Color BLACK = new Color(24, 24, 24);
    private static final Color GRAY = new Color(110, 110, 110);
    private static final Color LIGHT_GRAY = new Color(238, 238, 238);

    private EnrollmentPdf() {
    }

    public static void save(Enrollment enrollment, Path destination) throws IOException {
        File regularFile = new File(
                System.getenv().getOrDefault("WINDIR", "C:\\Windows"),
                "Fonts\\arial.ttf");
        File boldFile = new File(regularFile.getParentFile(), "arialbd.ttf");
        if (!regularFile.isFile() || !boldFile.isFile()) {
            throw new IOException("No se encontraron las fuentes Arial necesarias para crear el PDF.");
        }

        try (PDDocument document = new PDDocument()) {
            PDType0Font regular = PDType0Font.load(document, regularFile);
            PDType0Font bold = PDType0Font.load(document, boldFile);
            PageWriter writer = new PageWriter(document, regular, bold);

            writer.header(enrollment);
            writer.section("01  DATOS DEL ALUMNO");
            writer.field("Nombre", enrollment.studentName());
            writer.field("Matrícula", enrollment.enrollmentNumber());
            writer.field("Nivel y grado", enrollment.level() + " · " + enrollment.grade());
            writer.field("Edad", enrollment.age() + " años");
            writer.field("Dirección", enrollment.address());

            writer.section("02  PADRE O TUTOR");
            writer.field("Nombre", enrollment.guardianName());
            writer.field("Teléfono", enrollment.guardianPhone());
            writer.field("RFC", enrollment.guardianRfc());

            writer.section("03  ACTIVIDADES Y PAGO");
            writer.field("Actividad extraescolar", display(enrollment.extracurricularActivity()));
            writer.field("Taller de secundaria", display(enrollment.secondaryWorkshop()));
            writer.field("Beca", enrollment.scholarshipPercent()
                    .stripTrailingZeros().toPlainString() + "%");
            writer.field("Cuota base", currency(enrollment.baseFee()));
            writer.emphasizedField("Monto de inscripción", currency(enrollment.finalFee()));
            writer.closePage();

            document.save(destination.toFile());
        }
    }

    private static String display(String value) {
        return value == null || value.isBlank() ? "No aplica" : value.trim();
    }

    private static String currency(BigDecimal amount) {
        return NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-MX")).format(amount);
    }

    private static final class PageWriter {
        private final PDDocument document;
        private final PDType0Font regular;
        private final PDType0Font bold;
        private PDPage page;
        private PDPageContentStream content;
        private float y;

        private PageWriter(PDDocument document, PDType0Font regular, PDType0Font bold)
                throws IOException {
            this.document = document;
            this.regular = regular;
            this.bold = bold;
            newPage();
        }

        private void header(Enrollment enrollment) throws IOException {
            float headerY = PDRectangle.A4.getHeight() - 112;
            content.setNonStrokingColor(BLACK);
            content.addRect(MARGIN, headerY, CONTENT_WIDTH, 76);
            content.fill();
            text(bold, 18, Color.WHITE,
                    "FICHA DE INSCRIPCIÓN ESCOLAR", MARGIN + 18, headerY + 45);
            text(regular, 10, new Color(225, 225, 225),
                    "Registro de alumno · " + enrollment.enrollmentNumber(),
                    MARGIN + 18, headerY + 25);
            y = headerY - 28;
        }

        private void section(String title) throws IOException {
            ensureSpace(45);
            content.setNonStrokingColor(LIGHT_GRAY);
            content.addRect(MARGIN, y - 18, CONTENT_WIDTH, 24);
            content.fill();
            text(bold, 10, BLACK, title, MARGIN + 9, y - 10);
            y -= 36;
        }

        private void field(String label, String value) throws IOException {
            drawField(label, value, false);
        }

        private void emphasizedField(String label, String value) throws IOException {
            drawField(label, value, true);
        }

        private void drawField(String label, String value, boolean emphasized) throws IOException {
            float fontSize = emphasized ? 12 : 10;
            List<String> lines = wrap(display(value), regular, fontSize, CONTENT_WIDTH);
            ensureSpace(32 + Math.max(0, lines.size() - 1) * 13);
            text(bold, 8, GRAY, label.toUpperCase(Locale.ROOT), MARGIN, y);
            y -= 15;
            for (String line : lines) {
                text(emphasized ? bold : regular, fontSize, BLACK, line, MARGIN, y);
                y -= 13;
            }
            y -= 8;
        }

        private void ensureSpace(float required) throws IOException {
            if (y - required < 55) {
                newPage();
            }
        }

        private void newPage() throws IOException {
            if (content != null) {
                content.close();
            }
            page = new PDPage(PDRectangle.A4);
            document.addPage(page);
            content = new PDPageContentStream(document, page);
            y = PDRectangle.A4.getHeight() - MARGIN;
        }

        private void text(
                PDType0Font font, float size, Color color, String value, float x, float y)
                throws IOException {
            content.beginText();
            content.setFont(font, size);
            content.setNonStrokingColor(color);
            content.newLineAtOffset(x, y);
            content.showText(value);
            content.endText();
        }

        private void closePage() throws IOException {
            content.close();
        }

        private static List<String> wrap(
                String value, PDType0Font font, float size, float width) throws IOException {
            List<String> lines = new ArrayList<>();
            StringBuilder line = new StringBuilder();
            for (String word : value.split("\\s+")) {
                String candidate = line.isEmpty() ? word : line + " " + word;
                if (!line.isEmpty() && font.getStringWidth(candidate) * size / 1000 > width) {
                    lines.add(line.toString());
                    line.setLength(0);
                    line.append(word);
                } else {
                    line.setLength(0);
                    line.append(candidate);
                }
            }
            if (!line.isEmpty()) {
                lines.add(line.toString());
            }
            return lines;
        }
    }
}
