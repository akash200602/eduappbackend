package in.eduintern.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.lowagie.text.*;
import com.lowagie.text.Font;
import com.lowagie.text.Image;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.*;
import in.eduintern.model.*;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class PdfService {

    private static final Color PRIMARY = new Color(16, 42, 67);       // #102A43
    private static final Color SECONDARY = new Color(37, 99, 235);    // #2563EB
    private static final Color ACCENT = new Color(16, 185, 129);      // #10B981
    private static final Color MUTED = new Color(100, 116, 139);      // #64748B
    private static final Color LIGHT_BG = new Color(248, 250, 252);   // #F8FAFC
    private static final Color BORDER = new Color(203, 213, 225);     // #CBD5E1

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy");
    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a")
            .withZone(ZoneId.of("Asia/Kolkata"));

    public byte[] generateCertificatePdf(Certificate cert) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4.rotate(), 42, 42, 36, 36);
            PdfWriter writer = PdfWriter.getInstance(doc, baos);
            doc.open();

            PdfContentByte cb = writer.getDirectContent();
            Rectangle page = doc.getPageSize();

            // Outer navy border + inner blue border
            cb.setColorStroke(PRIMARY);
            cb.setLineWidth(6f);
            cb.rectangle(20, 20, page.getWidth() - 40, page.getHeight() - 40);
            cb.stroke();

            cb.setColorStroke(SECONDARY);
            cb.setLineWidth(1.5f);
            cb.rectangle(29, 29, page.getWidth() - 58, page.getHeight() - 58);
            cb.stroke();

            // Accent top stripe
            cb.setColorFill(PRIMARY);
            cb.rectangle(29, page.getHeight() - 39, page.getWidth() - 58, 10);
            cb.fill();

            // Header
            Font brandFont = new Font(Font.HELVETICA, 14, Font.BOLD, SECONDARY);
            Font titleFont = new Font(Font.HELVETICA, 30, Font.BOLD, PRIMARY);
            Font subtitleFont = new Font(Font.HELVETICA, 12, Font.NORMAL, MUTED);
            Font nameFont = new Font(Font.HELVETICA, 26, Font.BOLD, PRIMARY);
            Font bodyFont = new Font(Font.HELVETICA, 12, Font.NORMAL, new Color(30, 41, 59));
            Font boldBody = new Font(Font.HELVETICA, 12, Font.BOLD, PRIMARY);
            Font smallMuted = new Font(Font.HELVETICA, 8.5f, Font.NORMAL, MUTED);

            Paragraph brand = new Paragraph("EDUINTERN  |  UNIVERSITY INTERNSHIP & LMS PLATFORM", brandFont);
            brand.setAlignment(Element.ALIGN_CENTER);
            brand.setSpacingBefore(18);
            doc.add(brand);

            Paragraph title = new Paragraph("CERTIFICATE OF COMPLETION", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingBefore(10);
            doc.add(title);

            Paragraph certify = new Paragraph("This is to certify that", subtitleFont);
            certify.setAlignment(Element.ALIGN_CENTER);
            certify.setSpacingBefore(14);
            doc.add(certify);

            User student = cert.getStudent();
            Course course = cert.getCourse();

            Paragraph studentName = new Paragraph(student.getName().toUpperCase(), nameFont);
            studentName.setAlignment(Element.ALIGN_CENTER);
            studentName.setSpacingBefore(6);
            doc.add(studentName);

            Paragraph affiliation = new Paragraph();
            affiliation.setAlignment(Element.ALIGN_CENTER);
            affiliation.setSpacingBefore(6);
            affiliation.add(new Chunk(safe(student.getCollegeName(), "Affiliated College") + "  •  ", bodyFont));
            affiliation.add(new Chunk(safe(student.getUniversityName(), "University"), boldBody));
            if (student.getUniversityRollNumber() != null && !student.getUniversityRollNumber().isBlank()) {
                affiliation.add(new Chunk("  •  Roll No: " + student.getUniversityRollNumber(), subtitleFont));
            }
            doc.add(affiliation);

            Paragraph body = new Paragraph();
            body.setAlignment(Element.ALIGN_CENTER);
            body.setSpacingBefore(14);
            body.setLeading(20);
            body.add(new Chunk("has successfully completed the structured internship training program in\n", bodyFont));
            body.add(new Chunk(course.getTitle(), new Font(Font.HELVETICA, 16, Font.BOLD, SECONDARY)));
            body.add(new Chunk("\nDuration: " + course.getDurationDays() + " Days (" + course.getDurationHours() + " Guided Hours)"
                    + "   |   Completion Date: " + cert.getCompletionDate().format(DATE_FMT)
                    + "   |   Assessment Score: " + String.format("%.1f%%", cert.getScorePercent())
                    + "   |   Attendance: " + String.format("%.1f%%", cert.getAttendancePercent()),
                    bodyFont));
            doc.add(body);

            // Signature & QR Row
            PdfPTable footerTable = new PdfPTable(3);
            footerTable.setWidthPercentage(92);
            footerTable.setWidths(new float[]{34, 32, 34});
            footerTable.setSpacingBefore(32);

            // Left signature placeholder
            PdfPCell sig1 = new PdfPCell();
            sig1.setBorder(Rectangle.NO_BORDER);
            sig1.setHorizontalAlignment(Element.ALIGN_CENTER);
            sig1.setVerticalAlignment(Element.ALIGN_BOTTOM);
            Paragraph line1 = new Paragraph("__________________________\nAuthorized Program Director\nEduIntern Academic Cell", subtitleFont);
            line1.setAlignment(Element.ALIGN_CENTER);
            sig1.addElement(line1);
            footerTable.addCell(sig1);

            // Center QR code
            PdfPCell qrCell = new PdfPCell();
            qrCell.setBorder(Rectangle.NO_BORDER);
            qrCell.setHorizontalAlignment(Element.ALIGN_CENTER);
            Image qrImage = createQrImage(cert.getVerificationUrl(), 84);
            qrImage.setAlignment(Element.ALIGN_CENTER);
            qrCell.addElement(qrImage);
            Paragraph certIdText = new Paragraph("ID: " + cert.getCertificateId() + "\nIssued: " + cert.getIssueDate().format(DATE_FMT), smallMuted);
            certIdText.setAlignment(Element.ALIGN_CENTER);
            qrCell.addElement(certIdText);
            footerTable.addCell(qrCell);

            // Right signature placeholder
            PdfPCell sig2 = new PdfPCell();
            sig2.setBorder(Rectangle.NO_BORDER);
            sig2.setHorizontalAlignment(Element.ALIGN_CENTER);
            sig2.setVerticalAlignment(Element.ALIGN_BOTTOM);
            Paragraph line2 = new Paragraph("__________________________\nFaculty / College Coordinator\n(Institution Verification Seal)", subtitleFont);
            line2.setAlignment(Element.ALIGN_CENTER);
            sig2.addElement(line2);
            footerTable.addCell(sig2);

            doc.add(footerTable);

            String disclaimer = student.getUniversity() != null && student.getUniversity().getApprovalDisclaimer() != null
                    ? student.getUniversity().getApprovalDisclaimer()
                    : "Platform-provided structured training certificate. Formal academic credit, approval, or UGC equivalency is governed by the student's university ordinances.";
            Paragraph note = new Paragraph("Compliance Note: " + disclaimer + " Verify authenticity at: " + cert.getVerificationUrl(), smallMuted);
            note.setAlignment(Element.ALIGN_CENTER);
            note.setSpacingBefore(14);
            doc.add(note);

            doc.close();
            return baos.toByteArray();
        } catch (Exception ex) {
            throw new RuntimeException("Failed to generate certificate PDF", ex);
        }
    }

    public byte[] generateReceiptPdf(Payment payment) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 42, 42, 40, 40);
            PdfWriter.getInstance(doc, baos);
            doc.open();

            addStandardHeader(doc, "PAYMENT RECEIPT", "Receipt No: " + payment.getReceiptNumber());

            PdfPTable meta = new PdfPTable(2);
            meta.setWidthPercentage(100);
            meta.setSpacingBefore(16);
            meta.setWidths(new float[]{45, 55});

            User s = payment.getStudent();
            Course c = payment.getCourse();

            addMetaRow(meta, "Student Name", s.getName());
            addMetaRow(meta, "Email / Mobile", s.getEmail() + " / " + s.getMobile());
            addMetaRow(meta, "University", safe(s.getUniversityName(), "-"));
            addMetaRow(meta, "College", safe(s.getCollegeName(), "-"));
            addMetaRow(meta, "Roll Number", safe(s.getUniversityRollNumber(), "-"));
            addMetaRow(meta, "Internship Program", c.getTitle());
            addMetaRow(meta, "Duration", c.getDurationDays() + " Days / " + c.getDurationHours() + " Hours");
            addMetaRow(meta, "Order ID", payment.getOrderId());
            addMetaRow(meta, "Transaction / Payment ID", safe(payment.getPaymentId(), "-"));
            addMetaRow(meta, "Payment Provider", payment.getProvider() + ("MOCK".equals(payment.getProvider()) ? " (Development Simulation)" : ""));
            addMetaRow(meta, "Payment Status", payment.getStatus().name());
            addMetaRow(meta, "Payment Date", payment.getPaidAt() != null ? DT_FMT.format(payment.getPaidAt()) : DT_FMT.format(payment.getCreatedAt()));
            addMetaRow(meta, "Amount Paid", payment.getCurrency() + " " + String.format("%.2f", payment.getAmount()));

            doc.add(meta);

            Paragraph statusNote = new Paragraph(
                    "MOCK".equals(payment.getProvider())
                            ? "Note: This receipt was generated under the local development mock payment gateway. Switch to live Razorpay credentials for production collections."
                            : "This is a system-generated electronic payment receipt verified via HMAC-SHA256 gateway signature.",
                    new Font(Font.HELVETICA, 9, Font.ITALIC, MUTED));
            statusNote.setSpacingBefore(22);
            doc.add(statusNote);

            addComplianceFooter(doc);
            doc.close();
            return baos.toByteArray();
        } catch (Exception ex) {
            throw new RuntimeException("Failed to generate receipt PDF", ex);
        }
    }

    public byte[] generateMarksheetPdf(User student, Course course, double attendancePercent,
                                       List<AssignmentSubmission> assignmentSubs,
                                       AssessmentSubmission assessmentSub,
                                       Certificate cert) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 42, 42, 40, 40);
            PdfWriter.getInstance(doc, baos);
            doc.open();

            addStandardHeader(doc, "INTERNSHIP PERFORMANCE MARKSHEET", "Academic Session: " + safe(student.getAcademicSession(), "2026-27"));

            PdfPTable info = new PdfPTable(2);
            info.setWidthPercentage(100);
            info.setSpacingBefore(14);
            addMetaRow(info, "Student Name", student.getName());
            addMetaRow(info, "University Roll No.", safe(student.getUniversityRollNumber(), "-"));
            addMetaRow(info, "University", safe(student.getUniversityName(), "-"));
            addMetaRow(info, "College", safe(student.getCollegeName(), "-"));
            addMetaRow(info, "Department / Semester", safe(student.getDepartment(), "-") + " / " + safe(student.getSemester(), "-"));
            addMetaRow(info, "Program Title", course.getTitle());
            addMetaRow(info, "Duration", course.getDurationDays() + " Days (" + course.getDurationHours() + " Hours)");
            doc.add(info);

            Paragraph sec = new Paragraph("Evaluation Summary", new Font(Font.HELVETICA, 13, Font.BOLD, PRIMARY));
            sec.setSpacingBefore(18);
            sec.setSpacingAfter(8);
            doc.add(sec);

            PdfPTable eval = new PdfPTable(4);
            eval.setWidthPercentage(100);
            eval.setWidths(new float[]{40, 20, 20, 20});
            addTableHeader(eval, "Component", "Requirement", "Achieved", "Status");

            boolean attPass = attendancePercent >= course.getMinAttendancePercent();
            addTableRow(eval, "Live Class Attendance", ">= " + course.getMinAttendancePercent() + "%",
                    String.format("%.1f%%", attendancePercent), attPass ? "MET" : "PENDING");

            double asgnAvg = 0;
            String asgnAchieved = "Not Submitted";
            boolean asgnMet = !course.isRequiresAssignment();
            if (!assignmentSubs.isEmpty()) {
                long graded = assignmentSubs.stream().filter(a -> a.getMarks() != null).count();
                if (graded > 0) {
                    double sumObt = assignmentSubs.stream().filter(a -> a.getMarks() != null).mapToDouble(AssignmentSubmission::getMarks).sum();
                    double sumMax = assignmentSubs.stream().filter(a -> a.getMarks() != null).mapToDouble(a -> a.getAssignment().getMaxMarks()).sum();
                    asgnAvg = sumMax > 0 ? (sumObt * 100.0 / sumMax) : 0;
                    asgnAchieved = String.format("%.1f%%", asgnAvg);
                } else {
                    asgnAchieved = assignmentSubs.size() + " Submitted";
                }
                asgnMet = true;
            }
            addTableRow(eval, "Assignments & Report", course.isRequiresAssignment() ? "Submission Req." : "Optional",
                    asgnAchieved, asgnMet ? "MET" : "PENDING");

            String mcqAchieved = assessmentSub != null ? String.format("%.1f%% (%d/%d)", assessmentSub.getScorePercent(), assessmentSub.getObtainedMarks(), assessmentSub.getTotalMarks()) : "Not Attempted";
            boolean mcqPass = assessmentSub != null && assessmentSub.isPassed();
            addTableRow(eval, "MCQ Final Assessment", ">= " + course.getPassingPercentage() + "%",
                    mcqAchieved, mcqPass ? "PASSED" : (assessmentSub == null ? "PENDING" : "NOT PASSED"));

            doc.add(eval);

            Paragraph overall = new Paragraph();
            overall.setSpacingBefore(18);
            overall.add(new Chunk("Overall Completion Status: ", new Font(Font.HELVETICA, 11, Font.BOLD, PRIMARY)));
            if (cert != null && cert.getStatus() == CertificateStatus.ISSUED) {
                overall.add(new Chunk("COMPLETED  (Certificate ID: " + cert.getCertificateId() + ")", new Font(Font.HELVETICA, 11, Font.BOLD, ACCENT)));
            } else {
                overall.add(new Chunk("IN PROGRESS", new Font(Font.HELVETICA, 11, Font.BOLD, SECONDARY)));
            }
            doc.add(overall);

            addComplianceFooter(doc);
            doc.close();
            return baos.toByteArray();
        } catch (Exception ex) {
            throw new RuntimeException("Failed to generate marksheet PDF", ex);
        }
    }

    public byte[] generateLetterPdf(String kind, User student, Course course) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 48, 48, 42, 42);
            PdfWriter.getInstance(doc, baos);
            doc.open();

            String title;
            String sub;
            if ("consent".equals(kind)) {
                title = "INTERNSHIP CONSENT LETTER TEMPLATE";
                sub = "For Submission to College / Department Coordinator";
            } else if ("acceptance".equals(kind)) {
                title = "INTERNSHIP ENROLLMENT & ACCEPTANCE LETTER";
                sub = "Confirmation of Structured Training Seat";
            } else {
                title = "INTERNSHIP REPORT PREPARATION GUIDE";
                sub = course.getTitle();
            }

            addStandardHeader(doc, title, sub);
            Font body = new Font(Font.HELVETICA, 11, Font.NORMAL, new Color(30, 41, 59));
            Font bold = new Font(Font.HELVETICA, 11, Font.BOLD, PRIMARY);

            if ("consent".equals(kind)) {
                doc.add(spacePara(18, "To,\nThe Head of Department / Internship Coordinator,\n"
                        + safe(student.getCollegeName(), "[College Name]") + "\n"
                        + safe(student.getUniversityName(), "[University Name]"), body));
                doc.add(spacePara(14, "Subject: Consent Request to Pursue Online Structured Internship – " + course.getTitle(), bold));
                doc.add(spacePara(12, "Respected Sir/Madam,\n\nI, " + student.getName()
                        + " (University Roll No: " + safe(student.getUniversityRollNumber(), "N/A")
                        + ", Department: " + safe(student.getDepartment(), "N/A")
                        + ", Semester: " + safe(student.getSemester(), "N/A")
                        + "), seek your permission to participate in the " + course.getDurationDays() + "-day ("
                        + course.getDurationHours() + " guided hours) structured internship training program titled \""
                        + course.getTitle() + "\" facilitated through the EduIntern platform.", body));
                doc.add(spacePara(12, "I understand that this program provides structured guided learning, assignments, and assessment documentation, and that any formal academic credit recognition is subject to the university's ordinances and department approval.", body));
                doc.add(spacePara(28, "Student Signature: ________________________        Coordinator Approval: ________________________\nDate: ________________________", body));
            } else if ("acceptance".equals(kind)) {
                doc.add(spacePara(18, "Date: " + java.time.LocalDate.now().format(DATE_FMT), body));
                doc.add(spacePara(12, "Dear " + student.getName() + ",", bold));
                doc.add(spacePara(10, "We are pleased to confirm your enrollment in the structured internship training program detailed below:", body));
                PdfPTable t = new PdfPTable(2);
                t.setWidthPercentage(100);
                t.setSpacingBefore(12);
                addMetaRow(t, "Program", course.getTitle());
                addMetaRow(t, "Duration", course.getDurationDays() + " Days / " + course.getDurationHours() + " Guided Hours");
                addMetaRow(t, "Lead Mentor", course.getMentorName() + (course.getMentorRole() != null ? " (" + course.getMentorRole() + ")" : ""));
                addMetaRow(t, "Schedule", safe(course.getScheduleText(), "Refer to Student Dashboard"));
                addMetaRow(t, "Student Roll Number", safe(student.getUniversityRollNumber(), "-"));
                addMetaRow(t, "College / University", safe(student.getCollegeName(), "-") + " / " + safe(student.getUniversityName(), "-"));
                addMetaRow(t, "Payment Reference", safe(student.getPaymentRef(), "-"));
                addMetaRow(t, "Completion Criteria", "Attendance >= " + course.getMinAttendancePercent() + "%, Assessment >= " + course.getPassingPercentage() + "%" + (course.isRequiresAssignment() ? ", Assignment Submitted" : ""));
                doc.add(t);
                doc.add(spacePara(24, "Sincerely,\nProgram Coordination Office\nEduIntern Platform", bold));
            } else {
                doc.add(spacePara(16, "Recommended Structure for Final Internship Report", bold));
                doc.add(spacePara(8, "1. Title Page (Student Name, Roll No., College, University, Program Title, Mentor)\n"
                        + "2. Certificate / Acceptance Letter Copy\n"
                        + "3. Student Declaration & Acknowledgement\n"
                        + "4. Executive Summary (250–350 words)\n"
                        + "5. Weekly Learning Log & Key Topics Covered (" + course.getDurationHours() + " hours)\n"
                        + "6. Practical Assignment / Case Study Methodology & Findings\n"
                        + "7. Tools, Technologies, or Frameworks Practiced\n"
                        + "8. Challenges Encountered & Learning Outcomes\n"
                        + "9. Conclusion & Future Scope\n"
                        + "10. References & Appendices (Screenshots, Datasets, Attendance Summary)", body));
                doc.add(spacePara(12, "Formatting Guidelines: A4 page size, 12 pt readable font, 1.5 line spacing, numbered headings and figures. Export final report as PDF before uploading to your student dashboard (max 10 MB).", body));
            }

            addComplianceFooter(doc);
            doc.close();
            return baos.toByteArray();
        } catch (Exception ex) {
            throw new RuntimeException("Failed to generate document PDF", ex);
        }
    }

    private void addStandardHeader(Document doc, String heading, String subheading) throws DocumentException {
        Paragraph brand = new Paragraph("EDUINTERN  •  University Internship & Learning Platform",
                new Font(Font.HELVETICA, 10, Font.BOLD, SECONDARY));
        doc.add(brand);

        Paragraph h = new Paragraph(heading, new Font(Font.HELVETICA, 19, Font.BOLD, PRIMARY));
        h.setSpacingBefore(4);
        doc.add(h);

        Paragraph sub = new Paragraph(subheading, new Font(Font.HELVETICA, 10.5f, Font.NORMAL, MUTED));
        sub.setSpacingAfter(10);
        doc.add(sub);

        PdfPTable line = new PdfPTable(1);
        line.setWidthPercentage(100);
        PdfPCell c = new PdfPCell();
        c.setFixedHeight(2.5f);
        c.setBackgroundColor(PRIMARY);
        c.setBorder(Rectangle.NO_BORDER);
        line.addCell(c);
        doc.add(line);
    }

    private void addMetaRow(PdfPTable table, String label, String value) {
        PdfPCell k = new PdfPCell(new Phrase(label, new Font(Font.HELVETICA, 10, Font.BOLD, MUTED)));
        k.setBackgroundColor(LIGHT_BG);
        k.setPadding(7);
        k.setBorderColor(BORDER);
        PdfPCell v = new PdfPCell(new Phrase(value, new Font(Font.HELVETICA, 10.5f, Font.NORMAL, PRIMARY)));
        v.setPadding(7);
        v.setBorderColor(BORDER);
        table.addCell(k);
        table.addCell(v);
    }

    private void addTableHeader(PdfPTable table, String... cols) {
        for (String col : cols) {
            PdfPCell c = new PdfPCell(new Phrase(col, new Font(Font.HELVETICA, 10, Font.BOLD, Color.WHITE)));
            c.setBackgroundColor(PRIMARY);
            c.setPadding(7);
            c.setBorderColor(PRIMARY);
            table.addCell(c);
        }
    }

    private void addTableRow(PdfPTable table, String... cols) {
        for (String col : cols) {
            PdfPCell c = new PdfPCell(new Phrase(col, new Font(Font.HELVETICA, 10, Font.NORMAL, PRIMARY)));
            c.setPadding(7);
            c.setBorderColor(BORDER);
            table.addCell(c);
        }
    }

    private Paragraph spacePara(float before, String text, Font font) {
        Paragraph p = new Paragraph(text, font);
        p.setSpacingBefore(before);
        p.setLeading(16);
        return p;
    }

    private void addComplianceFooter(Document doc) throws DocumentException {
        Paragraph f = new Paragraph(
                "Compliance Notice: EduIntern facilitates structured internship training and LMS documentation. "
                        + "Platform-provided training is distinct from formal university approval, academic credit allocation, or UGC recognition. "
                        + "Please consult your university/college ordinances regarding credit eligibility.",
                new Font(Font.HELVETICA, 8, Font.NORMAL, MUTED));
        f.setSpacingBefore(28);
        doc.add(f);
    }

    private Image createQrImage(String text, int size) throws WriterException, IOException, BadElementException {
        QRCodeWriter writer = new QRCodeWriter();
        BitMatrix matrix = writer.encode(text, BarcodeFormat.QR_CODE, size, size);
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            MatrixToImageWriter.writeToStream(matrix, "PNG", out);
            return Image.getInstance(out.toByteArray());
        }
    }

    private String safe(String v, String fallback) {
        return v == null || v.isBlank() ? fallback : v;
    }
}
