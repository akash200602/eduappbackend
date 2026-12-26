package in.eduintern.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "learning_materials", indexes = {
        @Index(name = "idx_materials_course", columnList = "course_id"),
        @Index(name = "idx_materials_type", columnList = "type")
})
public class LearningMaterial {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    @Column(nullable = false, length = 220)
    private String title;

    @Column(length = 260)
    private String titleHi;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private MaterialType type;

    @Column(length = 1200)
    private String description;

    @Column(length = 600)
    private String resourceUrl;

    @Column(length = 400)
    private String filePath;

    @Column(length = 250)
    private String originalFileName;

    private Instant scheduledAt;

    private Integer durationMinutes;

    @Column(nullable = false)
    private Integer moduleOrder = 1;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Course getCourse() { return course; }
    public void setCourse(Course course) { this.course = course; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getTitleHi() { return titleHi; }
    public void setTitleHi(String titleHi) { this.titleHi = titleHi; }
    public MaterialType getType() { return type; }
    public void setType(MaterialType type) { this.type = type; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getResourceUrl() { return resourceUrl; }
    public void setResourceUrl(String resourceUrl) { this.resourceUrl = resourceUrl; }
    public String getFilePath() { return filePath; }
    public void setFilePath(String filePath) { this.filePath = filePath; }
    public String getOriginalFileName() { return originalFileName; }
    public void setOriginalFileName(String originalFileName) { this.originalFileName = originalFileName; }
    public Instant getScheduledAt() { return scheduledAt; }
    public void setScheduledAt(Instant scheduledAt) { this.scheduledAt = scheduledAt; }
    public Integer getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(Integer durationMinutes) { this.durationMinutes = durationMinutes; }
    public Integer getModuleOrder() { return moduleOrder; }
    public void setModuleOrder(Integer moduleOrder) { this.moduleOrder = moduleOrder; }
    public Instant getCreatedAt() { return createdAt; }
}
