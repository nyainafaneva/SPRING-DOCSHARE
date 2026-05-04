package docshare.service;

import docshare.model.Schedule;
import docshare.repository.ScheduleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ScheduleService {
    
    private final ScheduleRepository scheduleRepository;
    
    public List<Schedule> getSchedulesByTeacher(Long teacherId) {
        return scheduleRepository.findByTeacherIdOrderByJourAscHeureAsc(teacherId);
    }
    
    public Schedule createSchedule(Schedule schedule, Long teacherId) {
        // Le teacher_id sera set dans le controller
        return scheduleRepository.save(schedule);
    }
    
    public Schedule updateSchedule(Long id, Schedule updates, Long teacherId) {
        Schedule existing = scheduleRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Cours non trouvé"));
        
        // Vérifier que le teacher est le propriétaire du schedule
        if (!existing.getTeacher().getId().equals(teacherId)) {
            throw new RuntimeException("Vous n'êtes pas autorisé à modifier ce cours");
        }
        
        if (updates.getJour() != null) existing.setJour(updates.getJour());
        if (updates.getHeure() != null) existing.setHeure(updates.getHeure());
        if (updates.getHeureFin() != null) existing.setHeureFin(updates.getHeureFin());
        if (updates.getMatiere() != null) existing.setMatiere(updates.getMatiere());
        if (updates.getClasse() != null) existing.setClasse(updates.getClasse());
        if (updates.getSalle() != null) existing.setSalle(updates.getSalle());
        
        return scheduleRepository.save(existing);
    }
    
    public void deleteSchedule(Long id, Long teacherId) {
        Schedule schedule = scheduleRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Cours non trouvé"));
        
        if (!schedule.getTeacher().getId().equals(teacherId)) {
            throw new RuntimeException("Vous n'êtes pas autorisé à supprimer ce cours");
        }
        
        scheduleRepository.delete(schedule);
    }
}