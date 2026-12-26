package in.eduintern.repository;

import in.eduintern.model.InternshipBatch;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface InternshipBatchRepository extends JpaRepository<InternshipBatch, Long> {
    List<InternshipBatch> findByCourseIdOrderByStartDateAsc(Long courseId);
    List<InternshipBatch> findAllByOrderByStartDateDesc();
}
