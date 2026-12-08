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
    private static final float PAGE_WIDTH = PDRectangle.A4.getWidth();
    private static final float CONTENT_WIDTH = PAGE_WIDTH - MARGIN * 2;
    private static final Color BLACK = new Color(24, 24, 24);
    private static final Color DARK_GRAY = new Color(65, 65, 65);
    private static final Color MID_GRAY = new Color(125, 125, 125);
    private static final Color LIGHT_GRAY = new Color(238, 238, 238);

    private EnrollmentPdf() {
    }

    public static void save(Enrollment enrollment, Path destination) throws IOException {
        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);
            File fontFile = findFontFile();
            PDType0Font regular = PDType0Font.load(document, fontFile);
            PDType0Font bold = PDType0Font.load(
                    document,
                    new File(fontFile.getParentFile(), "arialbd.ttf"));

            try (PDPageContentStream content = new PDPageContentStream(document, page)) {
                drawHeader(content, bold, regular, enrollment);
                float y = 696;
                y = drawSection(content, bold, "01  DATOS DEL ALUMNO", y);
                y = drawFieldRow(content, bold, regular, "Alumno",
                        enrollment.studentName(), "Matrícula",
                        enrollment.enrollmentNumber(), y);
                y = drawFieldRow(content, bold, regular, "Nivel",
                        enrollment.level(), "Grado y edad",
                        enrollment.grade() + "  ·  " + enrollment.age() + " años", y);
                y = drawFullField(content, bold, regular, "Dirección",
                        enrollment.address(), y);

                y = drawSection(content, bold, "02  PADRE O TUTOR", y - 10);
                y = drawFieldRow(content, bold, regular, "Nombre",
                        enrollment.guardianName(), "Teléfono",
                        enrollment.guardianPhone(), y);
                y = drawFullField(content, bold, regular, "RFC",
                        enrollment.guardianRfc(), y);

                y = drawSection(content, bold, "03  ACTIVIDADES Y PAGO", y - 10);
                y = drawFieldRow(content, bold, regular, "Actividad extraescolar",
                        display(enrollment.extracurricularActivity()), "Taller de secundaria",
                        display(enrollment.secondaryWorkshop()), y);
                y = drawFieldRow(content, bold, regular, "Beca",
                        enrollment.scholarshipPercent().stripTrailingZeros().toPlainString() + "%",
                        "Cuota base", formatCurrency(enrollment.baseFee()), y);
                drawFullField(content, bold, regular, "MONTO DE INSCRIPCIÓN",
                        formatCurrency(enrollment.finalFee()), y);
            }
            document.save(destination.toFile());
        }
    }

    private static File findFontFile() throws IOException {
        String windowsDirectory = System.getenv().getOrDefault("WINDIR", "C:\\Windows");
        File font = new File(windowsDirectory, "Fonts\\arial.ttf");
        if (!font.isFile()) {
            throw new IOException("No se encontró la fuente requerida para el PDF: " + font);
        }
        File boldFont = new File(font.getParentFile(), "arialbd.ttf");
        if (!boldFont.isFile()) {
            throw new IOException("No se encontró la fuente Arial en negrita: " + boldFont);
        }
        return font;
    }

    private static void drawHeader(
            PDPageContentStream content,
            PDType0Font bold,
            PDType0Font regular,
            Enrollment enrollment) throws IOException {
        float y = PDRectangle.A4.getHeight() - 112;
        content.setNonStrokingColor(BLACK);
        content.addRect(MARGIN, y, CONTENT_WIDTH, 76);
        content.fill();

        drawText(content, bold, 19, Color.WHITE,
                "FICHA DE INSCRIPCIÓN ESCOLAR", MARGIN + 18, y + 46);
        drawText(content, regular, 10, new Color(225, 225, 225),
                "Registro de alumno  ·  " + enrollment.enrollmentNumber(),
                MARGIN + 18, y + 26);
        drawText(content, regular, 9, new Color(225, 225, 225),
                "Documento generado para consulta e impresión",
                MARGIN + 18, y + 10);
    }

    private static float drawSection(
            PDPageContentStream content, PDType0Font font, String title, float y)
            throws IOException {
        content.setNonStrokingColor(LIGHT_GRAY);
        content.addRect(MARGIN, y - 19, CONTENT_WIDTH, 24);
        content.fill();
        drawText(content, font, 10, DARK_GRAY, title, MARGIN + 9, y - 11);
        return y - 35;
    }

    private static float drawFieldRow(
            PDPageContentStream content,
            PDType0Font bold,
            PDType0Font regular,
            String leftLabel,
            String leftValue,
            String rightLabel,
            String rightValue,
            float y) throws IOException {
        float columnWidth = (CONTENT_WIDTH - 18) / 2;
        drawField(content, bold, regular, leftLabel, leftValue, MARGIN, y, columnWidth);
        drawField(content, bold, regular, rightLabel, rightValue,
                MARGIN + columnWidth + 18, y, columnWidth);
        return y - 40;
    }

    private static float drawFullField(
            PDPageContentStream content,
            PDType0Font bold,
            PDType0Font regular,
            String label,
            String value,
            float y) throws IOException {
        drawText(content, bold, 8, MID_GRAY, label, MARGIN, y);
        List<String> lines = wrap(value, regular, 10, CONTENT_WIDTH);
        float lineY = y - 14;
        for (String line : lines) {
            drawText(content, regular, 10, BLACK, line, MARGIN, lineY);
            lineY -= 13;
        }
        return lineY - 10;
    }

    private static void drawField(
            PDPageContentStream content,
            PDType0Font bold,
            PDType0Font regular,
            String label,
            String value,
            float x,
            float y,
            float width) throws IOException {
        drawText(content, bold, 8, MID_GRAY, label, x, y);
        List<String> lines = wrap(value, regular, 10, width);
        float lineY = y - 14;
        for (String line : lines) {
            drawText(content, regular, 10, BLACK, line, x, lineY);
            lineY -= 12;
        }
    }

    private static List<String> wrap(String text, PDType0Font font, float fontSize, float width)
            throws IOException {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : display(text).split("\\s+")) {
            String candidate = line.isEmpty() ? word : line + " " + word;
            if (!line.isEmpty() && font.getStringWidth(candidate) * fontSize / 1000 > width) {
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

    private static void drawText(
            PDPageContentStream content,
            PDType0Font font,
            float fontSize,
            Color color,
            String value,
            float x,
            float y) throws IOException {
        content.beginText();
        content.setFont(font, fontSize);
        content.setNonStrokingColor(color);
        content.newLineAtOffset(x, y);
        content.showText(display(value));
        content.endText();
    }

    private static String display(String value) {
        return value == null || value.isBlank() ? "No aplica" : value.trim();
    }

    private static String formatCurrency(BigDecimal amount) {
        return NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-MX")).format(amount);
    }
}
