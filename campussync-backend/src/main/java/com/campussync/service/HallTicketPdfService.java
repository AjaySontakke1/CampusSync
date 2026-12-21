package com.campussync.service;

import com.campussync.dto.response.ExamScheduleResponseDTO;
import com.campussync.dto.response.HallTicketResponseDTO;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.format.DateTimeFormatter;

/**
 * Renders printable PDF hall tickets for published student hall tickets using OpenPDF,
 * delegating ownership and publication enforcement to {@link HallTicketService}.
 */
@Service
@RequiredArgsConstructor
public class HallTicketPdfService {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd-MM-yyyy");
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("hh:mm a");

    private final HallTicketService hallTicketService;

    /**
     * Generates a printable A4 PDF document for the authenticated student's published hall ticket.
     */
    public byte[] generateHallTicketPdf(Long hallTicketId, String email) {

        HallTicketResponseDTO ticket =
                hallTicketService.getMyPublishedHallTicket(hallTicketId, email);

        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {

            Document document = new Document(PageSize.A4, 40, 40, 40, 40);
            PdfWriter.getInstance(document, outputStream);
            document.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 20);
            Font headingFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12);
            Font normalFont = FontFactory.getFont(FontFactory.HELVETICA, 10);

            addHeaderSection(document, ticket, titleFont, headingFont, normalFont);
            addStudentInfoSection(document, ticket, headingFont);
            addExamScheduleSection(document, ticket, headingFont);
            addFooterSection(document, normalFont);

            document.close();
            return outputStream.toByteArray();
        } catch (DocumentException exception) {
            throw new IllegalStateException("Unable to generate hall ticket PDF", exception);
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to create PDF output", exception);
        }
    }

    private void addHeaderSection(
            Document document,
            HallTicketResponseDTO ticket,
            Font titleFont,
            Font headingFont,
            Font normalFont) throws DocumentException {

        Paragraph title = new Paragraph("EXAMINATION HALL TICKET", titleFont);
        title.setAlignment(Element.ALIGN_CENTER);
        title.setSpacingAfter(8);
        document.add(title);

        Paragraph subtitle = new Paragraph("CampusSync Examination System", normalFont);
        subtitle.setAlignment(Element.ALIGN_CENTER);
        subtitle.setSpacingAfter(20);
        document.add(subtitle);

        Paragraph ticketNumber = new Paragraph(
                "Hall Ticket No: " + ticket.getHallTicketNumber(),
                headingFont);
        ticketNumber.setSpacingAfter(15);
        document.add(ticketNumber);
    }

    private void addStudentInfoSection(
            Document document,
            HallTicketResponseDTO ticket,
            Font headingFont) throws DocumentException {

        document.add(new Paragraph("STUDENT INFORMATION", headingFont));

        PdfPTable studentTable = new PdfPTable(2);
        studentTable.setWidthPercentage(100);
        studentTable.setWidths(new float[]{1, 2});
        studentTable.setSpacingBefore(8);
        studentTable.setSpacingAfter(18);

        addRow(studentTable, "Student Name", ticket.getStudentName());
        addRow(studentTable, "Roll Number", ticket.getRollNumber());
        addRow(studentTable, "Registration Number", ticket.getRegistrationNumber());
        addRow(studentTable, "Course", ticket.getCourseName());
        addRow(studentTable, "Semester", ticket.getSemesterName());
        addRow(studentTable, "Examination Session", ticket.getExaminationSession());

        document.add(studentTable);
    }

    private void addExamScheduleSection(
            Document document,
            HallTicketResponseDTO ticket,
            Font headingFont) throws DocumentException {

        document.add(new Paragraph("EXAMINATION SCHEDULE", headingFont));

        PdfPTable examTable = new PdfPTable(5);
        examTable.setWidthPercentage(100);
        examTable.setWidths(new float[]{2, 1, 1.2f, 1.2f, 1.2f});
        examTable.setSpacingBefore(8);

        addHeader(examTable, "Subject");
        addHeader(examTable, "Code");
        addHeader(examTable, "Date");
        addHeader(examTable, "Start Time");
        addHeader(examTable, "End Time");

        if (ticket.getExaminations() != null) {
            for (ExamScheduleResponseDTO exam : ticket.getExaminations()) {
                addCell(examTable, exam.getSubjectName());
                addCell(examTable, exam.getSubjectCode());
                addCell(examTable, exam.getExamDate() != null ? exam.getExamDate().format(DATE_FORMAT) : "-");
                addCell(examTable, exam.getStartTime() != null ? exam.getStartTime().format(TIME_FORMAT) : "-");
                addCell(examTable, exam.getEndTime() != null ? exam.getEndTime().format(TIME_FORMAT) : "-");
            }
        }

        document.add(examTable);
    }

    private void addFooterSection(Document document, Font normalFont) throws DocumentException {

        Paragraph instructions = new Paragraph(
                "\nIMPORTANT INSTRUCTIONS\n"
                        + "1. Carry this hall ticket to the examination hall.\n"
                        + "2. Follow the examination rules and regulations.\n"
                        + "3. Reach the examination centre before the scheduled time.\n",
                normalFont);
        instructions.setSpacingBefore(20);
        document.add(instructions);

        PdfPTable signatureTable = new PdfPTable(2);
        signatureTable.setWidthPercentage(100);
        signatureTable.setSpacingBefore(45);

        addSignatureCell(signatureTable, "Student Signature");
        addSignatureCell(signatureTable, "Controller of Examinations");

        document.add(signatureTable);
    }

    private void addRow(PdfPTable table, String label, String value) {
        PdfPCell labelCell = new PdfPCell(new Phrase(label));
        PdfPCell valueCell = new PdfPCell(new Phrase(value != null ? value : "-"));
        labelCell.setPadding(8);
        valueCell.setPadding(8);
        table.addCell(labelCell);
        table.addCell(valueCell);
    }

    private void addHeader(PdfPTable table, String text) {
        PdfPCell cell = new PdfPCell(new Phrase(text));
        cell.setPadding(7);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setBackgroundColor(new Color(220, 230, 240));
        table.addCell(cell);
    }

    private void addCell(PdfPTable table, String text) {
        PdfPCell cell = new PdfPCell(new Phrase(text != null ? text : "-"));
        cell.setPadding(7);
        table.addCell(cell);
    }

    private void addSignatureCell(PdfPTable table, String text) {
        PdfPCell cell = new PdfPCell(new Phrase(text));
        cell.setBorder(Rectangle.TOP);
        cell.setPaddingTop(8);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        table.addCell(cell);
    }
}
