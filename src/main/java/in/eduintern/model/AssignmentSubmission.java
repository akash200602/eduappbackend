package in.eduintern.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "assignment_submissions",
        uniqueConstraints = @UniqueConstraint(name = "uk_assignment_submission_student", columnNames = {"student_id", "assignment_id"}),
        indexes = {
                @Index(name = "idx_asgn_sub_student", columnList = "student_id"),
                @Index(name = "idx_asgn_sub_assignment", columnList = "assignment_id")
        })
public class AssignmentSubmission {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "assignment_id", nullable = false)
    private Assignment assignment;

    @Column(length = 400)
    private String storedFilePath;

    @Column(length = 250)
    private String originalFileName;

    @Column(length = 4000)
    private String submissionText;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AssignmentSubmissionStatus status = AssignmentSubmissionStatus.SUBMITTED;

    private Integer marks;

    @Column(length = 1200)
    private String feedback;

    @Column(nullable = false)
    private Instant submittedAt;

    private Instant gradedAt;

    @PrePersist
    protected void onCreate() {
        if (this.submittedAt == null) this.submittedAt = Instant.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public User getStudent() { return student; }
    public void setStudent(User student) { this.student = student; }
    public Assignment getAssignment() { return assignment; }
    public void setAssignment(Assignment assignment) { this.assignment = assignment; }
    public String getStoredFilePath() { return storedFilePath; }
    public void setStoredFilePath(String storedFilePath) { this.storedFilePath = storedFilePath; }
    public String getOriginalFileName() { return originalFileName; }
    public void setOriginalFileName(String originalFileName) { this.originalFileName = originalFileName; }
    public String getSubmissionText() { return submissionText; }
    public void setSubmissionText(String submissionText) { this.submissionText = submissionText; }
    public AssignmentSubmissionStatus getStatus() { return status; }
    public void setStatus(AssignmentSubmissionStatus status) { this.status = status; }
    public Integer getMarks() { return marks; }
    public void setMarks(Integer marks) { this.marks = marks; }
    public String getFeedback() { return feedback; }
    public void setFeedback(String feedback) { this.feedback = feedback; }
    public Instant getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(Instant submittedAt) { this.submittedAt = submittedAt; }
    public Instant getGradedAt() { return gradedAt; }
    public void setGradedAt(Instant gradedAt) { this.gradedAt = gradedAt; }
}
