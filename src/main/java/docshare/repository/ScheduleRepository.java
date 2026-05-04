package docshare.repository;
import docshare.model.Schedule;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ScheduleRepository extends JpaRepository<Schedule, Long> {
    List<Schedule> findByTeacherIdOrderByJourAscHeureAsc(Long teacherId);
}