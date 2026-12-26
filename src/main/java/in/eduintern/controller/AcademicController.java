package in.eduintern.controller;

import in.eduintern.exception.ApiException;
import in.eduintern.model.*;
import in.eduintern.repository.*;
import in.eduintern.security.CurrentUserService;
import in.eduintern.service.ActivityLogService;
import in.eduintern.service.DtoMapper;
import in.eduintern.service.FileStorageService;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

@RestController
@RequestMapping("/api")
public class AcademicController {

    private final UniversityRepository universityRepo;
    private final CollegeRepository collegeRepo;
    private final CourseRepository courseRepo;
    private final LearningMaterialRepository materialRepo;
    private final InternshipBatchRepository batchRepo;
    private final EnrollmentRepository enrollmentRepo;
    private final PaymentRepository paymentRepo;
    private final UserRepository userRepo;
    private final CurrentUserService currentUserService;
    private final FileStorageService storageService;
    private final ActivityLogService activityLog;
    private final DtoMapper mapper;

    public AcademicController(
            UniversityRepository universityRepo,
            CollegeRepository collegeRepo,
            CourseRepository courseRepo,
            LearningMaterialRepository materialRepo,
            InternshipBatchRepository batchRepo,
            EnrollmentRepository enrollmentRepo,
            PaymentRepository paymentRepo,
            UserRepository userRepo,
            CurrentUserService currentUserService,
            FileStorageService storageService,
            ActivityLogService activityLog,
            DtoMapper mapper) {
        this.universityRepo = universityRepo;
        this.collegeRepo = collegeRepo;
        this.courseRepo = courseRepo;
        this.materialRepo = materialRepo;
        this.batchRepo = batchRepo;
        this.enrollmentRepo = enrollmentRepo;
        this.paymentRepo = paymentRepo;
        this.userRepo = userRepo;
        this.currentUserService = currentUserService;
        this.storageService = storageService;
        this.activityLog = activityLog;
        this.mapper = mapper;
    }

    // ---- UNIVERSITIES ----
    @GetMapping("/universities")
    public List<Map<String, Object>> listUniversities(@RequestParam(defaultValue = "false") boolean includeInactive) {
        List<University> list = includeInactive ? universityRepo.findAllByOrderByNameAsc() : universityRepo.findByActiveTrueOrderByNameAsc();
        return list.stream().map(mapper::toUniversityMap).toList();
    }

    @GetMapping("/universities/{id}")
    public Map<String, Object> getUniversity(@PathVariable Long id) {
        University u = universityRepo.findById(id).orElseThrow(() -> ApiException.notFound("University not found."));
        return mapper.toUniversityMap(u);
    }

    @PostMapping("/universities")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<Map<String, Object>> createUniversity(@RequestBody Map<String, Object> body) {
        String name = str(body, "name");
        String code = str(body, "code").toUpperCase();
        String state = str(body, "state");
        if (name.isBlank() || code.isBlank() || state.isBlank()) {
            throw ApiException.badRequest("Name, code, and state are required.");
        }
        if (universityRepo.existsByCodeIgnoreCase(code)) {
            throw ApiException.conflict("University code already exists.");
        }
        University u = new University();
        u.setName(name);
        u.setCode(code);
        u.setState(state);
        u.setAddress(str(body, "address"));
        if (!str(body, "approvalDisclaimer").isBlank()) u.setApprovalDisclaimer(str(body, "approvalDisclaimer"));
        if (!str(body, "academicCreditNote").isBlank()) u.setAcademicCreditNote(str(body, "academicCreditNote"));
        u.setActive(true);
        u = universityRepo.save(u);
        activityLog.log(currentUserService.getCurrentUser(), "UNIVERSITY_CREATED", "University", String.valueOf(u.getId()), u.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toUniversityMap(u));
    }

    @PutMapping("/universities/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public Map<String, Object> updateUniversity(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        University u = universityRepo.findById(id).orElseThrow(() -> ApiException.notFound("University not found."));
        if (!str(body, "name").isBlank()) u.setName(str(body, "name"));
        if (!str(body, "state").isBlank()) u.setState(str(body, "state"));
        if (body.containsKey("address")) u.setAddress(str(body, "address"));
        if (body.containsKey("approvalDisclaimer")) u.setApprovalDisclaimer(str(body, "approvalDisclaimer"));
        if (body.containsKey("academicCreditNote")) u.setAcademicCreditNote(str(body, "academicCreditNote"));
        if (body.containsKey("active")) u.setActive(Boolean.parseBoolean(String.valueOf(body.get("active"))));
        u = universityRepo.save(u);
        return mapper.toUniversityMap(u);
    }

    @DeleteMapping("/universities/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public Map<String, Object> deleteUniversity(@PathVariable Long id) {
        University u = universityRepo.findById(id).orElseThrow(() -> ApiException.notFound("University not found."));
        u.setActive(false);
        universityRepo.save(u);
        return Map.of("message", "University deactivated.", "id", id);
    }

    // ---- COLLEGES ----
    @GetMapping("/colleges")
    public List<Map<String, Object>> listColleges(
            @RequestParam(required = false) Long universityId,
            @RequestParam(defaultValue = "false") boolean includeInactive) {
        List<College> list;
        if (universityId != null) {
            list = collegeRepo.findByUniversityIdOrderByNameAsc(universityId);
        } else {
            list = includeInactive ? collegeRepo.findAllByOrderByNameAsc() : collegeRepo.findByActiveTrueOrderByNameAsc();
        }
        return list.stream().map(mapper::toCollegeMap).toList();
    }

    @GetMapping("/colleges/{id}")
    public Map<String, Object> getCollege(@PathVariable Long id) {
        College c = collegeRepo.findById(id).orElseThrow(() -> ApiException.notFound("College not found."));
        return mapper.toCollegeMap(c);
    }

    @PostMapping("/colleges")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<Map<String, Object>> createCollege(@RequestBody Map<String, Object> body) {
        String name = str(body, "name");
        String code = str(body, "collegeCode").toUpperCase();
        Long uniId = longVal(body, "universityId");
        if (name.isBlank() || code.isBlank() || uniId == null) {
            throw ApiException.badRequest("College name, collegeCode, and universityId are required.");
        }
        if (collegeRepo.existsByCollegeCodeIgnoreCase(code)) {
            throw ApiException.conflict("College code already exists.");
        }
        University uni = universityRepo.findById(uniId).orElseThrow(() -> ApiException.badRequest("University not found."));
        College c = new College();
        c.setName(name);
        c.setCollegeCode(code);
        c.setUniversity(uni);
        c.setAddress(str(body, "address"));
        c.setCity(str(body, "city"));
        c.setActive(true);
        c = collegeRepo.save(c);
        activityLog.log(currentUserService.getCurrentUser(), "COLLEGE_CREATED", "College", String.valueOf(c.getId()), c.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toCollegeMap(c));
    }

    @PutMapping("/colleges/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public Map<String, Object> updateCollege(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        College c = collegeRepo.findById(id).orElseThrow(() -> ApiException.notFound("College not found."));
        if (!str(body, "name").isBlank()) c.setName(str(body, "name"));
        if (body.containsKey("address")) c.setAddress(str(body, "address"));
        if (body.containsKey("city")) c.setCity(str(body, "city"));
        if (body.containsKey("active")) c.setActive(Boolean.parseBoolean(String.valueOf(body.get("active"))));
        Long uniId = longVal(body, "universityId");
        if (uniId != null) {
            c.setUniversity(universityRepo.findById(uniId).orElseThrow(() -> ApiException.badRequest("University not found.")));
        }
        c = collegeRepo.save(c);
        return mapper.toCollegeMap(c);
    }

    // ---- COURSES ----
    @GetMapping("/courses")
    public Map<String, Object> listCourses(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "false") boolean includeInactive,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        Page<Course> result = courseRepo.searchCourses(!includeInactive, category, search,
                PageRequest.of(Math.max(page, 0), safeSize, Sort.by(Sort.Direction.DESC, "createdAt")));
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("items", result.getContent().stream().map(mapper::toCourseMap).toList());
        res.put("total", result.getTotalElements());
        res.put("page", result.getNumber());
        res.put("totalPages", result.getTotalPages());
        return res;
    }

    @GetMapping("/courses/{idOrSlug}")
    public Map<String, Object> getCourse(@PathVariable String idOrSlug) {
        Course course = resolveCourse(idOrSlug);
        Map<String, Object> data = mapper.toCourseMap(course);
        List<LearningMaterial> materials = materialRepo.findByCourseIdOrderByModuleOrderAscIdAsc(course.getId());
        data.put("materials", materials.stream().map(m -> mapper.toMaterialMap(m, false)).toList());
        data.put("batches", batchRepo.findByCourseIdOrderByStartDateAsc(course.getId()).stream().map(mapper::toBatchMap).toList());
        data.put("enrollmentCount", enrollmentRepo.countByCourseId(course.getId()));
        return data;
    }

    @PostMapping("/courses")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<Map<String, Object>> createCourse(@RequestBody Map<String, Object> body) {
        Course c = new Course();
        applyCourseFields(c, body, true);
        c = courseRepo.save(c);
        activityLog.log(currentUserService.getCurrentUser(), "COURSE_CREATED", "Course", String.valueOf(c.getId()), c.getTitle());
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toCourseMap(c));
    }

    @PutMapping("/courses/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public Map<String, Object> updateCourse(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Course c = courseRepo.findById(id).orElseThrow(() -> ApiException.notFound("Course not found."));
        applyCourseFields(c, body, false);
        c = courseRepo.save(c);
        return mapper.toCourseMap(c);
    }

    @GetMapping("/courses/{id}/materials")
    public List<Map<String, Object>> getCourseMaterials(@PathVariable Long id) {
        User actor = currentUserService.getCurrentUser();
        Course c = courseRepo.findById(id).orElseThrow(() -> ApiException.notFound("Course not found."));
        boolean canAccessProtected = actor.getRole() != Role.STUDENT || hasPaidAccess(actor, c);
        return materialRepo.findByCourseIdOrderByModuleOrderAscIdAsc(id).stream()
                .map(m -> mapper.toMaterialMap(m, canAccessProtected)).toList();
    }

    @PostMapping(value = "/courses/{id}/materials", consumes = {MediaType.MULTIPART_FORM_DATA_VALUE, MediaType.APPLICATION_JSON_VALUE})
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<Map<String, Object>> addMaterial(
            @PathVariable Long id,
            @RequestParam("title") String title,
            @RequestParam(value = "titleHi", required = false) String titleHi,
            @RequestParam("type") String type,
            @RequestParam(value = "description", required = false) String description,
            @RequestParam(value = "resourceUrl", required = false) String resourceUrl,
            @RequestParam(value = "durationMinutes", required = false) Integer durationMinutes,
            @RequestParam(value = "moduleOrder", required = false) Integer moduleOrder,
            @RequestParam(value = "scheduledAt", required = false) String scheduledAt,
            @RequestParam(value = "file", required = false) MultipartFile file) {
        Course c = courseRepo.findById(id).orElseThrow(() -> ApiException.notFound("Course not found."));
        LearningMaterial m = new LearningMaterial();
        m.setCourse(c);
        m.setTitle(title.trim());
        m.setTitleHi(titleHi);
        m.setType(MaterialType.valueOf(type.toUpperCase()));
        m.setDescription(description);
        m.setResourceUrl(resourceUrl);
        m.setDurationMinutes(durationMinutes);
        m.setModuleOrder(moduleOrder != null ? moduleOrder : 1);
        if (scheduledAt != null && !scheduledAt.isBlank()) {
            m.setScheduledAt(Instant.parse(scheduledAt));
        }
        if (file != null && !file.isEmpty()) {
            FileStorageService.StoredFile stored = storageService.store(file, "materials");
            m.setFilePath(stored.relativePath());
            m.setOriginalFileName(stored.originalName());
        }
        m = materialRepo.save(m);
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toMaterialMap(m, true));
    }

    @GetMapping("/courses/{courseId}/materials/{materialId}/download")
    public ResponseEntity<Resource> downloadMaterial(@PathVariable Long courseId, @PathVariable Long materialId) {
        User actor = currentUserService.getCurrentUser();
        Course c = courseRepo.findById(courseId).orElseThrow(() -> ApiException.notFound("Course not found."));
        if (actor.getRole() == Role.STUDENT && !hasPaidAccess(actor, c)) {
            throw ApiException.forbidden("Please complete enrollment payment to download study materials.");
        }
        LearningMaterial m = materialRepo.findById(materialId)
                .orElseThrow(() -> ApiException.notFound("Material not found."));
        if (!m.getCourse().getId().equals(courseId)) {
            throw ApiException.notFound("Material does not belong to this course.");
        }
        Resource res = storageService.loadAsResource(m.getFilePath());
        String filename = m.getOriginalFileName() != null ? m.getOriginalFileName() : "material";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename.replace("\"", "") + "\"")
                .body(res);
    }

    @DeleteMapping("/courses/{courseId}/materials/{materialId}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public Map<String, Object> deleteMaterial(@PathVariable Long courseId, @PathVariable Long materialId) {
        materialRepo.deleteById(materialId);
        return Map.of("message", "Material deleted.");
    }

    // ---- BATCHES ----
    @GetMapping("/courses/{id}/batches")
    public List<Map<String, Object>> listCourseBatches(@PathVariable Long id) {
        return batchRepo.findByCourseIdOrderByStartDateAsc(id).stream().map(mapper::toBatchMap).toList();
    }

    @GetMapping("/batches")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_COORDINATOR')")
    public List<Map<String, Object>> listAllBatches() {
        return batchRepo.findAllByOrderByStartDateDesc().stream().map(mapper::toBatchMap).toList();
    }

    @PostMapping("/courses/{id}/batches")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<Map<String, Object>> createBatch(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Course c = courseRepo.findById(id).orElseThrow(() -> ApiException.notFound("Course not found."));
        InternshipBatch b = new InternshipBatch();
        b.setCourse(c);
        b.setName(str(body, "name"));
        Long collegeId = longVal(body, "collegeId");
        if (collegeId != null) {
            b.setCollege(collegeRepo.findById(collegeId).orElse(null));
        }
        b.setStartDate(LocalDate.parse(str(body, "startDate")));
        b.setEndDate(LocalDate.parse(str(body, "endDate")));
        b.setCapacity(intVal(body, "capacity", 120));
        b.setScheduleText(str(body, "scheduleText").isBlank() ? c.getScheduleText() : str(body, "scheduleText"));
        b.setLiveMeetingUrl(str(body, "liveMeetingUrl"));
        b.setStatus(str(body, "status").isBlank() ? "UPCOMING" : str(body, "status").toUpperCase());
        b = batchRepo.save(b);
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toBatchMap(b));
    }

    // ---- ENROLLMENTS ----
    @PostMapping("/enrollments")
    @PreAuthorize("hasRole('STUDENT')")
    public Map<String, Object> selectCourse(@RequestBody Map<String, Object> body) {
        User student = currentUserService.getCurrentUser();
        Long courseId = longVal(body, "courseId");
        if (courseId == null) throw ApiException.badRequest("courseId is required.");
        Course course = courseRepo.findById(courseId).orElseThrow(() -> ApiException.notFound("Course not found."));
        student.setEnrolledCourse(course);
        userRepo.save(student);

        Enrollment e = enrollmentRepo.findByStudentIdAndCourseId(student.getId(), course.getId())
                .orElseGet(() -> {
                    Enrollment ne = new Enrollment();
                    ne.setStudent(student);
                    ne.setCourse(course);
                    ne.setStatus("PENDING_PAYMENT");
                    ne.setConsentAccepted(true);
                    return enrollmentRepo.save(ne);
                });
        return Map.of("enrollmentId", e.getId(), "courseId", course.getId(), "status", e.getStatus(), "courseTitle", course.getTitle());
    }

    @GetMapping("/enrollments/my")
    public List<Map<String, Object>> myEnrollments() {
        User u = currentUserService.getCurrentUser();
        return enrollmentRepo.findByStudentIdOrderByEnrolledAtDesc(u.getId()).stream().map(e -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", e.getId());
            m.put("course", mapper.toCourseMap(e.getCourse()));
            m.put("status", e.getStatus());
            m.put("enrolledAt", e.getEnrolledAt());
            m.put("completedAt", e.getCompletedAt());
            return m;
        }).toList();
    }

    private boolean hasPaidAccess(User student, Course course) {
        return paymentRepo.findTopByStudentIdAndCourseIdAndStatusOrderByPaidAtDesc(
                student.getId(), course.getId(), PaymentStatus.PAID).isPresent()
                || (student.getEnrolledCourse() != null
                && student.getEnrolledCourse().getId().equals(course.getId())
                && student.getPaymentStatus() == PaymentStatus.PAID);
    }

    private Course resolveCourse(String idOrSlug) {
        try {
            long id = Long.parseLong(idOrSlug);
            return courseRepo.findById(id).orElseThrow(() -> ApiException.notFound("Course not found."));
        } catch (NumberFormatException ignored) {
            return courseRepo.findBySlugIgnoreCase(idOrSlug).orElseThrow(() -> ApiException.notFound("Course not found."));
        }
    }

    private void applyCourseFields(Course c, Map<String, Object> b, boolean isNew) {
        if (isNew || !str(b, "title").isBlank()) c.setTitle(str(b, "title"));
        if (b.containsKey("titleHi")) c.setTitleHi(str(b, "titleHi"));
        if (isNew) {
            String slug = str(b, "slug").isBlank()
                    ? str(b, "title").toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "")
                    : str(b, "slug").toLowerCase();
            if (courseRepo.existsBySlugIgnoreCase(slug)) {
                slug = slug + "-" + System.currentTimeMillis() % 10000;
            }
            c.setSlug(slug);
        }
        if (isNew || !str(b, "category").isBlank()) c.setCategory(str(b, "category"));
        if (b.containsKey("categoryHi")) c.setCategoryHi(str(b, "categoryHi"));
        if (isNew || b.containsKey("durationDays")) c.setDurationDays(intVal(b, "durationDays", 30));
        if (isNew || b.containsKey("durationHours")) c.setDurationHours(intVal(b, "durationHours", 40));
        if (isNew || b.containsKey("feeInr")) c.setFeeInr(new BigDecimal(str(b, "feeInr").isBlank() ? "999" : str(b, "feeInr")));
        if (b.containsKey("eligibility")) c.setEligibility(str(b, "eligibility"));
        if (b.containsKey("eligibilityHi")) c.setEligibilityHi(str(b, "eligibilityHi"));
        if (isNew || !str(b, "description").isBlank()) c.setDescription(str(b, "description"));
        if (b.containsKey("descriptionHi")) c.setDescriptionHi(str(b, "descriptionHi"));
        if (b.containsKey("learningOutcomes")) c.setLearningOutcomesJson(mapper.toJson(b.get("learningOutcomes")));
        if (b.containsKey("syllabus")) c.setSyllabusJson(mapper.toJson(b.get("syllabus")));
        if (isNew || !str(b, "mentorName").isBlank()) c.setMentorName(str(b, "mentorName").isBlank() ? "EduIntern Faculty" : str(b, "mentorName"));
        if (b.containsKey("mentorRole")) c.setMentorRole(str(b, "mentorRole"));
        if (b.containsKey("mentorExperience")) c.setMentorExperience(str(b, "mentorExperience"));
        if (b.containsKey("scheduleText")) c.setScheduleText(str(b, "scheduleText"));
        if (b.containsKey("minAttendancePercent")) c.setMinAttendancePercent(intVal(b, "minAttendancePercent", 75));
        if (b.containsKey("passingPercentage")) c.setPassingPercentage(intVal(b, "passingPercentage", 60));
        if (b.containsKey("requiresAssignment")) c.setRequiresAssignment(Boolean.parseBoolean(String.valueOf(b.get("requiresAssignment"))));
        if (b.containsKey("requiresAssessment")) c.setRequiresAssessment(Boolean.parseBoolean(String.valueOf(b.get("requiresAssessment"))));
        if (b.containsKey("active")) c.setActive(Boolean.parseBoolean(String.valueOf(b.get("active"))));
    }

    private String str(Map<String, Object> m, String key) {
        Object v = m.get(key);
        return v == null ? "" : String.valueOf(v).trim();
    }

    private Long longVal(Map<String, Object> m, String key) {
        String s = str(m, key);
        if (s.isBlank()) return null;
        try { return Long.parseLong(s); } catch (NumberFormatException e) { return null; }
    }

    private int intVal(Map<String, Object> m, String key, int def) {
        String s = str(m, key);
        if (s.isBlank()) return def;
        try { return Integer.parseInt(s); } catch (NumberFormatException e) { return def; }
    }
}
