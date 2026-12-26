package in.eduintern.controller;

import in.eduintern.exception.ApiException;
import in.eduintern.model.*;
import in.eduintern.repository.*;
import in.eduintern.security.CurrentUserService;
import in.eduintern.service.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.*;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_COORDINATOR')")
public class AdminController {

    private final UniversityRepository universityRepo;
    private final CollegeRepository collegeRepo;
    private final UserRepository userRepo;
    private final CourseRepository courseRepo;
    private final EnrollmentRepository enrollmentRepo;
    private final PaymentRepository paymentRepo;
    private final CertificateRepository certRepo;
    private final AttendanceRepository attendanceRepo;
    private final AssessmentSubmissionRepository submissionRepo;
    private final AssignmentSubmissionRepository assignmentSubRepo;
    private final ActivityLogRepository activityRepo;
    private final CertificateService certService;
    private final BulkUploadExportService bulkService;
    private final CurrentUserService currentUserService;
    private final PasswordEncoder passwordEncoder;
    private final ActivityLogService activityLog;
    private final DtoMapper mapper;

    public AdminController(
            UniversityRepository universityRepo,
            CollegeRepository collegeRepo,
            UserRepository userRepo,
            CourseRepository courseRepo,
            EnrollmentRepository enrollmentRepo,
            PaymentRepository paymentRepo,
            CertificateRepository certRepo,
            AttendanceRepository attendanceRepo,
            AssessmentSubmissionRepository submissionRepo,
            AssignmentSubmissionRepository assignmentSubRepo,
            ActivityLogRepository activityRepo,
            CertificateService certService,
            BulkUploadExportService bulkService,
            CurrentUserService currentUserService,
            PasswordEncoder passwordEncoder,
            ActivityLogService activityLog,
            DtoMapper mapper) {
        this.universityRepo = universityRepo;
        this.collegeRepo = collegeRepo;
        this.userRepo = userRepo;
        this.courseRepo = courseRepo;
        this.enrollmentRepo = enrollmentRepo;
        this.paymentRepo = paymentRepo;
        this.certRepo = certRepo;
        this.attendanceRepo = attendanceRepo;
        this.submissionRepo = submissionRepo;
        this.assignmentSubRepo = assignmentSubRepo;
        this.activityRepo = activityRepo;
        this.certService = certService;
        this.bulkService = bulkService;
        this.currentUserService = currentUserService;
        this.passwordEncoder = passwordEncoder;
        this.activityLog = activityLog;
        this.mapper = mapper;
    }

    @GetMapping("/dashboard")
    public Map<String, Object> dashboard() {
        User actor = currentUserService.getCurrentUser();
        boolean isCoord = actor.getRole() == Role.COLLEGE_COORDINATOR;
        Long collegeId = isCoord && actor.getCollege() != null ? actor.getCollege().getId() : null;

        Map<String, Object> stats = new LinkedHashMap<>();
        if (isCoord) {
            long totalStudents = collegeId != null ? userRepo.countByRoleAndCollegeId(Role.STUDENT, collegeId) : 0;
            long paidStudents = collegeId != null ? userRepo.countByRoleAndCollegeIdAndPaymentStatus(Role.STUDENT, collegeId, PaymentStatus.PAID) : 0;
            long certs = collegeId != null ? certRepo.countByStudentCollegeIdAndStatus(collegeId, CertificateStatus.ISSUED) : 0;
            BigDecimal revenue = collegeId != null ? paymentRepo.sumAmountByStatusAndCollegeId(PaymentStatus.PAID, collegeId) : BigDecimal.ZERO;
            long totalAtt = collegeId != null ? attendanceRepo.countByStudentCollegeId(collegeId) : 0;
            long presentAtt = collegeId != null ? attendanceRepo.countByStudentCollegeIdAndAttendanceStatusIn(collegeId, List.of(AttendanceStatus.PRESENT, AttendanceStatus.LATE)) : 0;
            long passedAss = collegeId != null ? submissionRepo.countByStudentCollegeIdAndPassedTrue(collegeId) : 0;

            stats.put("scope", "COLLEGE");
            stats.put("collegeName", actor.getCollegeName());
            stats.put("totalStudents", totalStudents);
            stats.put("paidStudents", paidStudents);
            stats.put("pendingStudents", Math.max(0, totalStudents - paidStudents));
            stats.put("activeStudents", paidStudents);
            stats.put("totalRevenue", revenue);
            stats.put("certificatesIssued", certs);
            stats.put("assessmentsPassed", passedAss);
            stats.put("averageAttendancePercent", totalAtt > 0 ? Math.round((presentAtt * 1000.0) / totalAtt) / 10.0 : 0.0);
        } else {
            long totalStudents = userRepo.countByRole(Role.STUDENT);
            long paidStudents = userRepo.countByRoleAndPaymentStatus(Role.STUDENT, PaymentStatus.PAID);
            long totalCerts = certRepo.countByStatus(CertificateStatus.ISSUED);
            BigDecimal revenue = paymentRepo.sumAmountByStatus(PaymentStatus.PAID);

            stats.put("scope", "SYSTEM");
            stats.put("totalUniversities", universityRepo.countByActiveTrue());
            stats.put("totalColleges", collegeRepo.countByActiveTrue());
            stats.put("totalCoordinators", userRepo.countByRole(Role.COLLEGE_COORDINATOR));
            stats.put("totalStudents", totalStudents);
            stats.put("paidStudents", paidStudents);
            stats.put("totalEnrollments", enrollmentRepo.count());
            stats.put("totalCourses", courseRepo.count());
            stats.put("totalRevenue", revenue);
            stats.put("certificatesIssued", totalCerts);
            stats.put("assessmentsPassed", submissionRepo.countByPassedTrue());
        }

        // Course performance breakdown
        List<Map<String, Object>> coursePerf = courseRepo.findAll().stream().map(c -> {
            Map<String, Object> cp = new LinkedHashMap<>();
            cp.put("courseId", c.getId());
            cp.put("title", c.getTitle());
            cp.put("category", c.getCategory());
            cp.put("enrollments", enrollmentRepo.countByCourseId(c.getId()));
            cp.put("passedAssessments", submissionRepo.countByCourseIdAndPassedTrue(c.getId()));
            cp.put("certificates", certRepo.countByCourseIdAndStatus(c.getId(), CertificateStatus.ISSUED));
            cp.put("revenue", paymentRepo.sumPaidByCourseId(c.getId()));
            return cp;
        }).toList();

        stats.put("coursePerformance", coursePerf);
        stats.put("recentActivities", activityRepo.findTop30ByOrderByCreatedAtDesc().stream().limit(12).toList());
        return stats;
    }

    @GetMapping("/students")
    public Map<String, Object> students(
            @RequestParam(required = false) Long collegeId,
            @RequestParam(required = false) Long courseId,
            @RequestParam(required = false) String paymentStatus,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        User actor = currentUserService.getCurrentUser();
        Long scopedCollegeId = actor.getRole() == Role.COLLEGE_COORDINATOR
                ? (actor.getCollege() != null ? actor.getCollege().getId() : -1L)
                : collegeId;

        PaymentStatus ps = null;
        if (paymentStatus != null && !paymentStatus.isBlank() && !"ALL".equalsIgnoreCase(paymentStatus)) {
            ps = PaymentStatus.valueOf(paymentStatus.toUpperCase());
        }

        Page<User> result = userRepo.searchStudents(Role.STUDENT, scopedCollegeId, courseId, ps, search,
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), Sort.by(Sort.Direction.DESC, "createdAt")));

        List<Map<String, Object>> items = result.getContent().stream().map(u -> {
            Map<String, Object> m = mapper.toUserMap(u);
            if (u.getEnrolledCourse() != null) {
                Long cid = u.getEnrolledCourse().getId();
                m.put("attendancePercent", certService.calculateAttendancePercent(u.getId(), cid));
                m.put("assessmentScore", submissionRepo.findFirstByStudentIdAndCourseIdOrderBySubmittedAtDesc(u.getId(), cid)
                        .map(AssessmentSubmission::getScorePercent).orElse(null));
                m.put("assessmentPassed", submissionRepo.findFirstByStudentIdAndCourseIdOrderBySubmittedAtDesc(u.getId(), cid)
                        .map(AssessmentSubmission::isPassed).orElse(false));
                m.put("certificateId", certRepo.findByStudentIdAndCourseId(u.getId(), cid)
                        .map(Certificate::getCertificateId).orElse(null));
            }
            return m;
        }).toList();

        return Map.of("items", items, "total", result.getTotalElements(), "page", result.getNumber(), "totalPages", result.getTotalPages());
    }

    @GetMapping("/students/{id}")
    public Map<String, Object> studentProfile(@PathVariable Long id) {
        User actor = currentUserService.getCurrentUser();
        User student = userRepo.findById(id).orElseThrow(() -> ApiException.notFound("Student not found."));
        currentUserService.assertCanAccessStudent(actor, student);

        Map<String, Object> profile = new LinkedHashMap<>();
        profile.put("student", mapper.toUserMap(student));
        profile.put("payments", paymentRepo.findByStudentIdOrderByCreatedAtDesc(id).stream().map(mapper::toPaymentMap).toList());
        profile.put("certificates", certRepo.findByStudentIdOrderByIssueDateDesc(id).stream().map(mapper::toCertificateMap).toList());
        profile.put("assignments", assignmentSubRepo.findByStudentIdOrderBySubmittedAtDesc(id).stream().map(s -> Map.of(
                "id", s.getId(), "title", s.getAssignment().getTitle(), "status", s.getStatus().name(),
                "marks", s.getMarks() != null ? s.getMarks() : "", "submittedAt", s.getSubmittedAt()
        )).toList());
        if (student.getEnrolledCourse() != null) {
            profile.put("eligibility", certService.evaluateEligibility(student, student.getEnrolledCourse()));
        }
        return profile;
    }

    @PostMapping(value = "/bulk-upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, Object> bulkUpload(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "collegeId", required = false) Long collegeId) {
        User actor = currentUserService.getCurrentUser();
        return bulkService.processBulkUpload(file, actor, collegeId);
    }

    @GetMapping("/students/export")
    public ResponseEntity<byte[]> exportStudents(
            @RequestParam(required = false) Long collegeId,
            @RequestParam(required = false) Long courseId,
            @RequestParam(required = false) String paymentStatus) {
        User actor = currentUserService.getCurrentUser();
        Long scopedCollegeId = actor.getRole() == Role.COLLEGE_COORDINATOR
                ? (actor.getCollege() != null ? actor.getCollege().getId() : -1L)
                : collegeId;
        PaymentStatus ps = (paymentStatus != null && !paymentStatus.isBlank() && !"ALL".equalsIgnoreCase(paymentStatus))
                ? PaymentStatus.valueOf(paymentStatus.toUpperCase()) : null;

        List<User> students = userRepo.findStudentsForExport(Role.STUDENT, scopedCollegeId, courseId, ps);
        byte[] xlsx = bulkService.exportStudentsExcel(students);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"eduintern-students.xlsx\"")
                .body(xlsx);
    }

    @GetMapping("/reports")
    public Map<String, Object> reports() {
        return dashboard();
    }

    @GetMapping("/payments")
    public List<Map<String, Object>> payments() {
        User actor = currentUserService.getCurrentUser();
        List<Payment> list = actor.getRole() == Role.COLLEGE_COORDINATOR && actor.getCollege() != null
                ? paymentRepo.findByStudentCollegeIdOrderByCreatedAtDesc(actor.getCollege().getId())
                : paymentRepo.findAllByOrderByCreatedAtDesc();
        return list.stream().map(mapper::toPaymentMap).toList();
    }

    @GetMapping("/certificates")
    public List<Map<String, Object>> certificates() {
        User actor = currentUserService.getCurrentUser();
        List<Certificate> list = actor.getRole() == Role.COLLEGE_COORDINATOR && actor.getCollege() != null
                ? certRepo.findByStudentCollegeIdOrderByIssueDateDesc(actor.getCollege().getId())
                : certRepo.findAllByOrderByIssueDateDescCreatedAtDesc();
        return list.stream().map(mapper::toCertificateMap).toList();
    }

    @PutMapping("/certificates/{id}/revoke")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public Map<String, Object> revokeCert(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body) {
        User admin = currentUserService.getCurrentUser();
        String reason = body != null ? body.get("reason") : "Revoked by administrator";
        return mapper.toCertificateMap(certService.revokeCertificate(id, reason, admin));
    }

    @GetMapping("/coordinators")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public List<Map<String, Object>> listCoordinators() {
        return userRepo.findByRoleOrderByCreatedAtDesc(Role.COLLEGE_COORDINATOR).stream()
                .map(mapper::toUserMap).toList();
    }

    @PostMapping("/coordinators")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<Map<String, Object>> createCoordinator(@RequestBody Map<String, Object> body) {
        String name = String.valueOf(body.getOrDefault("name", "")).trim();
        String email = String.valueOf(body.getOrDefault("email", "")).trim().toLowerCase();
        String mobile = String.valueOf(body.getOrDefault("mobile", "")).replaceAll("[^0-9]", "");
        String password = String.valueOf(body.getOrDefault("password", "Coord@1234"));
        Long collegeId = body.get("collegeId") != null ? Long.parseLong(String.valueOf(body.get("collegeId"))) : null;

        if (name.isBlank() || email.isBlank() || mobile.length() < 10 || collegeId == null) {
            throw ApiException.badRequest("Name, email, mobile, and collegeId are required.");
        }
        if (userRepo.existsByEmailIgnoreCase(email) || userRepo.existsByMobile(mobile)) {
            throw ApiException.conflict("Email or mobile already exists.");
        }
        College college = collegeRepo.findById(collegeId).orElseThrow(() -> ApiException.badRequest("College not found."));

        User u = new User();
        u.setName(name);
        u.setEmail(email);
        u.setMobile(mobile);
        u.setPasswordHash(passwordEncoder.encode(password));
        u.setRole(Role.COLLEGE_COORDINATOR);
        u.setCollege(college);
        u.setCollegeName(college.getName());
        u.setUniversity(college.getUniversity());
        u.setUniversityName(college.getUniversity().getName());
        u.setDepartment(String.valueOf(body.getOrDefault("department", "")));
        u.setPaymentStatus(PaymentStatus.PAID);
        u.setActive(true);
        u = userRepo.save(u);
        activityLog.log(currentUserService.getCurrentUser(), "COORDINATOR_CREATED", "User", String.valueOf(u.getId()), u.getEmail());
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toUserMap(u));
    }

    @GetMapping("/activities")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public List<ActivityLog> activities() {
        return activityRepo.findTop30ByOrderByCreatedAtDesc();
    }
}
