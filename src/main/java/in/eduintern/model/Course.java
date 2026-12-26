package in.eduintern.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "courses", indexes = {
        @Index(name = "idx_courses_slug", columnList = "slug", unique = true),
        @Index(name = "idx_courses_category", columnList = "category"),
        @Index(name = "idx_courses_active", columnList = "active")
})
public class Course {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 220)
    private String title;

    @Column(length = 260)
    private String titleHi;

    @Column(nullable = false, unique = true, length = 160)
    private String slug;

    @Column(nullable = false, length = 100)
    private String category;

    @Column(length = 120)
    private String categoryHi;

    @Column(nullable = false)
    private Integer durationDays;

    @Column(nullable = false)
    private Integer durationHours;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal feeInr;

    @Column(length = 300)
    private String eligibility;

    @Column(length = 400)
    private String eligibilityHi;

    @Column(nullable = false, length = 2000)
    private String description;

    @Column(length = 2500)
    private String descriptionHi;

    @Column(columnDefinition = "TEXT")
    private String learningOutcomesJson;

    @Column(columnDefinition = "TEXT")
    private String learningOutcomesHiJson;

    @Column(columnDefinition = "TEXT")
    private String syllabusJson;

    @Column(nullable = false, length = 150)
    private String mentorName;

    @Column(length = 200)
    private String mentorRole;

    @Column(length = 250)
    private String mentorExperience;

    @Column(length = 250)
    private String scheduleText;

    @Column(nullable = false)
    private Integer minAttendancePercent = 75;

    @Column(nullable = false)
    private Integer passingPercentage = 60;

    @Column(nullable = false)
    private boolean requiresAssignment = true;

    @Column(nullable = false)
    private boolean requiresAssessment = true;

    @Column(nullable = false)
    private boolean active = true;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getTitleHi() { return titleHi; }
    public void setTitleHi(String titleHi) { this.titleHi = titleHi; }
    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getCategoryHi() { return categoryHi; }
    public void setCategoryHi(String categoryHi) { this.categoryHi = categoryHi; }
    public Integer getDurationDays() { return durationDays; }
    public void setDurationDays(Integer durationDays) { this.durationDays = durationDays; }
    public Integer getDurationHours() { return durationHours; }
    public void setDurationHours(Integer durationHours) { this.durationHours = durationHours; }
    public BigDecimal getFeeInr() { return feeInr; }
    public void setFeeInr(BigDecimal feeInr) { this.feeInr = feeInr; }
    public String getEligibility() { return eligibility; }
    public void setEligibility(String eligibility) { this.eligibility = eligibility; }
    public String getEligibilityHi() { return eligibilityHi; }
    public void setEligibilityHi(String eligibilityHi) { this.eligibilityHi = eligibilityHi; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getDescriptionHi() { return descriptionHi; }
    public void setDescriptionHi(String descriptionHi) { this.descriptionHi = descriptionHi; }
    public String getLearningOutcomesJson() { return learningOutcomesJson; }
    public void setLearningOutcomesJson(String learningOutcomesJson) { this.learningOutcomesJson = learningOutcomesJson; }
    public String getLearningOutcomesHiJson() { return learningOutcomesHiJson; }
    public void setLearningOutcomesHiJson(String learningOutcomesHiJson) { this.learningOutcomesHiJson = learningOutcomesHiJson; }
    public String getSyllabusJson() { return syllabusJson; }
    public void setSyllabusJson(String syllabusJson) { this.syllabusJson = syllabusJson; }
    public String getMentorName() { return mentorName; }
    public void setMentorName(String mentorName) { this.mentorName = mentorName; }
    public String getMentorRole() { return mentorRole; }
    public void setMentorRole(String mentorRole) { this.mentorRole = mentorRole; }
    public String getMentorExperience() { return mentorExperience; }
    public void setMentorExperience(String mentorExperience) { this.mentorExperience = mentorExperience; }
    public String getScheduleText() { return scheduleText; }
    public void setScheduleText(String scheduleText) { this.scheduleText = scheduleText; }
    public Integer getMinAttendancePercent() { return minAttendancePercent; }
    public void setMinAttendancePercent(Integer minAttendancePercent) { this.minAttendancePercent = minAttendancePercent; }
    public Integer getPassingPercentage() { return passingPercentage; }
    public void setPassingPercentage(Integer passingPercentage) { this.passingPercentage = passingPercentage; }
    public boolean isRequiresAssignment() { return requiresAssignment; }
    public void setRequiresAssignment(boolean requiresAssignment) { this.requiresAssignment = requiresAssignment; }
    public boolean isRequiresAssessment() { return requiresAssessment; }
    public void setRequiresAssessment(boolean requiresAssessment) { this.requiresAssessment = requiresAssessment; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
