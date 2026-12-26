package in.eduintern.controller;

import in.eduintern.exception.ApiException;
import in.eduintern.model.*;
import in.eduintern.repository.*;
import in.eduintern.security.CurrentUserService;
import in.eduintern.service.CertificateService;
import in.eduintern.service.DtoMapper;
import in.eduintern.service.PdfService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api")
public class DocumentCertificateController {

    private final CertificateRepository certRepo;
    private final CourseRepository courseRepo;
    private final UserRepository userRepo;
    private final AssignmentSubmissionRepository assignmentSubRepo;
    private final AssessmentSubmissionRepository assessmentSubRepo;
    private final CertificateService certService;
    private final CurrentUserService currentUserService;
    private final PdfService pdfService;
    private final DtoMapper mapper;

    public DocumentCertificateController(
            CertificateRepository certRepo,
            CourseRepository courseRepo,
            UserRepository userRepo,
            AssignmentSubmissionRepository assignmentSubRepo,
            AssessmentSubmissionRepository assessmentSubRepo,
            CertificateService certService,
            CurrentUserService currentUserService,
            PdfService pdfService,
            DtoMapper mapper) {
        this.certRepo = certRepo;
        this.courseRepo = courseRepo;
        this.userRepo = userRepo;
        this.assignmentSubRepo = assignmentSubRepo;
        this.assessmentSubRepo = assessmentSubRepo;
        this.certService = certService;
        this.currentUserService = currentUserService;
        this.pdfService = pdfService;
        this.mapper = mapper;
    }

    @GetMapping("/certificates/verify/{certificateId}")
    public ResponseEntity<Map<String, Object>> verifyPublic(@PathVariable String certificateId) {
        Optional<Certificate> opt = certRepo.findByCertificateIdIgnoreCase(certificateId.trim());
        if (opt.isEmpty()) {
            return ResponseEntity.status(404).body(Map.of(
                    "valid", false,
                    "certificateId", certificateId,
                    "message", "No certificate record found matching this ID."
            ));
        }
        Certificate cert = opt.get();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("valid", cert.getStatus() == CertificateStatus.ISSUED);
        body.put("certificate", mapper.toCertificateMap(cert));
        body.put("message", cert.getStatus() == CertificateStatus.ISSUED
                ? "Verified authentic EduIntern training completion certificate."
                : "This certificate has been revoked.");
        return ResponseEntity.ok(body);
    }

    @GetMapping("/certificates/{courseId}/eligibility")
    public Map<String, Object> eligibility(@PathVariable Long courseId, @RequestParam(required = false) Long studentId) {
        User actor = currentUserService.getCurrentUser();
        User target = studentId != null
                ? userRepo.findById(studentId).orElseThrow(() -> ApiException.notFound("Student not found."))
                : actor;
        currentUserService.assertCanAccessStudent(actor, target);
        Course course = courseRepo.findById(courseId).orElseThrow(() -> ApiException.notFound("Course not found."));
        Map<String, Object> eval = new LinkedHashMap<>(certService.evaluateEligibility(target, course));
        certRepo.findByStudentIdAndCourseId(target.getId(), course.getId())
                .ifPresent(c -> eval.put("certificate", mapper.toCertificateMap(c)));
        return eval;
    }

    @GetMapping("/certificates/{courseId}/download")
    public ResponseEntity<byte[]> downloadCertificate(@PathVariable Long courseId, @RequestParam(required = false) Long studentId) {
        User actor = currentUserService.getCurrentUser();
        User target = studentId != null
                ? userRepo.findById(studentId).orElseThrow(() -> ApiException.notFound("Student not found."))
                : actor;
        currentUserService.assertCanAccessStudent(actor, target);
        Course course = courseRepo.findById(courseId).orElseThrow(() -> ApiException.notFound("Course not found."));

        Certificate cert = certService.getOrIssueCertificateForDownload(target, course);
        byte[] pdf = pdfService.generateCertificatePdf(cert);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"certificate-" + cert.getCertificateId() + ".pdf\"")
                .body(pdf);
    }

    @GetMapping("/documents/{courseId}/marksheet")
    public ResponseEntity<byte[]> downloadMarksheet(@PathVariable Long courseId, @RequestParam(required = false) Long studentId) {
        User actor = currentUserService.getCurrentUser();
        User target = studentId != null
                ? userRepo.findById(studentId).orElseThrow(() -> ApiException.notFound("Student not found."))
                : actor;
        currentUserService.assertCanAccessStudent(actor, target);
        Course course = courseRepo.findById(courseId).orElseThrow(() -> ApiException.notFound("Course not found."));

        double att = certService.calculateAttendancePercent(target.getId(), course.getId());
        List<AssignmentSubmission> asgns = assignmentSubRepo.findByStudentIdAndAssignmentCourseId(target.getId(), course.getId());
        AssessmentSubmission assess = assessmentSubRepo.findFirstByStudentIdAndCourseIdOrderBySubmittedAtDesc(target.getId(), course.getId()).orElse(null);
        Certificate cert = certRepo.findByStudentIdAndCourseId(target.getId(), course.getId()).orElse(null);

        byte[] pdf = pdfService.generateMarksheetPdf(target, course, att, asgns, assess, cert);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"marksheet-" + course.getSlug() + ".pdf\"")
                .body(pdf);
    }

    @GetMapping("/documents/{courseId}/{kind}")
    public ResponseEntity<byte[]> downloadLetter(@PathVariable Long courseId, @PathVariable String kind) {
        User student = currentUserService.getCurrentUser();
        Course course = courseRepo.findById(courseId).orElseThrow(() -> ApiException.notFound("Course not found."));
        String normalized = switch (kind.toLowerCase()) {
            case "consent-letter", "consent" -> "consent";
            case "acceptance-letter", "acceptance" -> "acceptance";
            case "report-guide", "report" -> "report";
            default -> throw ApiException.badRequest("Unknown document type.");
        };

        if ("acceptance".equals(normalized) && student.getRole() == Role.STUDENT && student.getPaymentStatus() != PaymentStatus.PAID) {
            throw ApiException.forbidden("Complete payment to download your internship acceptance letter.");
        }

        byte[] pdf = pdfService.generateLetterPdf(normalized, student, course);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + normalized + "-" + course.getSlug() + ".pdf\"")
                .body(pdf);
    }
}
