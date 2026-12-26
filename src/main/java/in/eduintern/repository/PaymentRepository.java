package in.eduintern.repository;

import in.eduintern.model.Payment;
import in.eduintern.model.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    Optional<Payment> findByOrderId(String orderId);
    Optional<Payment> findTopByStudentIdAndCourseIdAndStatusOrderByPaidAtDesc(Long studentId, Long courseId, PaymentStatus status);
    List<Payment> findByStudentIdOrderByCreatedAtDesc(Long studentId);
    List<Payment> findByStudentCollegeIdOrderByCreatedAtDesc(Long collegeId);
    List<Payment> findAllByOrderByCreatedAtDesc();
    long countByStatus(PaymentStatus status);
    long countByStudentCollegeIdAndStatus(Long collegeId, PaymentStatus status);

    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p WHERE p.status = :status")
    BigDecimal sumAmountByStatus(@Param("status") PaymentStatus status);

    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p WHERE p.status = :status AND p.student.college.id = :collegeId")
    BigDecimal sumAmountByStatusAndCollegeId(@Param("status") PaymentStatus status, @Param("collegeId") Long collegeId);

    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p WHERE p.status = 'PAID' AND p.course.id = :courseId")
    BigDecimal sumPaidByCourseId(@Param("courseId") Long courseId);
}
