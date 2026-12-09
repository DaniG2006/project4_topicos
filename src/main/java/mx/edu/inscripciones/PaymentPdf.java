package mx.edu.inscripciones;

import java.awt.Color;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType0Font;

public final class PaymentPdf {
    private static final float MARGIN = 48;
    private static final Color BLACK = new Color(24, 24, 24);
    private static final Color GRAY = new Color(100, 100, 100);

    private PaymentPdf() {
    }

    public static void save(Payment payment, Path destination) throws IOException {
        File fontFile = new File(
                System.getenv().getOrDefault("WINDIR", "C:\\Windows"),
                "Fonts\\arial.ttf");
        File boldFile = new File(fontFile.getParentFile(), "arialbd.ttf");
        if (!fontFile.isFile() || !boldFile.isFile()) {
            throw new IOException("No se encontraron las fuentes Arial necesarias para el recibo.");
        }

        try (PDDocument document = new PDDocument()) {
            PDType0Font regular = PDType0Font.load(document, fontFile);
            PDType0Font bold = PDType0Font.load(document, boldFile);
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);
            try (PDPageContentStream content = new PDPageContentStream(document, page)) {
                float pageWidth = page.getMediaBox().getWidth();
                float y = page.getMediaBox().getHeight() - 92;
                content.setNonStrokingColor(BLACK);
                content.addRect(MARGIN, y - 64, pageWidth - MARGIN * 2, 64);
                content.fill();
                text(content, bold, 18, Color.WHITE,
                        "RECIBO DE PAGO", MARGIN + 18, y - 28);
                text(content, regular, 10, Color.WHITE,
                        "Inscripciones escolares", MARGIN + 18, y - 46);
                y -= 100;

                y = field(content, bold, regular, "FOLIO", payment.folio(), y);
                y = field(content, bold, regular, "FECHA", payment.paidAt()
                        .format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")), y);
                y = field(content, bold, regular, "MATRÍCULA", payment.enrollmentNumber(), y);
                y = field(content, bold, regular, "ALUMNO", payment.studentName(), y);
                y = field(content, bold, regular, "MÉTODO", payment.method(), y);
                y = field(content, bold, regular, "RECIBIÓ", payment.username(), y);
                y = field(content, bold, regular, "ESTADO", payment.status(), y);
                if ("ANULADO".equals(payment.status())) {
                    y = field(content, bold, regular, "MOTIVO DE ANULACIÓN",
                            payment.annulmentReason(), y);
                    y = field(content, bold, regular, "ANULADO POR",
                            payment.annulledBy(), y);
                    y = field(content, bold, regular, "FECHA DE ANULACIÓN",
                            payment.annulledAt().format(
                                    DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")),
                            y);
                }

                y -= 8;
                content.setStrokingColor(new Color(210, 210, 210));
                content.moveTo(MARGIN, y);
                content.lineTo(pageWidth - MARGIN, y);
                content.stroke();
                y -= 32;
                text(content, bold, 10, GRAY, "IMPORTE PAGADO", MARGIN, y);
                text(content, bold, 18, BLACK, currency(payment.amount()), MARGIN, y - 24);
                text(content, bold, 10, GRAY, "SALDO DESPUÉS DEL PAGO", MARGIN + 250, y);
                text(content, bold, 18, BLACK, currency(payment.balanceAfter()),
                        MARGIN + 250, y - 24);
                text(content, regular, 9, GRAY,
                        "Conserve este recibo como comprobante del registro de pago.",
                        MARGIN, 70);
            }
            document.save(destination.toFile());
        }
    }

    private static float field(
            PDPageContentStream content, PDType0Font bold, PDType0Font regular,
            String label, String value, float y) throws IOException {
        text(content, bold, 8, GRAY, label, MARGIN, y);
        text(content, regular, 12, BLACK, value, MARGIN, y - 17);
        return y - 48;
    }

    private static void text(
            PDPageContentStream content, PDType0Font font, float size,
            Color color, String value, float x, float y) throws IOException {
        content.beginText();
        content.setFont(font, size);
        content.setNonStrokingColor(color);
        content.newLineAtOffset(x, y);
        content.showText(value);
        content.endText();
    }

    private static String currency(BigDecimal amount) {
        return NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-MX")).format(amount);
    }
}
