package in.eduintern.repository;

import in.eduintern.model.Attendance;
import in.eduintern.model.AttendanceStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {
    List<Attendance> findByStudentIdOrderBySessionDateDesc(Long studentId);
    List<Attendance> findByStudentIdAndCourseIdOrderBySessionDateDesc(Long studentId, Long courseId);
    List<Attendance> findByCourseIdOrderBySessionDateDesc(Long courseId);
    Optional<Attendance> findByStudentIdAndCourseIdAndClassId(Long studentId, Long courseId, String classId);
    long countByStudentIdAndCourseIdAndAttendanceStatusIn(Long studentId, Long courseId, List<AttendanceStatus> statuses);
    long countByStudentCollegeIdAndAttendanceStatusIn(Long collegeId, List<AttendanceStatus> statuses);
    long countByStudentCollegeId(Long collegeId);
    long countByAttendanceStatusIn(List<AttendanceStatus> statuses);
}
