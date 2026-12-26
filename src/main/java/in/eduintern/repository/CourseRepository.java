package in.eduintern.repository;

import in.eduintern.model.Course;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface CourseRepository extends JpaRepository<Course, Long> {
    Optional<Course> findBySlugIgnoreCase(String slug);
    boolean existsBySlugIgnoreCase(String slug);
    List<Course> findByActiveTrueOrderByCreatedAtDesc();

    @Query("""
            SELECT c FROM Course c
            WHERE (:onlyActive = false OR c.active = true)
              AND (:category IS NULL OR :category = '' OR LOWER(c.category) = LOWER(:category))
              AND (:search IS NULL OR :search = ''
                   OR LOWER(c.title) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(COALESCE(c.titleHi, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(c.category) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(c.description) LIKE LOWER(CONCAT('%', :search, '%')))
            """)
    Page<Course> searchCourses(
            @Param("onlyActive") boolean onlyActive,
            @Param("category") String category,
            @Param("search") String search,
            Pageable pageable);
}
