package in.eduintern.repository;

import in.eduintern.model.College;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CollegeRepository extends JpaRepository<College, Long> {
    Optional<College> findByCollegeCodeIgnoreCase(String collegeCode);
    boolean existsByCollegeCodeIgnoreCase(String collegeCode);
    List<College> findByUniversityIdOrderByNameAsc(Long universityId);
    List<College> findByActiveTrueOrderByNameAsc();
    List<College> findAllByOrderByNameAsc();
    long countByActiveTrue();
}
