package in.eduintern.repository;

import in.eduintern.model.Assignment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AssignmentRepository extends JpaRepository<Assignment, Long> {
    List<Assignment> findByCourseIdOrderByDueDateAscIdAsc(Long courseId);
    long countByCourseId(Long courseId);
}
