package mx.edu.inscripciones;

import java.awt.Color;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType0Font;

public final class EnrollmentReportPdf {
    private static final float MARGIN = 32;
    private static final Color BLACK = new Color(24, 24, 24);
    private static final Color GRAY = new Color(110, 110, 110);

    private EnrollmentReportPdf() {
    }

    public static void save(List<Enrollment> enrollments, Path destination) throws IOException {
        File fontFile = new File(
                System.getenv().getOrDefault("WINDIR", "C:\\Windows"),
                "Fonts\\arial.ttf");
        File boldFile = new File(fontFile.getParentFile(), "arialbd.ttf");
        if (!fontFile.isFile() || !boldFile.isFile()) {
            throw new IOException("No se encontraron las fuentes Arial necesarias para el reporte.");
        }

        try (PDDocument document = new PDDocument()) {
            PDType0Font regular = PDType0Font.load(document, fontFile);
            PDType0Font bold = PDType0Font.load(document, boldFile);
            ReportPage page = new ReportPage(document, regular, bold);
            page.header("REPORTE DE INSCRIPCIONES", enrollments.size());
            for (Enrollment enrollment : enrollments) {
                if (page.y < 48) {
                    page.newPage();
                    page.tableHeader();
                }
                page.row(enrollment);
            }
            page.close();
            document.save(destination.toFile());
        }
    }

    private static final class ReportPage {
        private final PDDocument document;
        private final PDType0Font regular;
        private final PDType0Font bold;
        private final float width = PDRectangle.A4.getHeight() - MARGIN * 2;
        private PDPageContentStream content;
        private float y;

        private ReportPage(PDDocument document, PDType0Font regular, PDType0Font bold)
                throws IOException {
            this.document = document;
            this.regular = regular;
            this.bold = bold;
            newPage();
        }

        private void header(String title, int count) throws IOException {
            text(bold, 16, BLACK, title, MARGIN, y);
            y -= 20;
            text(regular, 9, GRAY,
                    LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                            + " · Registros: " + count,
                    MARGIN, y);
            y -= 28;
            tableHeader();
        }

        private void tableHeader() throws IOException {
            content.setNonStrokingColor(BLACK);
            content.addRect(MARGIN, y - 14, width, 20);
            content.fill();
            String[] labels = {"MATRÍCULA", "ALUMNO", "NIVEL", "GRADO", "TUTOR", "INSCRIPCIÓN"};
            float[] x = positions();
            for (int index = 0; index < labels.length; index++) {
                text(bold, 7, Color.WHITE, labels[index], x[index], y - 7);
            }
            y -= 27;
        }

        private void row(Enrollment enrollment) throws IOException {
            String[] values = {
                    shortText(enrollment.enrollmentNumber(), 18),
                    shortText(enrollment.studentName(), 28),
                    shortText(enrollment.level(), 14),
                    Integer.toString(enrollment.grade()),
                    shortText(enrollment.guardianName(), 25),
                    currency(enrollment.finalFee())
            };
            float[] x = positions();
            for (int index = 0; index < values.length; index++) {
                text(regular, 7, BLACK, values[index], x[index], y);
            }
            content.setStrokingColor(new Color(225, 225, 225));
            content.moveTo(MARGIN, y - 5);
            content.lineTo(MARGIN + width, y - 5);
            content.stroke();
            y -= 17;
        }

        private float[] positions() {
            return new float[]{MARGIN, MARGIN + 92, MARGIN + 290, MARGIN + 370,
                    MARGIN + 420, MARGIN + 590};
        }

        private void newPage() throws IOException {
            if (content != null) {
                content.close();
            }
            PDPage page = new PDPage(new PDRectangle(
                    PDRectangle.A4.getHeight(), PDRectangle.A4.getWidth()));
            document.addPage(page);
            content = new PDPageContentStream(document, page);
            y = page.getMediaBox().getHeight() - 36;
        }

        private void close() throws IOException {
            content.close();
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

        private static String shortText(String value, int length) {
            return value.length() <= length ? value : value.substring(0, length - 1) + "…";
        }

        private static String currency(BigDecimal amount) {
            return NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-MX")).format(amount);
        }
    }
}
