package in.eduintern.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import in.eduintern.model.*;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class DtoMapper {

    private final ObjectMapper objectMapper;

    public DtoMapper(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public Map<String, Object> toUserMap(User u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", u.getId());
        m.put("name", u.getName());
        m.put("mobile", u.getMobile());
        m.put("email", u.getEmail());
        m.put("role", u.getRole().name());
        m.put("universityId", u.getUniversity() != null ? u.getUniversity().getId() : null);
        m.put("universityName", u.getUniversityName() != null ? u.getUniversityName() : (u.getUniversity() != null ? u.getUniversity().getName() : null));
        m.put("collegeId", u.getCollege() != null ? u.getCollege().getId() : null);
        m.put("collegeName", u.getCollegeName() != null ? u.getCollegeName() : (u.getCollege() != null ? u.getCollege().getName() : null));
        m.put("universityRollNumber", u.getUniversityRollNumber());
        m.put("universityRegistrationNumber", u.getUniversityRegistrationNumber());
        m.put("department", u.getDepartment());
        m.put("semester", u.getSemester());
        m.put("academicSession", u.getAcademicSession());
        m.put("enrolledCourseId", u.getEnrolledCourse() != null ? u.getEnrolledCourse().getId() : null);
        m.put("enrolledCourseTitle", u.getEnrolledCourse() != null ? u.getEnrolledCourse().getTitle() : null);
        m.put("paymentStatus", u.getPaymentStatus().name());
        m.put("paymentRef", u.getPaymentRef());
        m.put("profileImage", u.getProfileImage());
        m.put("active", u.isActive());
        m.put("createdAt", u.getCreatedAt());
        return m;
    }

    public Map<String, Object> toUniversityMap(University u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", u.getId());
        m.put("name", u.getName());
        m.put("code", u.getCode());
        m.put("state", u.getState());
        m.put("address", u.getAddress());
        m.put("approvalDisclaimer", u.getApprovalDisclaimer());
        m.put("academicCreditNote", u.getAcademicCreditNote());
        m.put("active", u.isActive());
        m.put("createdAt", u.getCreatedAt());
        return m;
    }

    public Map<String, Object> toCollegeMap(College c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.getId());
        m.put("name", c.getName());
        m.put("collegeCode", c.getCollegeCode());
        m.put("universityId", c.getUniversity() != null ? c.getUniversity().getId() : null);
        m.put("universityName", c.getUniversity() != null ? c.getUniversity().getName() : null);
        m.put("universityCode", c.getUniversity() != null ? c.getUniversity().getCode() : null);
        m.put("address", c.getAddress());
        m.put("city", c.getCity());
        m.put("active", c.isActive());
        m.put("createdAt", c.getCreatedAt());
        return m;
    }

    public Map<String, Object> toCourseMap(Course c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.getId());
        m.put("title", c.getTitle());
        m.put("titleHi", c.getTitleHi());
        m.put("slug", c.getSlug());
        m.put("category", c.getCategory());
        m.put("categoryHi", c.getCategoryHi());
        m.put("durationDays", c.getDurationDays());
        m.put("durationHours", c.getDurationHours());
        m.put("feeInr", c.getFeeInr());
        m.put("eligibility", c.getEligibility());
        m.put("eligibilityHi", c.getEligibilityHi());
        m.put("description", c.getDescription());
        m.put("descriptionHi", c.getDescriptionHi());
        m.put("learningOutcomes", parseJsonList(c.getLearningOutcomesJson()));
        m.put("learningOutcomesHi", parseJsonList(c.getLearningOutcomesHiJson()));
        m.put("syllabus", parseJsonObjectList(c.getSyllabusJson()));
        m.put("mentorName", c.getMentorName());
        m.put("mentorRole", c.getMentorRole());
        m.put("mentorExperience", c.getMentorExperience());
        m.put("scheduleText", c.getScheduleText());
        m.put("minAttendancePercent", c.getMinAttendancePercent());
        m.put("passingPercentage", c.getPassingPercentage());
        m.put("requiresAssignment", c.isRequiresAssignment());
        m.put("requiresAssessment", c.isRequiresAssessment());
        m.put("active", c.isActive());
        m.put("createdAt", c.getCreatedAt());
        return m;
    }

    public Map<String, Object> toMaterialMap(LearningMaterial lm, boolean includeProtectedUrls) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", lm.getId());
        m.put("courseId", lm.getCourse().getId());
        m.put("title", lm.getTitle());
        m.put("titleHi", lm.getTitleHi());
        m.put("type", lm.getType().name());
        m.put("description", lm.getDescription());
        m.put("resourceUrl", includeProtectedUrls ? lm.getResourceUrl() : null);
        m.put("hasFile", lm.getFilePath() != null && !lm.getFilePath().isBlank());
        m.put("originalFileName", lm.getOriginalFileName());
        m.put("scheduledAt", lm.getScheduledAt());
        m.put("durationMinutes", lm.getDurationMinutes());
        m.put("moduleOrder", lm.getModuleOrder());
        m.put("createdAt", lm.getCreatedAt());
        return m;
    }

    public Map<String, Object> toBatchMap(InternshipBatch b) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", b.getId());
        m.put("name", b.getName());
        m.put("courseId", b.getCourse().getId());
        m.put("courseTitle", b.getCourse().getTitle());
        m.put("collegeId", b.getCollege() != null ? b.getCollege().getId() : null);
        m.put("collegeName", b.getCollege() != null ? b.getCollege().getName() : "Open to All Colleges");
        m.put("startDate", b.getStartDate());
        m.put("endDate", b.getEndDate());
        m.put("capacity", b.getCapacity());
        m.put("scheduleText", b.getScheduleText());
        m.put("liveMeetingUrl", b.getLiveMeetingUrl());
        m.put("status", b.getStatus());
        return m;
    }

    public Map<String, Object> toPaymentMap(Payment p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", p.getId());
        m.put("studentId", p.getStudent().getId());
        m.put("studentName", p.getStudent().getName());
        m.put("studentEmail", p.getStudent().getEmail());
        m.put("collegeName", p.getStudent().getCollegeName());
        m.put("courseId", p.getCourse().getId());
        m.put("courseTitle", p.getCourse().getTitle());
        m.put("orderId", p.getOrderId());
        m.put("paymentId", p.getPaymentId());
        m.put("receiptNumber", p.getReceiptNumber());
        m.put("amount", p.getAmount());
        m.put("currency", p.getCurrency());
        m.put("status", p.getStatus().name());
        m.put("provider", p.getProvider());
        m.put("paidAt", p.getPaidAt());
        m.put("createdAt", p.getCreatedAt());
        return m;
    }

    public Map<String, Object> toCertificateMap(Certificate c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.getId());
        m.put("certificateId", c.getCertificateId());
        m.put("studentId", c.getStudent().getId());
        m.put("studentName", c.getStudent().getName());
        m.put("universityName", c.getStudent().getUniversityName());
        m.put("collegeName", c.getStudent().getCollegeName());
        m.put("universityRollNumber", c.getStudent().getUniversityRollNumber());
        m.put("courseId", c.getCourse().getId());
        m.put("courseTitle", c.getCourse().getTitle());
        m.put("durationDays", c.getCourse().getDurationDays());
        m.put("durationHours", c.getCourse().getDurationHours());
        m.put("issueDate", c.getIssueDate());
        m.put("completionDate", c.getCompletionDate());
        m.put("scorePercent", c.getScorePercent());
        m.put("attendancePercent", c.getAttendancePercent());
        m.put("verificationUrl", c.getVerificationUrl());
        m.put("status", c.getStatus().name());
        m.put("revocationReason", c.getRevocationReason());
        if (c.getStudent().getUniversity() != null) {
            m.put("approvalDisclaimer", c.getStudent().getUniversity().getApprovalDisclaimer());
        } else {
            m.put("approvalDisclaimer", "This certificate confirms completion of platform-provided structured internship training. Academic credit or regulatory recognition is subject to university ordinances.");
        }
        return m;
    }

    public List<String> parseJsonList(String json) {
        if (json == null || json.isBlank()) return Collections.emptyList();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    public List<Map<String, Object>> parseJsonObjectList(String json) {
        if (json == null || json.isBlank()) return Collections.emptyList();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    public String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            return "[]";
        }
    }
}
