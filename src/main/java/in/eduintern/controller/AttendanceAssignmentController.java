package in.eduintern.controller;

import in.eduintern.exception.ApiException;
import in.eduintern.model.*;
import in.eduintern.repository.*;
import in.eduintern.security.CurrentUserService;
import in.eduintern.service.CertificateService;
import in.eduintern.service.FileStorageService;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

@RestController
@RequestMapping("/api")
public class AttendanceAssignmentController {

    private final AttendanceRepository attendanceRepo;
    private final AssignmentRepository assignmentRepo;
    private final AssignmentSubmissionRepository assignmentSubRepo;
    private final CourseRepository courseRepo;
    private final UserRepository userRepo;
    private final CertificateService certService;
    private final CurrentUserService currentUserService;
    private final FileStorageService storageService;

    public AttendanceAssignmentController(
            AttendanceRepository attendanceRepo,
            AssignmentRepository assignmentRepo,
            AssignmentSubmissionRepository assignmentSubRepo,
            CourseRepository courseRepo,
            UserRepository userRepo,
            CertificateService certService,
            CurrentUserService currentUserService,
            FileStorageService storageService) {
        this.attendanceRepo = attendanceRepo;
        this.assignmentRepo = assignmentRepo;
        this.assignmentSubRepo = assignmentSubRepo;
        this.courseRepo = courseRepo;
        this.userRepo = userRepo;
        this.certService = certService;
        this.currentUserService = currentUserService;
        this.storageService = storageService;
    }

    // ---- ATTENDANCE ----
    @GetMapping("/attendance/student/{studentId}")
    public Map<String, Object> studentAttendance(@PathVariable Long studentId, @RequestParam(required = false) Long courseId) {
        User actor = currentUserService.getCurrentUser();
        User student = userRepo.findById(studentId).orElseThrow(() -> ApiException.notFound("Student not found."));
        currentUserService.assertCanAccessStudent(actor, student);

        List<Attendance> records = courseId != null
                ? attendanceRepo.findByStudentIdAndCourseIdOrderBySessionDateDesc(studentId, courseId)
                : attendanceRepo.findByStudentIdOrderBySessionDateDesc(studentId);

        Long effectiveCourseId = courseId != null ? courseId
                : (student.getEnrolledCourse() != null ? student.getEnrolledCourse().getId() : null);
        double pct = effectiveCourseId != null ? certService.calculateAttendancePercent(studentId, effectiveCourseId) : 0.0;

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("attendancePercent", pct);
        res.put("totalRecords", records.size());
        res.put("records", records.stream().map(this::toAttendanceMap).toList());
        return res;
    }

    @PostMapping("/attendance/mark")
    public Map<String, Object> markAttendance(@RequestBody Map<String, Object> body) {
        User actor = currentUserService.getCurrentUser();
        Long courseId = Long.parseLong(String.valueOf(body.get("courseId")));
        Course course = courseRepo.findById(courseId).orElseThrow(() -> ApiException.notFound("Course not found."));

        Long studentId = body.get("studentId") != null
                ? Long.parseLong(String.valueOf(body.get("studentId")))
                : actor.getId();
        User student = userRepo.findById(studentId).orElseThrow(() -> ApiException.notFound("Student not found."));
        currentUserService.assertCanAccessStudent(actor, student);

        String classId = String.valueOf(body.getOrDefault("classId", "session-" + LocalDate.now()));
        String sessionTitle = String.valueOf(body.getOrDefault("sessionTitle", "Live Internship Session"));
        LocalDate sessionDate = body.get("sessionDate") != null && !String.valueOf(body.get("sessionDate")).isBlank()
                ? LocalDate.parse(String.valueOf(body.get("sessionDate")))
                : LocalDate.now();
        AttendanceStatus status = AttendanceStatus.valueOf(String.valueOf(body.getOrDefault("attendanceStatus", "PRESENT")).toUpperCase());
        int minutes = Integer.parseInt(String.valueOf(body.getOrDefault("attendedMinutes", 60)));

        Attendance att = attendanceRepo.findByStudentIdAndCourseIdAndClassId(student.getId(), course.getId(), classId)
                .orElseGet(Attendance::new);
        att.setStudent(student);
        att.setCourse(course);
        att.setClassId(classId);
        att.setSessionTitle(sessionTitle);
        att.setSessionDate(sessionDate);
        att.setAttendanceStatus(status);
        att.setAttendedMinutes(minutes);
        att.setMarkedBy(actor);
        att.setMarkedAt(Instant.now());
        att = attendanceRepo.save(att);

        certService.issueIfEligible(student, course);
        double pct = certService.calculateAttendancePercent(student.getId(), course.getId());
        return Map.of("record", toAttendanceMap(att), "attendancePercent", pct);
    }

    @GetMapping("/attendance/course/{courseId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_COORDINATOR')")
    public List<Map<String, Object>> courseAttendance(@PathVariable Long courseId) {
        User actor = currentUserService.getCurrentUser();
        List<Attendance> list = attendanceRepo.findByCourseIdOrderBySessionDateDesc(courseId);
        if (actor.getRole() == Role.COLLEGE_COORDINATOR && actor.getCollege() != null) {
            Long cid = actor.getCollege().getId();
            list = list.stream().filter(a -> a.getStudent().getCollege() != null && cid.equals(a.getStudent().getCollege().getId())).toList();
        }
        return list.stream().map(this::toAttendanceMap).toList();
    }

    // ---- ASSIGNMENTS ----
    @GetMapping("/assignments/{courseId}")
    public List<Map<String, Object>> courseAssignments(@PathVariable Long courseId) {
        User actor = currentUserService.getCurrentUser();
        List<Assignment> assignments = assignmentRepo.findByCourseIdOrderByDueDateAscIdAsc(courseId);
        return assignments.stream().map(a -> {
            Map<String, Object> m = toAssignmentMap(a);
            if (actor.getRole() == Role.STUDENT) {
                assignmentSubRepo.findByStudentIdAndAssignmentId(actor.getId(), a.getId())
                        .ifPresent(sub -> m.put("mySubmission", toAssignmentSubMap(sub)));
            }
            return m;
        }).toList();
    }

    @PostMapping("/assignments/{courseId}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<Map<String, Object>> createAssignment(@PathVariable Long courseId, @RequestBody Map<String, Object> body) {
        Course c = courseRepo.findById(courseId).orElseThrow(() -> ApiException.notFound("Course not found."));
        Assignment a = new Assignment();
        a.setCourse(c);
        a.setTitle(String.valueOf(body.get("title")));
        if (body.get("titleHi") != null) a.setTitleHi(String.valueOf(body.get("titleHi")));
        a.setDescription(String.valueOf(body.get("description")));
        a.setDueDate(LocalDate.parse(String.valueOf(body.getOrDefault("dueDate", LocalDate.now().plusDays(14).toString()))));
        a.setMaxMarks(Integer.parseInt(String.valueOf(body.getOrDefault("maxMarks", 100))));
        a = assignmentRepo.save(a);
        return ResponseEntity.status(HttpStatus.CREATED).body(toAssignmentMap(a));
    }

    @PostMapping(value = "/assignments/submit", consumes = {MediaType.MULTIPART_FORM_DATA_VALUE})
    @PreAuthorize("hasRole('STUDENT')")
    public Map<String, Object> submitAssignment(
            @RequestParam("assignmentId") Long assignmentId,
            @RequestParam(value = "submissionText", required = false) String submissionText,
            @RequestParam(value = "file", required = false) MultipartFile file) {
        User student = currentUserService.getCurrentUser();
        Assignment assignment = assignmentRepo.findById(assignmentId)
                .orElseThrow(() -> ApiException.notFound("Assignment not found."));

        if ((submissionText == null || submissionText.isBlank()) && (file == null || file.isEmpty())) {
            throw ApiException.badRequest("Please provide submission notes or upload a file.");
        }

        AssignmentSubmission sub = assignmentSubRepo.findByStudentIdAndAssignmentId(student.getId(), assignmentId)
                .orElseGet(AssignmentSubmission::new);
        sub.setStudent(student);
        sub.setAssignment(assignment);
        sub.setSubmissionText(submissionText);
        sub.setStatus(AssignmentSubmissionStatus.SUBMITTED);
        sub.setSubmittedAt(Instant.now());

        if (file != null && !file.isEmpty()) {
            FileStorageService.StoredFile stored = storageService.store(file, "assignments");
            sub.setStoredFilePath(stored.relativePath());
            sub.setOriginalFileName(stored.originalName());
        }
        sub = assignmentSubRepo.save(sub);
        certService.issueIfEligible(student, assignment.getCourse());
        return Map.of("message", "Assignment submitted successfully.", "submission", toAssignmentSubMap(sub));
    }

    @GetMapping("/assignments/student/{studentId}")
    public List<Map<String, Object>> studentSubmissions(@PathVariable Long studentId) {
        User actor = currentUserService.getCurrentUser();
        User student = userRepo.findById(studentId).orElseThrow(() -> ApiException.notFound("Student not found."));
        currentUserService.assertCanAccessStudent(actor, student);
        return assignmentSubRepo.findByStudentIdOrderBySubmittedAtDesc(studentId).stream()
                .map(this::toAssignmentSubMap).toList();
    }

    @GetMapping("/assignments/submissions/manage")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_COORDINATOR')")
    public List<Map<String, Object>> manageSubmissions(@RequestParam(required = false) Long courseId) {
        User actor = currentUserService.getCurrentUser();
        List<AssignmentSubmission> list;
        if (actor.getRole() == Role.COLLEGE_COORDINATOR && actor.getCollege() != null) {
            list = assignmentSubRepo.findByStudentCollegeIdOrderBySubmittedAtDesc(actor.getCollege().getId());
        } else if (courseId != null) {
            list = assignmentSubRepo.findByAssignmentCourseIdOrderBySubmittedAtDesc(courseId);
        } else {
            list = assignmentSubRepo.findAll();
        }
        return list.stream().map(this::toAssignmentSubMap).toList();
    }

    @PutMapping("/assignments/submissions/{submissionId}/grade")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_COORDINATOR')")
    public Map<String, Object> gradeSubmission(@PathVariable Long submissionId, @RequestBody Map<String, Object> body) {
        User actor = currentUserService.getCurrentUser();
        AssignmentSubmission sub = assignmentSubRepo.findById(submissionId)
                .orElseThrow(() -> ApiException.notFound("Submission not found."));
        currentUserService.assertCanAccessStudent(actor, sub.getStudent());

        int marks = Integer.parseInt(String.valueOf(body.getOrDefault("marks", 0)));
        if (marks < 0 || marks > sub.getAssignment().getMaxMarks()) {
            throw ApiException.badRequest("Marks must be between 0 and " + sub.getAssignment().getMaxMarks());
        }
        sub.setMarks(marks);
        sub.setFeedback(body.get("feedback") != null ? String.valueOf(body.get("feedback")) : "");
        sub.setStatus(AssignmentSubmissionStatus.GRADED);
        sub.setGradedAt(Instant.now());
        sub = assignmentSubRepo.save(sub);
        return toAssignmentSubMap(sub);
    }

    @GetMapping("/assignments/submissions/{submissionId}/file")
    public ResponseEntity<Resource> downloadSubmissionFile(@PathVariable Long submissionId) {
        User actor = currentUserService.getCurrentUser();
        AssignmentSubmission sub = assignmentSubRepo.findById(submissionId)
                .orElseThrow(() -> ApiException.notFound("Submission not found."));
        currentUserService.assertCanAccessStudent(actor, sub.getStudent());
        Resource res = storageService.loadAsResource(sub.getStoredFilePath());
        String filename = sub.getOriginalFileName() != null ? sub.getOriginalFileName() : "submission";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename.replace("\"", "") + "\"")
                .body(res);
    }

    private Map<String, Object> toAttendanceMap(Attendance a) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", a.getId());
        m.put("studentId", a.getStudent().getId());
        m.put("studentName", a.getStudent().getName());
        m.put("courseId", a.getCourse().getId());
        m.put("classId", a.getClassId());
        m.put("sessionTitle", a.getSessionTitle());
        m.put("sessionDate", a.getSessionDate());
        m.put("attendanceStatus", a.getAttendanceStatus().name());
        m.put("attendedMinutes", a.getAttendedMinutes());
        m.put("markedAt", a.getMarkedAt());
        return m;
    }

    private Map<String, Object> toAssignmentMap(Assignment a) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", a.getId());
        m.put("courseId", a.getCourse().getId());
        m.put("title", a.getTitle());
        m.put("titleHi", a.getTitleHi());
        m.put("description", a.getDescription());
        m.put("dueDate", a.getDueDate());
        m.put("maxMarks", a.getMaxMarks());
        m.put("attachmentName", a.getAttachmentName());
        return m;
    }

    private Map<String, Object> toAssignmentSubMap(AssignmentSubmission s) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", s.getId());
        m.put("studentId", s.getStudent().getId());
        m.put("studentName", s.getStudent().getName());
        m.put("assignmentId", s.getAssignment().getId());
        m.put("assignmentTitle", s.getAssignment().getTitle());
        m.put("maxMarks", s.getAssignment().getMaxMarks());
        m.put("submissionText", s.getSubmissionText());
        m.put("hasFile", s.getStoredFilePath() != null && !s.getStoredFilePath().isBlank());
        m.put("originalFileName", s.getOriginalFileName());
        m.put("status", s.getStatus().name());
        m.put("marks", s.getMarks());
        m.put("feedback", s.getFeedback());
        m.put("submittedAt", s.getSubmittedAt());
        m.put("gradedAt", s.getGradedAt());
        return m;
    }
}
