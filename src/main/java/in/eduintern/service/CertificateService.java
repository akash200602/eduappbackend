package in.eduintern.service;

import in.eduintern.exception.ApiException;
import in.eduintern.model.*;
import in.eduintern.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

@Service
public class CertificateService {

    private final CertificateRepository certRepo;
    private final PaymentRepository paymentRepo;
    private final AttendanceRepository attendanceRepo;
    private final LearningMaterialRepository materialRepo;
    private final AssignmentRepository assignmentRepo;
    private final AssignmentSubmissionRepository assignmentSubRepo;
    private final AssessmentSubmissionRepository assessmentSubRepo;
    private final EnrollmentRepository enrollmentRepo;
    private final ActivityLogService activityLog;
    private final String baseUrl;

    public CertificateService(
            CertificateRepository certRepo,
            PaymentRepository paymentRepo,
            AttendanceRepository attendanceRepo,
            LearningMaterialRepository materialRepo,
            AssignmentRepository assignmentRepo,
            AssignmentSubmissionRepository assignmentSubRepo,
            AssessmentSubmissionRepository assessmentSubRepo,
            EnrollmentRepository enrollmentRepo,
            ActivityLogService activityLog,
            @Value("${app.base-url:http://localhost:4200}") String baseUrl) {
        this.certRepo = certRepo;
        this.paymentRepo = paymentRepo;
        this.attendanceRepo = attendanceRepo;
        this.materialRepo = materialRepo;
        this.assignmentRepo = assignmentRepo;
        this.assignmentSubRepo = assignmentSubRepo;
        this.assessmentSubRepo = assessmentSubRepo;
        this.enrollmentRepo = enrollmentRepo;
        this.activityLog = activityLog;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    }

    public double calculateAttendancePercent(Long studentId, Long courseId) {
        long totalLiveClasses = materialRepo.countByCourseIdAndTypeIn(courseId, List.of(MaterialType.LIVE_CLASS, MaterialType.RECORDING));
        List<Attendance> records = attendanceRepo.findByStudentIdAndCourseIdOrderBySessionDateDesc(studentId, courseId);
        long present = records.stream()
                .filter(a -> a.getAttendanceStatus() == AttendanceStatus.PRESENT || a.getAttendanceStatus() == AttendanceStatus.LATE)
                .count();
        long denominator = Math.max(totalLiveClasses, records.size());
        if (denominator == 0) {
            return 0.0;
        }
        return Math.min(100.0, Math.round((present * 1000.0) / denominator) / 10.0);
    }

    public Map<String, Object> evaluateEligibility(User student, Course course) {
        boolean paid = paymentRepo.findTopByStudentIdAndCourseIdAndStatusOrderByPaidAtDesc(
                student.getId(), course.getId(), PaymentStatus.PAID).isPresent()
                || (student.getEnrolledCourse() != null
                && student.getEnrolledCourse().getId().equals(course.getId())
                && student.getPaymentStatus() == PaymentStatus.PAID);

        double attendancePercent = calculateAttendancePercent(student.getId(), course.getId());
        boolean attendanceMet = attendancePercent >= course.getMinAttendancePercent();

        long requiredAssignments = assignmentRepo.countByCourseId(course.getId());
        long submittedAssignments = assignmentSubRepo.countByStudentIdAndAssignmentCourseId(student.getId(), course.getId());
        boolean assignmentMet = !course.isRequiresAssignment() || requiredAssignments == 0 || submittedAssignments > 0;

        Optional<AssessmentSubmission> assessmentSub = assessmentSubRepo.findFirstByStudentIdAndCourseIdOrderBySubmittedAtDesc(
                student.getId(), course.getId());
        boolean assessmentMet = !course.isRequiresAssessment() || (assessmentSub.isPresent() && assessmentSub.get().isPassed());

        List<String> missing = new ArrayList<>();
        if (!paid) missing.add("Complete program fee payment");
        if (!attendanceMet) missing.add("Achieve at least " + course.getMinAttendancePercent() + "% attendance (current: " + attendancePercent + "%)");
        if (!assignmentMet) missing.add("Submit at least one required internship assignment");
        if (!assessmentMet) missing.add("Pass the final MCQ assessment (>=" + course.getPassingPercentage() + "%)");

        Map<String, Object> map = new LinkedHashMap<>();
        map.put("eligible", missing.isEmpty());
        map.put("paid", paid);
        map.put("attendancePercent", attendancePercent);
        map.put("attendanceRequired", course.getMinAttendancePercent());
        map.put("attendanceMet", attendanceMet);
        map.put("assignmentSubmittedCount", submittedAssignments);
        map.put("assignmentTotalCount", requiredAssignments);
        map.put("assignmentMet", assignmentMet);
        map.put("assessmentMet", assessmentMet);
        map.put("assessmentScore", assessmentSub.map(AssessmentSubmission::getScorePercent).orElse(null));
        map.put("missingRequirements", missing);
        return map;
    }

    @Transactional
    public Certificate issueIfEligible(User student, Course course) {
        Optional<Certificate> existing = certRepo.findByStudentIdAndCourseId(student.getId(), course.getId());
        if (existing.isPresent()) {
            return existing.get();
        }
        Map<String, Object> check = evaluateEligibility(student, course);
        if (!Boolean.TRUE.equals(check.get("eligible"))) {
            return null;
        }
        double score = check.get("assessmentScore") instanceof Double d ? d : 100.0;
        double attendance = (Double) check.get("attendancePercent");

        String certId = "EDU-" + LocalDate.now().getYear() + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        Certificate cert = new Certificate();
        cert.setStudent(student);
        cert.setCourse(course);
        cert.setCertificateId(certId);
        cert.setIssueDate(LocalDate.now());
        cert.setCompletionDate(LocalDate.now());
        cert.setScorePercent(score);
        cert.setAttendancePercent(attendance);
        cert.setVerificationUrl(baseUrl + "/verify/" + certId);
        cert.setStatus(CertificateStatus.ISSUED);
        cert = certRepo.save(cert);

        // Link certificate to submission & mark enrollment COMPLETED
        assessmentSubRepo.findFirstByStudentIdAndCourseIdOrderBySubmittedAtDesc(student.getId(), course.getId())
                .ifPresent(sub -> {
                    sub.setCertificateId(certId);
                    assessmentSubRepo.save(sub);
                });

        enrollmentRepo.findByStudentIdAndCourseId(student.getId(), course.getId())
                .ifPresent(e -> {
                    e.setStatus("COMPLETED");
                    e.setCompletedAt(Instant.now());
                    enrollmentRepo.save(e);
                });

        activityLog.log(student, "CERTIFICATE_ISSUED", "Certificate", certId,
                "Certificate issued to " + student.getName() + " for " + course.getTitle());

        return cert;
    }

    @Transactional
    public Certificate getOrIssueCertificateForDownload(User student, Course course) {
        Optional<Certificate> existing = certRepo.findByStudentIdAndCourseId(student.getId(), course.getId());
        if (existing.isPresent()) {
            if (existing.get().getStatus() == CertificateStatus.REVOKED) {
                throw ApiException.forbidden("This certificate has been revoked by administration.");
            }
            return existing.get();
        }
        Map<String, Object> check = evaluateEligibility(student, course);
        if (!Boolean.TRUE.equals(check.get("eligible"))) {
            @SuppressWarnings("unchecked")
            List<String> missing = (List<String>) check.get("missingRequirements");
            throw ApiException.badRequest("Certificate requirements not yet satisfied: " + String.join("; ", missing));
        }
        return issueIfEligible(student, course);
    }

    @Transactional
    public Certificate revokeCertificate(Long id, String reason, User admin) {
        Certificate cert = certRepo.findById(id)
                .orElseThrow(() -> ApiException.notFound("Certificate not found."));
        cert.setStatus(CertificateStatus.REVOKED);
        cert.setRevocationReason(reason != null && !reason.isBlank() ? reason : "Revoked by administrator");
        cert = certRepo.save(cert);
        activityLog.log(admin, "CERTIFICATE_REVOKED", "Certificate", cert.getCertificateId(), cert.getRevocationReason());
        return cert;
    }
}
