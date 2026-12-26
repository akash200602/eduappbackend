package in.eduintern.repository;

import in.eduintern.model.University;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface UniversityRepository extends JpaRepository<University, Long> {
    Optional<University> findByCodeIgnoreCase(String code);
    boolean existsByCodeIgnoreCase(String code);
    List<University> findByActiveTrueOrderByNameAsc();
    List<University> findAllByOrderByNameAsc();
    long countByActiveTrue();
}
