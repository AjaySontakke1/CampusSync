package com.campussync.service;

import com.campussync.dto.response.TuitionPaymentReceiptResponseDTO;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class TuitionPaymentReceiptPdfService {

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd-MM-yyyy hh:mm a");

    public byte[] generateReceiptPdf(
            TuitionPaymentReceiptResponseDTO receipt) {

        if (receipt == null) {
            throw new IllegalArgumentException("Receipt details are required");
        }

        try (ByteArrayOutputStream outputStream =
                     new ByteArrayOutputStream()) {

            Document document = new Document(
                    PageSize.A4, 40, 40, 45, 40
            );

            PdfWriter.getInstance(document, outputStream);
            document.open();

            Font titleFont = FontFactory.getFont(
                    FontFactory.HELVETICA_BOLD, 20
            );

            Font headingFont = FontFactory.getFont(
                    FontFactory.HELVETICA_BOLD, 12
            );

            Font normalFont = FontFactory.getFont(
                    FontFactory.HELVETICA, 10
            );

            Font amountFont = FontFactory.getFont(
                    FontFactory.HELVETICA_BOLD, 16
            );

            addHeader(document, receipt, titleFont, normalFont);
            addStudentDetails(document, receipt, headingFont);
            addPaymentDetails(document, receipt, headingFont);
            addAmountSection(document, receipt, amountFont);
            addFooter(document, normalFont);

            document.close();

            return outputStream.toByteArray();

        } catch (DocumentException exception) {
            throw new IllegalStateException(
                    "Unable to generate tuition receipt PDF",
                    exception
            );
        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Unable to create PDF output",
                    exception
            );
        }
    }

    private void addHeader(
            Document document,
            TuitionPaymentReceiptResponseDTO receipt,
            Font titleFont,
            Font normalFont) throws DocumentException {

        Paragraph title = new Paragraph(
                "FEE PAYMENT RECEIPT", titleFont
        );

        title.setAlignment(Element.ALIGN_CENTER);
        title.setSpacingAfter(8);
        document.add(title);

        Paragraph subtitle = new Paragraph(
                "CampusSync College ERP System", normalFont
        );

        subtitle.setAlignment(Element.ALIGN_CENTER);
        subtitle.setSpacingAfter(20);
        document.add(subtitle);

        Paragraph receiptNumber = new Paragraph(
                "Receipt Number: " + safe(receipt.getReceiptNumber())
        );

        receiptNumber.setAlignment(Element.ALIGN_RIGHT);
        receiptNumber.setSpacingAfter(15);
        document.add(receiptNumber);
    }

    private void addStudentDetails(
            Document document,
            TuitionPaymentReceiptResponseDTO receipt,
            Font headingFont) throws DocumentException {

        document.add(new Paragraph(
                "STUDENT INFORMATION", headingFont
        ));

        PdfPTable table = new PdfPTable(2);
        table.setWidthPercentage(100);
        table.setWidths(new float[]{1, 2});
        table.setSpacingBefore(8);
        table.setSpacingAfter(18);

        addRow(table, "Student Name", receipt.getStudentName());
        addRow(table, "Registration Number",
                receipt.getRegistrationNumber());
        addRow(table, "Course", receipt.getCourseName());
        addRow(table, "Semester", receipt.getSemesterName());

        document.add(table);
    }

    private void addPaymentDetails(
            Document document,
            TuitionPaymentReceiptResponseDTO receipt,
            Font headingFont) throws DocumentException {

        document.add(new Paragraph(
                "PAYMENT INFORMATION", headingFont
        ));

        PdfPTable table = new PdfPTable(2);
        table.setWidthPercentage(100);
        table.setWidths(new float[]{1, 2});
        table.setSpacingBefore(8);
        table.setSpacingAfter(18);

        addRow(table, "Payment ID",
                receipt.getPaymentId() != null
                        ? receipt.getPaymentId().toString() : "-");

        addRow(table, "Installment Number",
                receipt.getInstallmentNumber() != null
                        ? receipt.getInstallmentNumber().toString() : "-");

        addRow(table, "Payment Method",
                receipt.getPaymentMethod());

        addRow(table, "Transaction ID",
                receipt.getTransactionId());

        addRow(table, "Payment Date",
                receipt.getPaymentDate() != null
                        ? receipt.getPaymentDate().format(DATE_FORMAT)
                        : "-");

        addRow(table, "Payment Status",
                receipt.getStatus() != null
                        ? receipt.getStatus().name() : "-");

        document.add(table);
    }

    private void addAmountSection(
            Document document,
            TuitionPaymentReceiptResponseDTO receipt,
            Font amountFont) throws DocumentException {

        PdfPTable table = new PdfPTable(1);
        table.setWidthPercentage(100);
        table.setSpacingBefore(10);

        String amount = formatAmount(
                receipt.getAmount(),
                receipt.getCurrency()
        );

        PdfPCell cell = new PdfPCell(
                new Phrase("Amount Paid: " + amount, amountFont)
        );

        cell.setPadding(15);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setBackgroundColor(new Color(230, 240, 230));

        table.addCell(cell);
        document.add(table);
    }

    private void addFooter(
            Document document,
            Font normalFont) throws DocumentException {

        Paragraph footer = new Paragraph(
                "\nThis is a computer-generated payment receipt.\n"
                        + "Please keep this receipt for future reference.\n"
                        + "Thank you.",
                normalFont
        );

        footer.setAlignment(Element.ALIGN_CENTER);
        footer.setSpacingBefore(25);

        document.add(footer);
    }

    private void addRow(
            PdfPTable table,
            String label,
            String value) {

        PdfPCell labelCell = new PdfPCell(
                new Phrase(label)
        );

        PdfPCell valueCell = new PdfPCell(
                new Phrase(safe(value))
        );

        labelCell.setPadding(8);
        valueCell.setPadding(8);

        table.addCell(labelCell);
        table.addCell(valueCell);
    }

    private String safe(String value) {
        return value != null && !value.isBlank() ? value : "-";
    }

    private String formatAmount(
            BigDecimal amount,
            String currency) {

        if (amount == null) {
            return "-";
        }

        NumberFormat formatter =
                NumberFormat.getNumberInstance(Locale.US);

        formatter.setMinimumFractionDigits(2);
        formatter.setMaximumFractionDigits(2);

        return safe(currency) + " " + formatter.format(amount);
    }
}
