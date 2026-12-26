package in.eduintern.repository;

import in.eduintern.model.AssignmentSubmission;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AssignmentSubmissionRepository extends JpaRepository<AssignmentSubmission, Long> {
    Optional<AssignmentSubmission> findByStudentIdAndAssignmentId(Long studentId, Long assignmentId);
    List<AssignmentSubmission> findByStudentIdOrderBySubmittedAtDesc(Long studentId);
    List<AssignmentSubmission> findByAssignmentCourseIdOrderBySubmittedAtDesc(Long courseId);
    List<AssignmentSubmission> findByStudentIdAndAssignmentCourseId(Long studentId, Long courseId);
    List<AssignmentSubmission> findByStudentCollegeIdOrderBySubmittedAtDesc(Long collegeId);
    long countByStudentIdAndAssignmentCourseId(Long studentId, Long courseId);
}
