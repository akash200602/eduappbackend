package in.eduintern.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "users", indexes = {
        @Index(name = "idx_users_email", columnList = "email", unique = true),
        @Index(name = "idx_users_mobile", columnList = "mobile", unique = true),
        @Index(name = "idx_users_role", columnList = "role"),
        @Index(name = "idx_users_college", columnList = "college_id"),
        @Index(name = "idx_users_roll", columnList = "universityRollNumber"),
        @Index(name = "idx_users_payment_status", columnList = "paymentStatus")
})
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false, unique = true, length = 20)
    private String mobile;

    @Column(nullable = false, unique = true, length = 180)
    private String email;

    @Column(nullable = false, length = 120)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Role role = Role.STUDENT;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "university_id")
    private University university;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "college_id")
    private College college;

    @Column(length = 200)
    private String universityName;

    @Column(length = 220)
    private String collegeName;

    @Column(length = 80)
    private String universityRollNumber;

    @Column(length = 80)
    private String universityRegistrationNumber;

    @Column(length = 120)
    private String department;

    @Column(length = 40)
    private String semester;

    @Column(length = 40)
    private String academicSession;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "enrolled_course_id")
    private Course enrolledCourse;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentStatus paymentStatus = PaymentStatus.PENDING;

    @Column(length = 120)
    private String paymentRef;

    @Column(length = 300)
    private String profileImage;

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
    public String getMobile() { return mobile; }
    public void setMobile(String mobile) { this.mobile = mobile; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
    public University getUniversity() { return university; }
    public void setUniversity(University university) { this.university = university; }
    public College getCollege() { return college; }
    public void setCollege(College college) { this.college = college; }
    public String getUniversityName() { return universityName; }
    public void setUniversityName(String universityName) { this.universityName = universityName; }
    public String getCollegeName() { return collegeName; }
    public void setCollegeName(String collegeName) { this.collegeName = collegeName; }
    public String getUniversityRollNumber() { return universityRollNumber; }
    public void setUniversityRollNumber(String universityRollNumber) { this.universityRollNumber = universityRollNumber; }
    public String getUniversityRegistrationNumber() { return universityRegistrationNumber; }
    public void setUniversityRegistrationNumber(String universityRegistrationNumber) { this.universityRegistrationNumber = universityRegistrationNumber; }
    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }
    public String getSemester() { return semester; }
    public void setSemester(String semester) { this.semester = semester; }
    public String getAcademicSession() { return academicSession; }
    public void setAcademicSession(String academicSession) { this.academicSession = academicSession; }
    public Course getEnrolledCourse() { return enrolledCourse; }
    public void setEnrolledCourse(Course enrolledCourse) { this.enrolledCourse = enrolledCourse; }
    public PaymentStatus getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(PaymentStatus paymentStatus) { this.paymentStatus = paymentStatus; }
    public String getPaymentRef() { return paymentRef; }
    public void setPaymentRef(String paymentRef) { this.paymentRef = paymentRef; }
    public String getProfileImage() { return profileImage; }
    public void setProfileImage(String profileImage) { this.profileImage = profileImage; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
