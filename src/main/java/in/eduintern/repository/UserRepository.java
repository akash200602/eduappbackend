package in.eduintern.repository;

import in.eduintern.model.PaymentStatus;
import in.eduintern.model.Role;
import in.eduintern.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmailIgnoreCase(String email);
    Optional<User> findByMobile(String mobile);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByMobile(String mobile);
    Optional<User> findByCollegeIdAndUniversityRollNumberIgnoreCase(Long collegeId, String rollNumber);
    long countByRole(Role role);
    long countByRoleAndCollegeId(Role role, Long collegeId);
    long countByRoleAndPaymentStatus(Role role, PaymentStatus status);
    long countByRoleAndCollegeIdAndPaymentStatus(Role role, Long collegeId, PaymentStatus status);
    List<User> findByRoleOrderByCreatedAtDesc(Role role);
    List<User> findByRoleAndCollegeIdOrderByNameAsc(Role role, Long collegeId);

    @Query("""
            SELECT u FROM User u
            WHERE u.role = :role
              AND (:collegeId IS NULL OR u.college.id = :collegeId)
              AND (:courseId IS NULL OR u.enrolledCourse.id = :courseId)
              AND (:paymentStatus IS NULL OR u.paymentStatus = :paymentStatus)
              AND (:search IS NULL OR :search = ''
                   OR LOWER(u.name) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(u.mobile) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(COALESCE(u.universityRollNumber, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(COALESCE(u.collegeName, '')) LIKE LOWER(CONCAT('%', :search, '%')))
            """)
    Page<User> searchStudents(
            @Param("role") Role role,
            @Param("collegeId") Long collegeId,
            @Param("courseId") Long courseId,
            @Param("paymentStatus") PaymentStatus paymentStatus,
            @Param("search") String search,
            Pageable pageable);

    @Query("""
            SELECT u FROM User u
            WHERE u.role = :role
              AND (:collegeId IS NULL OR u.college.id = :collegeId)
              AND (:courseId IS NULL OR u.enrolledCourse.id = :courseId)
              AND (:paymentStatus IS NULL OR u.paymentStatus = :paymentStatus)
            ORDER BY u.createdAt DESC
            """)
    List<User> findStudentsForExport(
            @Param("role") Role role,
            @Param("collegeId") Long collegeId,
            @Param("courseId") Long courseId,
            @Param("paymentStatus") PaymentStatus paymentStatus);
}
