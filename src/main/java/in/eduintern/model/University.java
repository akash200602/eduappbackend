package in.eduintern.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "universities", indexes = {
        @Index(name = "idx_universities_code", columnList = "code", unique = true),
        @Index(name = "idx_universities_active", columnList = "active")
})
public class University {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(nullable = false, unique = true, length = 40)
    private String code;

    @Column(nullable = false, length = 80)
    private String state;

    @Column(length = 400)
    private String address;

    @Column(length = 1000)
    private String approvalDisclaimer = "This internship program is facilitated as platform-provided structured training. Formal academic credit, equivalency, or regulatory recognition is subject to the respective university's ordinances and applicable guidelines.";

    @Column(length = 600)
    private String academicCreditNote = "Students should verify credit transfer eligibility with their college department prior to enrollment.";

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
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getState() { return state; }
    public void setState(String state) { this.state = state; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public String getApprovalDisclaimer() { return approvalDisclaimer; }
    public void setApprovalDisclaimer(String approvalDisclaimer) { this.approvalDisclaimer = approvalDisclaimer; }
    public String getAcademicCreditNote() { return academicCreditNote; }
    public void setAcademicCreditNote(String academicCreditNote) { this.academicCreditNote = academicCreditNote; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
