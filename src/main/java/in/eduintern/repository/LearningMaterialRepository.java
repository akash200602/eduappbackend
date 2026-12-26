package in.eduintern.repository;

import in.eduintern.model.LearningMaterial;
import in.eduintern.model.MaterialType;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface LearningMaterialRepository extends JpaRepository<LearningMaterial, Long> {
    List<LearningMaterial> findByCourseIdOrderByModuleOrderAscIdAsc(Long courseId);
    List<LearningMaterial> findByCourseIdAndTypeOrderByModuleOrderAscIdAsc(Long courseId, MaterialType type);
    long countByCourseId(Long courseId);
    long countByCourseIdAndTypeIn(Long courseId, List<MaterialType> types);
}
