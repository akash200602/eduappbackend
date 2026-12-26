package in.eduintern.repository;

import in.eduintern.model.AssessmentSubmission;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AssessmentSubmissionRepository extends JpaRepository<AssessmentSubmission, Long> {
    Optional<AssessmentSubmission> findByStudentIdAndCourseIdAndAssessmentId(Long studentId, Long courseId, Long assessmentId);
    Optional<AssessmentSubmission> findFirstByStudentIdAndCourseIdOrderBySubmittedAtDesc(Long studentId, Long courseId);
    List<AssessmentSubmission> findByStudentIdOrderBySubmittedAtDesc(Long studentId);
    List<AssessmentSubmission> findByCourseId(Long courseId);
    long countByPassedTrue();
    long countByStudentCollegeIdAndPassedTrue(Long collegeId);
    long countByStudentCollegeId(Long collegeId);
    long countByCourseIdAndPassedTrue(Long courseId);
}
