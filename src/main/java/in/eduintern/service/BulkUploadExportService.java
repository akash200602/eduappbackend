package in.eduintern.service;

import in.eduintern.exception.ApiException;
import in.eduintern.model.*;
import in.eduintern.repository.*;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Service
public class BulkUploadExportService {

    private static final List<String> REQUIRED_COLUMNS = List.of("name", "email", "mobile");

    private final UserRepository userRepo;
    private final CollegeRepository collegeRepo;
    private final CourseRepository courseRepo;
    private final EnrollmentRepository enrollmentRepo;
    private final CertificateService certService;
    private final CertificateRepository certRepo;
    private final AssessmentSubmissionRepository submissionRepo;
    private final PasswordEncoder passwordEncoder;
    private final ActivityLogService activityLog;

    public BulkUploadExportService(
            UserRepository userRepo,
            CollegeRepository collegeRepo,
            CourseRepository courseRepo,
            EnrollmentRepository enrollmentRepo,
            CertificateService certService,
            CertificateRepository certRepo,
            AssessmentSubmissionRepository submissionRepo,
            PasswordEncoder passwordEncoder,
            ActivityLogService activityLog) {
        this.userRepo = userRepo;
        this.collegeRepo = collegeRepo;
        this.courseRepo = courseRepo;
        this.enrollmentRepo = enrollmentRepo;
        this.certService = certService;
        this.certRepo = certRepo;
        this.submissionRepo = submissionRepo;
        this.passwordEncoder = passwordEncoder;
        this.activityLog = activityLog;
    }

    public Map<String, Object> processBulkUpload(MultipartFile file, User actor, Long defaultCollegeId) {
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("Please upload a non-empty CSV or XLSX file.");
        }
        String name = file.getOriginalFilename() != null ? file.getOriginalFilename().toLowerCase() : "";
        List<Map<String, String>> rows;
        try {
            if (name.endsWith(".csv")) {
                rows = parseCsv(file.getInputStream());
            } else if (name.endsWith(".xlsx")) {
                rows = parseXlsx(file.getInputStream());
            } else {
                throw ApiException.badRequest("Unsupported file format. Please upload .csv or .xlsx.");
            }
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            throw ApiException.badRequest("Failed to parse file: " + ex.getMessage());
        }

        if (rows.isEmpty()) {
            throw ApiException.badRequest("Uploaded file contains no data rows.");
        }

        // Validate required columns
        Set<String> headers = rows.get(0).keySet();
        for (String col : REQUIRED_COLUMNS) {
            if (!headers.contains(col)) {
                throw ApiException.badRequest("Missing required column: '" + col + "'. Expected columns: name, email, mobile, [universityRollNumber, department, semester, academicSession, collegeCode, courseSlug, password].");
            }
        }

        College actorCollege = actor.getRole() == Role.COLLEGE_COORDINATOR ? actor.getCollege() : null;
        if (actor.getRole() == Role.SUPER_ADMIN && defaultCollegeId != null) {
            actorCollege = collegeRepo.findById(defaultCollegeId).orElse(null);
        }

        int created = 0;
        int updated = 0;
        int failed = 0;
        List<Map<String, Object>> rowErrors = new ArrayList<>();

        for (int i = 0; i < rows.size(); i++) {
            int rowNum = i + 2; // header is row 1
            Map<String, String> r = rows.get(i);
            try {
                String fullName = val(r, "name");
                String email = val(r, "email").toLowerCase();
                String mobile = val(r, "mobile").replaceAll("[^0-9]", "");
                if (mobile.length() == 12 && mobile.startsWith("91")) mobile = mobile.substring(2);

                if (fullName.isBlank()) throw new IllegalArgumentException("Name is required");
                if (!email.contains("@")) throw new IllegalArgumentException("Invalid email address");
                if (mobile.length() < 10) throw new IllegalArgumentException("Mobile must have at least 10 digits");

                College targetCollege = actorCollege;
                String collegeCode = val(r, "collegecode");
                if (!collegeCode.isBlank() && actor.getRole() == Role.SUPER_ADMIN) {
                    targetCollege = collegeRepo.findByCollegeCodeIgnoreCase(collegeCode).orElse(targetCollege);
                }

                Optional<User> existing = userRepo.findByEmailIgnoreCase(email);
                boolean isNew = existing.isEmpty();
                User u = existing.orElseGet(User::new);

                if (!isNew && actor.getRole() == Role.COLLEGE_COORDINATOR && actorCollege != null) {
                    if (u.getCollege() != null && !u.getCollege().getId().equals(actorCollege.getId())) {
                        throw new IllegalArgumentException("Student belongs to another college");
                    }
                }

                if (isNew && userRepo.existsByMobile(mobile)) {
                    throw new IllegalArgumentException("Mobile number already registered to another account");
                }

                u.setName(fullName);
                u.setEmail(email);
                u.setMobile(mobile);
                u.setRole(Role.STUDENT);
                if (isNew) {
                    String rawPwd = val(r, "password");
                    if (rawPwd.isBlank()) rawPwd = "EduIntern@" + mobile.substring(Math.max(0, mobile.length() - 4));
                    u.setPasswordHash(passwordEncoder.encode(rawPwd));
                    u.setPaymentStatus(PaymentStatus.PENDING);
                }

                if (targetCollege != null) {
                    u.setCollege(targetCollege);
                    u.setCollegeName(targetCollege.getName());
                    if (targetCollege.getUniversity() != null) {
                        u.setUniversity(targetCollege.getUniversity());
                        u.setUniversityName(targetCollege.getUniversity().getName());
                    }
                }

                if (!val(r, "universityrollnumber").isBlank()) u.setUniversityRollNumber(val(r, "universityrollnumber"));
                else if (!val(r, "rollnumber").isBlank()) u.setUniversityRollNumber(val(r, "rollnumber"));

                if (!val(r, "department").isBlank()) u.setDepartment(val(r, "department"));
                if (!val(r, "semester").isBlank()) u.setSemester(val(r, "semester"));
                if (!val(r, "academicsession").isBlank()) u.setAcademicSession(val(r, "academicsession"));
                else if (u.getAcademicSession() == null) u.setAcademicSession("2026-27");

                String courseSlug = val(r, "courseslug");
                Course course = !courseSlug.isBlank() ? courseRepo.findBySlugIgnoreCase(courseSlug).orElse(null) : null;
                if (course != null) {
                    u.setEnrolledCourse(course);
                }

                u = userRepo.save(u);
                if (course != null) {
                    User savedUser = u;
                    enrollmentRepo.findByStudentIdAndCourseId(savedUser.getId(), course.getId())
                            .orElseGet(() -> {
                                Enrollment e = new Enrollment();
                                e.setStudent(savedUser);
                                e.setCourse(course);
                                e.setStatus(savedUser.getPaymentStatus() == PaymentStatus.PAID ? "ACTIVE" : "PENDING_PAYMENT");
                                e.setConsentAccepted(false);
                                return enrollmentRepo.save(e);
                            });
                }

                if (isNew) created++;
                else updated++;
            } catch (Exception ex) {
                failed++;
                Map<String, Object> err = new LinkedHashMap<>();
                err.put("row", rowNum);
                err.put("email", val(r, "email"));
                err.put("error", ex.getMessage());
                rowErrors.add(err);
            }
        }

        activityLog.log(actor, "BULK_STUDENT_UPLOAD", "User", "batch",
                "Processed " + rows.size() + " rows: " + created + " created, " + updated + " updated, " + failed + " failed");

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("totalRows", rows.size());
        summary.put("created", created);
        summary.put("updated", updated);
        summary.put("failed", failed);
        summary.put("errors", rowErrors);
        return summary;
    }

    public byte[] exportStudentsExcel(List<User> students) {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Students");
            CellStyle headerStyle = wb.createCellStyle();
            Font f = wb.createFont();
            f.setBold(true);
            f.setColor(IndexedColors.WHITE.getIndex());
            headerStyle.setFont(f);
            headerStyle.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            String[] cols = {"Name", "Email", "Mobile", "University", "College", "Roll Number",
                    "Department", "Semester", "Course", "Payment Status", "Attendance %", "Assessment Score %", "Certificate ID"};
            Row header = sheet.createRow(0);
            for (int i = 0; i < cols.length; i++) {
                Cell cell = header.createCell(i);
                cell.setCellValue(cols[i]);
                cell.setCellStyle(headerStyle);
            }

            int rowIdx = 1;
            for (User s : students) {
                Row row = sheet.createRow(rowIdx++);
                row.createCell(0).setCellValue(nullSafe(s.getName()));
                row.createCell(1).setCellValue(nullSafe(s.getEmail()));
                row.createCell(2).setCellValue(nullSafe(s.getMobile()));
                row.createCell(3).setCellValue(nullSafe(s.getUniversityName()));
                row.createCell(4).setCellValue(nullSafe(s.getCollegeName()));
                row.createCell(5).setCellValue(nullSafe(s.getUniversityRollNumber()));
                row.createCell(6).setCellValue(nullSafe(s.getDepartment()));
                row.createCell(7).setCellValue(nullSafe(s.getSemester()));
                row.createCell(8).setCellValue(s.getEnrolledCourse() != null ? s.getEnrolledCourse().getTitle() : "");
                row.createCell(9).setCellValue(s.getPaymentStatus().name());

                double att = 0;
                String score = "";
                String certId = "";
                if (s.getEnrolledCourse() != null) {
                    att = certService.calculateAttendancePercent(s.getId(), s.getEnrolledCourse().getId());
                    score = submissionRepo.findFirstByStudentIdAndCourseIdOrderBySubmittedAtDesc(s.getId(), s.getEnrolledCourse().getId())
                            .map(sub -> String.format("%.1f", sub.getScorePercent())).orElse("");
                    certId = certRepo.findByStudentIdAndCourseId(s.getId(), s.getEnrolledCourse().getId())
                            .map(Certificate::getCertificateId).orElse("");
                }
                row.createCell(10).setCellValue(att);
                row.createCell(11).setCellValue(score);
                row.createCell(12).setCellValue(certId);
            }

            for (int i = 0; i < cols.length; i++) {
                sheet.autoSizeColumn(i);
            }
            wb.write(out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new RuntimeException("Failed to generate Excel export", ex);
        }
    }

    private List<Map<String, String>> parseCsv(InputStream is) throws IOException {
        List<Map<String, String>> list = new ArrayList<>();
        try (Reader reader = new InputStreamReader(is, StandardCharsets.UTF_8);
             CSVParser parser = CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).setIgnoreEmptyLines(true).setTrim(true).build().parse(reader)) {
            for (CSVRecord rec : parser) {
                Map<String, String> row = new LinkedHashMap<>();
                for (String h : parser.getHeaderNames()) {
                    row.put(normalizeHeader(h), rec.get(h));
                }
                list.add(row);
            }
        }
        return list;
    }

    private List<Map<String, String>> parseXlsx(InputStream is) throws IOException {
        List<Map<String, String>> list = new ArrayList<>();
        DataFormatter formatter = new DataFormatter();
        try (Workbook wb = WorkbookFactory.create(is)) {
            Sheet sheet = wb.getSheetAt(0);
            Row headerRow = sheet.getRow(0);
            if (headerRow == null) return list;

            List<String> headers = new ArrayList<>();
            for (Cell cell : headerRow) {
                headers.add(normalizeHeader(formatter.formatCellValue(cell)));
            }

            for (int r = 1; r <= sheet.getLastRowNum(); r++) {
                Row row = sheet.getRow(r);
                if (row == null) continue;
                Map<String, String> map = new LinkedHashMap<>();
                boolean hasAny = false;
                for (int c = 0; c < headers.size(); c++) {
                    String value = formatter.formatCellValue(row.getCell(c)).trim();
                    if (!value.isBlank()) hasAny = true;
                    map.put(headers.get(c), value);
                }
                if (hasAny) list.add(map);
            }
        }
        return list;
    }

    private String normalizeHeader(String h) {
        return h == null ? "" : h.trim().toLowerCase().replaceAll("[\\s_-]+", "");
    }

    private String val(Map<String, String> r, String key) {
        String v = r.get(key);
        return v == null ? "" : v.trim();
    }

    private String nullSafe(String s) {
        return s == null ? "" : s;
    }
}
