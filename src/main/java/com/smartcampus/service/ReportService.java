package com.smartcampus.service;

import com.itextpdf.text.*;
import com.itextpdf.text.pdf.*;
import com.smartcampus.model.Alert;
import com.smartcampus.model.AttendanceSummary;
import com.smartcampus.model.Student;
import com.smartcampus.utils.AppLogger;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import com.itextpdf.text.pdf.draw.LineSeparator;
import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * ReportService - generates PDF and CSV reports for student data and attendance.
 *
 * @author Smart Campus Team
 */
public class ReportService {

    private static final AppLogger logger = AppLogger.getInstance();
    private static final String REPORT_DIR = "reports";
    private static final DateTimeFormatter FILE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
    private static final DateTimeFormatter DISPLAY_FMT = DateTimeFormatter.ofPattern("dd-MMM-yyyy HH:mm");

    // PDF Fonts & Colors
    private static final Font TITLE_FONT   = new Font(Font.FontFamily.HELVETICA, 18, Font.BOLD,  new BaseColor(13, 71, 161));
    private static final Font HEADER_FONT  = new Font(Font.FontFamily.HELVETICA, 11, Font.BOLD,  BaseColor.WHITE);
    private static final Font NORMAL_FONT  = new Font(Font.FontFamily.HELVETICA, 10, Font.NORMAL, BaseColor.BLACK);
    private static final Font SMALL_FONT   = new Font(Font.FontFamily.HELVETICA,  9, Font.NORMAL, new BaseColor(97, 97, 97));
    private static final BaseColor TABLE_HEADER_BG = new BaseColor(13, 71, 161);
    private static final BaseColor ROW_ALT_BG      = new BaseColor(232, 240, 254);

    public ReportService() {
        try {
            Files.createDirectories(Paths.get(REPORT_DIR));
        } catch (IOException e) {
            logger.error("REPORT", "Cannot create reports directory: " + e.getMessage());
        }
    }

    // ----------------------------------------------------------------
    // PDF REPORTS
    // ----------------------------------------------------------------

    /**
     * Generates a full student list PDF report.
     *
     * @param students list of students
     * @return path to generated PDF file
     */
    public String generateStudentReportPDF(List<Student> students) {
        String filename = REPORT_DIR + "/StudentReport_" + LocalDateTime.now().format(FILE_FMT) + ".pdf";
        try {
            Document doc = new Document(PageSize.A4.rotate(), 30, 30, 40, 40);
            PdfWriter.getInstance(doc, new FileOutputStream(filename));
            doc.open();

            addPdfHeader(doc, "Student Master Report", "All Active Students");
            addInfoLine(doc, "Generated: " + LocalDateTime.now().format(DISPLAY_FMT)
                    + "  |  Total Students: " + students.size());
            doc.add(Chunk.NEWLINE);

            // Table
            PdfPTable table = new PdfPTable(new float[]{1.5f, 3f, 2f, 2.5f, 1f, 1.2f, 1.5f});
            table.setWidthPercentage(100);
            addTableHeaders(table, "Stu. ID", "Full Name", "Department", "Email", "Sem", "CGPA", "Admitted");
            boolean alt = false;
            for (Student s : students) {
                BaseColor bg = alt ? ROW_ALT_BG : BaseColor.WHITE;
                addTableRow(table, bg,
                        s.getStudentId(), s.getFullName(), s.getDepartmentName(),
                        s.getEmail(), String.valueOf(s.getSemester()),
                        String.format("%.2f", s.getCgpa()),
                        s.getAdmissionDate() != null ? s.getAdmissionDate().toString() : "-"
                );
                alt = !alt;
            }
            doc.add(table);
            addPdfFooter(doc);
            doc.close();
            logger.info("REPORT", "Student PDF generated: " + filename);
            return filename;
        } catch (Exception e) {
            logger.error("REPORT", "Student PDF error: " + e.getMessage());
            return null;
        }
    }

    /**
     * Generates an attendance summary PDF report.
     *
     * @param summaries list of AttendanceSummary
     * @return path to generated PDF
     */
    public String generateAttendanceReportPDF(List<AttendanceSummary> summaries) {
        String filename = REPORT_DIR + "/AttendanceReport_" + LocalDateTime.now().format(FILE_FMT) + ".pdf";
        try {
            Document doc = new Document(PageSize.A4.rotate(), 30, 30, 40, 40);
            PdfWriter.getInstance(doc, new FileOutputStream(filename));
            doc.open();

            addPdfHeader(doc, "Attendance Summary Report", "Student Attendance Analysis");
            addInfoLine(doc, "Generated: " + LocalDateTime.now().format(DISPLAY_FMT)
                    + "  |  Threshold: 75%");
            doc.add(Chunk.NEWLINE);

            PdfPTable table = new PdfPTable(new float[]{1.5f, 3f, 3f, 1f, 1f, 1.5f, 2f});
            table.setWidthPercentage(100);
            addTableHeaders(table, "Stu. ID", "Student Name", "Subject", "Total", "Present", "Attendance%", "Status");

            boolean alt = false;
            for (AttendanceSummary s : summaries) {
                BaseColor bg = getRiskColor(s.getRiskLevel(), alt);
                addTableRow(table, bg,
                        s.getStudentCode(), s.getStudentName(), s.getSubjectName(),
                        String.valueOf(s.getTotalClasses()),
                        String.valueOf(s.getPresentCount()),
                        s.getFormattedPercent(),
                        s.getRiskLevel()
                );
                alt = !alt;
            }
            doc.add(table);

            // Legend
            doc.add(Chunk.NEWLINE);
            doc.add(new Paragraph("Legend:  SAFE (≥75%)  |  WARNING (60-74%)  |  CRITICAL (<60%)", SMALL_FONT));
            addPdfFooter(doc);
            doc.close();
            logger.info("REPORT", "Attendance PDF generated: " + filename);
            return filename;
        } catch (Exception e) {
            logger.error("REPORT", "Attendance PDF error: " + e.getMessage());
            return null;
        }
    }

    /**
     * Generates an alerts report PDF.
     */
    public String generateAlertsReportPDF(List<Alert> alerts) {
        String filename = REPORT_DIR + "/AlertsReport_" + LocalDateTime.now().format(FILE_FMT) + ".pdf";
        try {
            Document doc = new Document(PageSize.A4, 30, 30, 40, 40);
            PdfWriter.getInstance(doc, new FileOutputStream(filename));
            doc.open();

            addPdfHeader(doc, "Student Alerts Report", "Attendance Risk Alerts");
            addInfoLine(doc, "Generated: " + LocalDateTime.now().format(DISPLAY_FMT)
                    + "  |  Total Alerts: " + alerts.size());
            doc.add(Chunk.NEWLINE);

            PdfPTable table = new PdfPTable(new float[]{1.5f, 2.5f, 2.5f, 5f, 1.5f});
            table.setWidthPercentage(100);
            addTableHeaders(table, "Stu. ID", "Student Name", "Type", "Message", "Status");

            boolean alt = false;
            for (Alert a : alerts) {
                BaseColor bg = a.isResolved() ? new BaseColor(200, 230, 201) : (alt ? ROW_ALT_BG : BaseColor.WHITE);
                addTableRow(table, bg,
                        a.getStudentCode() != null ? a.getStudentCode() : "-",
                        a.getStudentName() != null ? a.getStudentName() : "-",
                        a.getAlertType().name().replace('_', ' '),
                        a.getMessage().length() > 80 ? a.getMessage().substring(0, 80) + "..." : a.getMessage(),
                        a.isResolved() ? "RESOLVED" : "ACTIVE"
                );
                alt = !alt;
            }
            doc.add(table);
            addPdfFooter(doc);
            doc.close();
            logger.info("REPORT", "Alerts PDF generated: " + filename);
            return filename;
        } catch (Exception e) {
            logger.error("REPORT", "Alerts PDF error: " + e.getMessage());
            return null;
        }
    }

    // ----------------------------------------------------------------
    // CSV REPORTS
    // ----------------------------------------------------------------

    /**
     * Exports student data to CSV.
     *
     * @param students list to export
     * @return file path
     */
    public String exportStudentsCSV(List<Student> students) {
        String filename = REPORT_DIR + "/Students_" + LocalDateTime.now().format(FILE_FMT) + ".csv";
        try (FileWriter fw = new FileWriter(filename);
             CSVPrinter printer = new CSVPrinter(fw, CSVFormat.DEFAULT
                     .withHeader("Student ID", "Full Name", "Department", "Email", "Phone",
                             "Semester", "Section", "CGPA", "Admission Date", "Status"))) {
            for (Student s : students) {
                printer.printRecord(
                        s.getStudentId(), s.getFullName(), s.getDepartmentName(),
                        s.getEmail(), s.getPhone(), s.getSemester(), s.getSection(),
                        String.format("%.2f", s.getCgpa()),
                        s.getAdmissionDate(), s.isActive() ? "Active" : "Inactive"
                );
            }
            logger.info("REPORT", "Students CSV exported: " + filename);
            return filename;
        } catch (IOException e) {
            logger.error("REPORT", "CSV export error: " + e.getMessage());
            return null;
        }
    }

    /**
     * Exports attendance summaries to CSV.
     */
    public String exportAttendanceCSV(List<AttendanceSummary> summaries) {
        String filename = REPORT_DIR + "/Attendance_" + LocalDateTime.now().format(FILE_FMT) + ".csv";
        try (FileWriter fw = new FileWriter(filename);
             CSVPrinter printer = new CSVPrinter(fw, CSVFormat.DEFAULT
                     .withHeader("Student ID", "Student Name", "Subject", "Total Classes",
                             "Present", "Absent", "Attendance %", "Risk Level"))) {
            for (AttendanceSummary s : summaries) {
                printer.printRecord(
                        s.getStudentCode(), s.getStudentName(), s.getSubjectName(),
                        s.getTotalClasses(), s.getPresentCount(), s.getAbsentCount(),
                        String.format("%.1f", s.getAttendancePercent()), s.getRiskLevel()
                );
            }
            logger.info("REPORT", "Attendance CSV exported: " + filename);
            return filename;
        } catch (IOException e) {
            logger.error("REPORT", "Attendance CSV error: " + e.getMessage());
            return null;
        }
    }

    // ----------------------------------------------------------------
    // PDF Helper Methods
    // ----------------------------------------------------------------

    private void addPdfHeader(Document doc, String title, String subtitle) throws DocumentException {
        Paragraph t = new Paragraph(title, TITLE_FONT);
        t.setAlignment(Element.ALIGN_CENTER);
        doc.add(t);
        Paragraph s = new Paragraph(subtitle, SMALL_FONT);
        s.setAlignment(Element.ALIGN_CENTER);
        doc.add(s);

        // Horizontal rule
        LineSeparator ls = new LineSeparator();
        ls.setLineColor(new BaseColor(13, 71, 161));
        doc.add(new Chunk(ls));
    }

    private void addInfoLine(Document doc, String info) throws DocumentException {
        Paragraph p = new Paragraph(info, SMALL_FONT);
        p.setAlignment(Element.ALIGN_RIGHT);
        doc.add(p);
    }

    private void addPdfFooter(Document doc) throws DocumentException {
        doc.add(Chunk.NEWLINE);
        LineSeparator ls = new LineSeparator();
        ls.setLineColor(new BaseColor(200, 200, 200));
        doc.add(ls);
        Paragraph footer = new Paragraph(
                "Smart Campus Analytics System  |  Generated on " + LocalDate.now(), SMALL_FONT);
        footer.setAlignment(Element.ALIGN_CENTER);
        doc.add(footer);
    }

    private void addTableHeaders(PdfPTable table, String... headers) {
        for (String h : headers) {
            PdfPCell cell = new PdfPCell(new Phrase(h, HEADER_FONT));
            cell.setBackgroundColor(TABLE_HEADER_BG);
            cell.setHorizontalAlignment(Element.ALIGN_CENTER);
            cell.setPadding(6);
            table.addCell(cell);
        }
    }

    private void addTableRow(PdfPTable table, BaseColor bg, String... values) {
        for (String v : values) {
            PdfPCell cell = new PdfPCell(new Phrase(v != null ? v : "-", NORMAL_FONT));
            cell.setBackgroundColor(bg);
            cell.setPadding(5);
            table.addCell(cell);
        }
    }

    private BaseColor getRiskColor(String risk, boolean alt) {
        return switch (risk) {
            case "CRITICAL" -> new BaseColor(255, 205, 210);
            case "WARNING"  -> new BaseColor(255, 236, 179);
            default         -> alt ? ROW_ALT_BG : BaseColor.WHITE;
        };
    }
}
