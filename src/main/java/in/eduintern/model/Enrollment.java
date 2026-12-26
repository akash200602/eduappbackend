package in.eduintern.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "enrollments",
        uniqueConstraints = @UniqueConstraint(name = "uk_enrollment_student_course", columnNames = {"student_id", "course_id"}),
        indexes = {
                @Index(name = "idx_enrollments_student", columnList = "student_id"),
                @Index(name = "idx_enrollments_course", columnList = "course_id"),
                @Index(name = "idx_enrollments_status", columnList = "status")
        })
public class Enrollment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "batch_id")
    private InternshipBatch batch;

    @Column(nullable = false, length = 30)
    private String status = "PENDING_PAYMENT"; // PENDING_PAYMENT, ACTIVE, COMPLETED, CANCELLED

    @Column(nullable = false)
    private boolean consentAccepted = false;

    @Column(nullable = false, updatable = false)
    private Instant enrolledAt;

    private Instant completedAt;

    @PrePersist
    protected void onCreate() {
        this.enrolledAt = Instant.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public User getStudent() { return student; }
    public void setStudent(User student) { this.student = student; }
    public Course getCourse() { return course; }
    public void setCourse(Course course) { this.course = course; }
    public InternshipBatch getBatch() { return batch; }
    public void setBatch(InternshipBatch batch) { this.batch = batch; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public boolean isConsentAccepted() { return consentAccepted; }
    public void setConsentAccepted(boolean consentAccepted) { this.consentAccepted = consentAccepted; }
    public Instant getEnrolledAt() { return enrolledAt; }
    public Instant getCompletedAt() { return completedAt; }
    public void setCompletedAt(Instant completedAt) { this.completedAt = completedAt; }
}
