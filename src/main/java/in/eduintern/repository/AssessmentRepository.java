package in.eduintern.repository;

import in.eduintern.model.Assessment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AssessmentRepository extends JpaRepository<Assessment, Long> {
    Optional<Assessment> findFirstByCourseIdAndActiveTrueOrderByIdDesc(Long courseId);
    List<Assessment> findByCourseIdOrderByIdDesc(Long courseId);
    List<Assessment> findAllByOrderByCreatedAtDesc();
}
