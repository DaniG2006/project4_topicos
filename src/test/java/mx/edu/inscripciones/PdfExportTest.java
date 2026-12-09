package mx.edu.inscripciones;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PdfExportTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void exportsEnrollmentReportAndPaymentReceiptAndReport() throws Exception {
        Enrollment enrollment = new Enrollment(
                1, "Ana López", "Primaria", 2, 7, "PRI-001", "Calle 1",
                "María López", "5512345678", "GODE561231GR8",
                null, null, BigDecimal.ZERO,
                new BigDecimal("1500.00"), new BigDecimal("1500.00"));
        Payment payment = new Payment(
                1, 1, "REC-123", new BigDecimal("500.00"), new BigDecimal("1000.00"),
                "EFECTIVO", LocalDateTime.of(2026, 12, 8, 12, 0),
                "admin", "PRI-001", "Ana López", "REGISTRADO", null, null, null);
        Payment annulledPayment = new Payment(
                2, 1, "REC-456", new BigDecimal("250.00"), new BigDecimal("750.00"),
                "EFECTIVO", LocalDateTime.of(2026, 12, 8, 12, 30),
                "admin", "PRI-001", "Ana López", "ANULADO", "Captura duplicada",
                LocalDateTime.of(2026, 12, 8, 13, 0), "admin");

        Path enrollmentReport = temporaryDirectory.resolve("inscripciones.pdf");
        EnrollmentReportPdf.save(List.of(enrollment), enrollmentReport);
        assertPdfContains(enrollmentReport, "REPORTE DE INSCRIPCIONES", "PRI-001");

        Path receipt = temporaryDirectory.resolve("recibo.pdf");
        PaymentPdf.save(payment, receipt);
        assertPdfContains(receipt, "RECIBO DE PAGO", "REC-123");

        Path paymentReport = temporaryDirectory.resolve("pagos.pdf");
        PaymentReportPdf.save(List.of(payment, annulledPayment), paymentReport);
        assertPdfContains(
                paymentReport, "REPORTE DE PAGOS", "REC-123", "REC-456", "ANULADO");

        Path annulledReceipt = temporaryDirectory.resolve("recibo-anulado.pdf");
        PaymentPdf.save(annulledPayment, annulledReceipt);
        assertPdfContains(annulledReceipt, "ANULADO", "Captura duplicada");
    }

    private static void assertPdfContains(Path path, String... expectedText) throws Exception {
        try (PDDocument document = Loader.loadPDF(path.toFile())) {
            assertEquals(1, document.getNumberOfPages());
            String text = new PDFTextStripper().getText(document);
            for (String expected : expectedText) {
                assertTrue(text.contains(expected), "PDF text should include " + expected);
            }
        }
    }
}
