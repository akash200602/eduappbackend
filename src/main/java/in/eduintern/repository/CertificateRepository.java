package in.eduintern.repository;

import in.eduintern.model.Certificate;
import in.eduintern.model.CertificateStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CertificateRepository extends JpaRepository<Certificate, Long> {
    Optional<Certificate> findByCertificateIdIgnoreCase(String certificateId);
    Optional<Certificate> findByStudentIdAndCourseId(Long studentId, Long courseId);
    List<Certificate> findByStudentIdOrderByIssueDateDesc(Long studentId);
    List<Certificate> findByStudentCollegeIdOrderByIssueDateDesc(Long collegeId);
    List<Certificate> findAllByOrderByIssueDateDescCreatedAtDesc();
    long countByStatus(CertificateStatus status);
    long countByStudentCollegeIdAndStatus(Long collegeId, CertificateStatus status);
    long countByCourseIdAndStatus(Long courseId, CertificateStatus status);
}
