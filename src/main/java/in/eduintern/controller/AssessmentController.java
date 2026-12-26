package in.eduintern.controller;

import in.eduintern.exception.ApiException;
import in.eduintern.model.*;
import in.eduintern.repository.*;
import in.eduintern.security.CurrentUserService;
import in.eduintern.service.ActivityLogService;
import in.eduintern.service.CertificateService;
import in.eduintern.service.DtoMapper;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/assessments")
public class AssessmentController {

    private final AssessmentRepository assessmentRepo;
    private final AssessmentSubmissionRepository submissionRepo;
    private final CourseRepository courseRepo;
    private final CertificateService certService;
    private final CurrentUserService currentUserService;
    private final ActivityLogService activityLog;
    private final DtoMapper mapper;

    public AssessmentController(
            AssessmentRepository assessmentRepo,
            AssessmentSubmissionRepository submissionRepo,
            CourseRepository courseRepo,
            CertificateService certService,
            CurrentUserService currentUserService,
            ActivityLogService activityLog,
            DtoMapper mapper) {
        this.assessmentRepo = assessmentRepo;
        this.submissionRepo = submissionRepo;
        this.courseRepo = courseRepo;
        this.certService = certService;
        this.currentUserService = currentUserService;
        this.activityLog = activityLog;
        this.mapper = mapper;
    }

    @GetMapping("/{courseId}")
    public Map<String, Object> getAssessment(@PathVariable Long courseId) {
        User actor = currentUserService.getCurrentUser();
        Assessment a = assessmentRepo.findFirstByCourseIdAndActiveTrueOrderByIdDesc(courseId)
                .orElseThrow(() -> ApiException.notFound("No active assessment found for this course."));

        boolean isAdmin = actor.getRole() == Role.SUPER_ADMIN;
        Optional<AssessmentSubmission> existingSub = actor.getRole() == Role.STUDENT
                ? submissionRepo.findByStudentIdAndCourseIdAndAssessmentId(actor.getId(), courseId, a.getId())
                : Optional.empty();

        List<AssessmentQuestion> questions = new ArrayList<>(a.getQuestions());
        if (!isAdmin && a.isRandomizeQuestions() && existingSub.isEmpty()) {
            Collections.shuffle(questions, new Random(actor.getId() * 31L + a.getId()));
        }

        List<Map<String, Object>> qList = questions.stream().map(q -> {
            Map<String, Object> qm = new LinkedHashMap<>();
            qm.put("id", q.getId());
            qm.put("questionText", q.getQuestionText());
            qm.put("questionTextHi", q.getQuestionTextHi());
            qm.put("options", mapper.parseJsonList(q.getOptionsJson()));
            qm.put("marks", q.getMarks());
            // NEVER expose correctOptionIndex or explanation to students before submission!
            if (isAdmin) {
                qm.put("correctOptionIndex", q.getCorrectOptionIndex());
                qm.put("explanation", q.getExplanation());
            }
            return qm;
        }).toList();

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("id", a.getId());
        res.put("courseId", a.getCourse().getId());
        res.put("courseTitle", a.getCourse().getTitle());
        res.put("title", a.getTitle());
        res.put("titleHi", a.getTitleHi());
        res.put("description", a.getDescription());
        res.put("passingPercentage", a.getPassingPercentage());
        res.put("durationMinutes", a.getDurationMinutes());
        res.put("randomizeQuestions", a.isRandomizeQuestions());
        res.put("alreadySubmitted", existingSub.isPresent());
        res.put("questions", qList);
        return res;
    }

    @PostMapping("/{courseId}/submit")
    @PreAuthorize("hasRole('STUDENT')")
    @Transactional
    public Map<String, Object> submitAssessment(@PathVariable Long courseId, @RequestBody Map<String, Object> body) {
        User student = currentUserService.getCurrentUser();
        Course course = courseRepo.findById(courseId)
                .orElseThrow(() -> ApiException.notFound("Course not found."));
        Assessment assessment = assessmentRepo.findFirstByCourseIdAndActiveTrueOrderByIdDesc(courseId)
                .orElseThrow(() -> ApiException.notFound("Active assessment not found for this course."));

        if (student.getPaymentStatus() != PaymentStatus.PAID) {
            throw ApiException.forbidden("Complete enrollment payment before submitting the assessment.");
        }

        if (submissionRepo.findByStudentIdAndCourseIdAndAssessmentId(student.getId(), courseId, assessment.getId()).isPresent()) {
            throw ApiException.conflict("You have already submitted this assessment.");
        }

        // Expect answers as map of questionId -> selectedIndex OR list of {questionId, selectedIndex}
        Map<Long, Integer> answerMap = new HashMap<>();
        Object rawAnswers = body.get("answers");
        if (rawAnswers instanceof Map<?, ?> map) {
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                try {
                    answerMap.put(Long.parseLong(String.valueOf(entry.getKey())), Integer.parseInt(String.valueOf(entry.getValue())));
                } catch (Exception ignored) {}
            }
        } else if (rawAnswers instanceof List<?> list) {
            for (Object item : list) {
                if (item instanceof Map<?, ?> m && m.get("questionId") != null && m.get("selectedIndex") != null) {
                    try {
                        answerMap.put(Long.parseLong(String.valueOf(m.get("questionId"))), Integer.parseInt(String.valueOf(m.get("selectedIndex"))));
                    } catch (Exception ignored) {}
                }
            }
        }

        int totalMarks = 0;
        int obtainedMarks = 0;
        for (AssessmentQuestion q : assessment.getQuestions()) {
            int qMarks = q.getMarks() != null ? q.getMarks() : 1;
            totalMarks += qMarks;
            Integer chosen = answerMap.get(q.getId());
            if (chosen != null && chosen.equals(q.getCorrectOptionIndex())) {
                obtainedMarks += qMarks;
            }
        }

        double scorePercent = totalMarks > 0 ? Math.round((obtainedMarks * 1000.0) / totalMarks) / 10.0 : 0.0;
        boolean passed = scorePercent >= assessment.getPassingPercentage();

        AssessmentSubmission sub = new AssessmentSubmission();
        sub.setStudent(student);
        sub.setCourse(course);
        sub.setAssessment(assessment);
        sub.setAnswersJson(mapper.toJson(answerMap));
        sub.setObtainedMarks(obtainedMarks);
        sub.setTotalMarks(totalMarks);
        sub.setScorePercent(scorePercent);
        sub.setPassed(passed);
        sub = submissionRepo.save(sub);

        Certificate cert = null;
        if (passed) {
            cert = certService.issueIfEligible(student, course);
            if (cert != null) {
                sub.setCertificateId(cert.getCertificateId());
                submissionRepo.save(sub);
            }
        }

        activityLog.log(student, "ASSESSMENT_SUBMITTED", "AssessmentSubmission", String.valueOf(sub.getId()),
                "Scored " + scorePercent + "% (" + (passed ? "PASSED" : "FAILED") + ") in " + course.getTitle());

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("submissionId", sub.getId());
        out.put("obtainedMarks", obtainedMarks);
        out.put("totalMarks", totalMarks);
        out.put("scorePercent", scorePercent);
        out.put("passingPercentage", assessment.getPassingPercentage());
        out.put("passed", passed);
        out.put("certificateIssued", cert != null);
        out.put("certificateId", cert != null ? cert.getCertificateId() : null);
        out.put("eligibility", certService.evaluateEligibility(student, course));
        return out;
    }

    @GetMapping("/{courseId}/results")
    public Map<String, Object> getResults(@PathVariable Long courseId, @RequestParam(required = false) Long studentId) {
        User actor = currentUserService.getCurrentUser();
        User target = actor;
        if (studentId != null && !studentId.equals(actor.getId())) {
            if (actor.getRole() == Role.STUDENT) {
                throw ApiException.forbidden("You can only view your own assessment results.");
            }
            target = currentUserService.getCurrentUser(); // checked below
            Optional<AssessmentSubmission> anySub = submissionRepo.findFirstByStudentIdAndCourseIdOrderBySubmittedAtDesc(studentId, courseId);
            if (anySub.isEmpty()) {
                return Map.of("submitted", false);
            }
            currentUserService.assertCanAccessStudent(actor, anySub.get().getStudent());
            return buildResultPayload(anySub.get());
        }
        Optional<AssessmentSubmission> subOpt = submissionRepo.findFirstByStudentIdAndCourseIdOrderBySubmittedAtDesc(target.getId(), courseId);
        if (subOpt.isEmpty()) {
            return Map.of("submitted", false);
        }
        return buildResultPayload(subOpt.get());
    }

    @PostMapping("/{courseId}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @SuppressWarnings("unchecked")
    public ResponseEntity<Map<String, Object>> upsertAssessment(@PathVariable Long courseId, @RequestBody Map<String, Object> body) {
        Course course = courseRepo.findById(courseId)
                .orElseThrow(() -> ApiException.notFound("Course not found."));
        Assessment a = assessmentRepo.findFirstByCourseIdAndActiveTrueOrderByIdDesc(courseId)
                .orElseGet(Assessment::new);
        a.setCourse(course);
        a.setTitle(String.valueOf(body.getOrDefault("title", course.getTitle() + " Final Assessment")));
        if (body.get("titleHi") != null) a.setTitleHi(String.valueOf(body.get("titleHi")));
        if (body.get("description") != null) a.setDescription(String.valueOf(body.get("description")));
        a.setPassingPercentage(Integer.parseInt(String.valueOf(body.getOrDefault("passingPercentage", course.getPassingPercentage()))));
        a.setDurationMinutes(Integer.parseInt(String.valueOf(body.getOrDefault("durationMinutes", 20))));
        a.setRandomizeQuestions(Boolean.parseBoolean(String.valueOf(body.getOrDefault("randomizeQuestions", true))));
        a.setActive(true);

        if (body.get("questions") instanceof List<?> rawQs) {
            a.getQuestions().clear();
            int idx = 1;
            for (Object item : rawQs) {
                if (item instanceof Map<?, ?> qm) {
                    AssessmentQuestion q = new AssessmentQuestion();
                    q.setAssessment(a);
                    q.setQuestionText(String.valueOf(qm.get("questionText")));
                    if (qm.get("questionTextHi") != null) q.setQuestionTextHi(String.valueOf(qm.get("questionTextHi")));
                    List<String> opts = (List<String>) qm.get("options");
                    q.setOptionsJson(mapper.toJson(opts != null ? opts : List.of()));
                    q.setCorrectOptionIndex(Integer.parseInt(String.valueOf(qm.get("correctOptionIndex"))));
                    if (qm.get("explanation") != null) q.setExplanation(String.valueOf(qm.get("explanation")));
                    q.setMarks(Integer.parseInt(String.valueOf(qm.get("marks") != null ? qm.get("marks") : 1)));
                    q.setQuestionOrder(idx++);
                    a.getQuestions().add(q);
                }
            }
        }
        a = assessmentRepo.save(a);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "id", a.getId(),
                "title", a.getTitle(),
                "passingPercentage", a.getPassingPercentage(),
                "questionCount", a.getQuestions().size()
        ));
    }

    private Map<String, Object> buildResultPayload(AssessmentSubmission sub) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("submitted", true);
        m.put("submissionId", sub.getId());
        m.put("assessmentTitle", sub.getAssessment().getTitle());
        m.put("scorePercent", sub.getScorePercent());
        m.put("obtainedMarks", sub.getObtainedMarks());
        m.put("totalMarks", sub.getTotalMarks());
        m.put("passingPercentage", sub.getAssessment().getPassingPercentage());
        m.put("passed", sub.isPassed());
        m.put("certificateId", sub.getCertificateId());
        m.put("submittedAt", sub.getSubmittedAt());
        return m;
    }
}
