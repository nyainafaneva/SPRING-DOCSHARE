package docshare.controller;

import docshare.model.Schedule;
import docshare.model.User;
import docshare.service.ScheduleService;
import docshare.service.JwtService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/schedules")
@RequiredArgsConstructor
@CrossOrigin(origins = {"http://localhost:3000", "http://localhost:5000"})
public class ScheduleController {
    
    private final ScheduleService scheduleService;
    private final JwtService jwtService;
    
    // GET /api/schedules/my-schedules
    @GetMapping("/my-schedules")
    public ResponseEntity<?> getMySchedules(HttpServletRequest request) {
        try {
            String token = extractToken(request);
            Long teacherId = jwtService.extractClaims(token).get("userId", Long.class);
            
            List<Schedule> schedules = scheduleService.getSchedulesByTeacher(teacherId);
            
            // Format pour le frontend
            List<Map<String, Object>> response = schedules.stream().map(s -> {
                Map<String, Object> map = new HashMap<>();
                map.put("id", s.getId());
                map.put("jour", s.getJour());
                map.put("heure", s.getHeure().toString());
                map.put("heureFin", s.getHeureFin().toString());
                map.put("matiere", s.getMatiere());
                map.put("classe", s.getClasse());
                map.put("salle", s.getSalle());
                return map;
            }).collect(Collectors.toList());
            
            return ResponseEntity.ok(Map.of("success", true, "data", response));
            
        } catch (Exception e) {
            return ResponseEntity.status(401).body(Map.of("success", false, "message", "Non authentifié"));
        }
    }
    
    // POST /api/schedules
    @PostMapping
    public ResponseEntity<?> createSchedule(@RequestBody Map<String, String> body, HttpServletRequest request) {
        try {
            String token = extractToken(request);
            Long teacherId = jwtService.extractClaims(token).get("userId", Long.class);
            
            Schedule schedule = Schedule.builder()
                .jour(body.get("jour"))
                .heure(LocalTime.parse(body.get("heure")))
                .heureFin(LocalTime.parse(body.get("heureFin")))
                .matiere(body.get("matiere"))
                .classe(body.get("classe"))
                .salle(body.get("salle"))
                .teacher(new User() {{ setId(teacherId); }})
                .build();
            
            Schedule created = scheduleService.createSchedule(schedule, teacherId);
            
            Map<String, Object> response = new HashMap<>();
            response.put("id", created.getId());
            response.put("jour", created.getJour());
            response.put("heure", created.getHeure().toString());
            response.put("heureFin", created.getHeureFin().toString());
            response.put("matiere", created.getMatiere());
            response.put("classe", created.getClasse());
            response.put("salle", created.getSalle());
            
            return ResponseEntity.ok(Map.of("success", true, "data", response));
            
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", e.getMessage()));
        }
    }
    
    // PUT /api/schedules/{id}
    @PutMapping("/{id}")
    public ResponseEntity<?> updateSchedule(@PathVariable Long id, @RequestBody Map<String, String> body, HttpServletRequest request) {
        try {
            String token = extractToken(request);
            Long teacherId = jwtService.extractClaims(token).get("userId", Long.class);
            
            Schedule updates = Schedule.builder()
                .jour(body.get("jour"))
                .heure(body.get("heure") != null ? LocalTime.parse(body.get("heure")) : null)
                .heureFin(body.get("heureFin") != null ? LocalTime.parse(body.get("heureFin")) : null)
                .matiere(body.get("matiere"))
                .classe(body.get("classe"))
                .salle(body.get("salle"))
                .build();
            
            Schedule updated = scheduleService.updateSchedule(id, updates, teacherId);
            
            Map<String, Object> response = new HashMap<>();
            response.put("id", updated.getId());
            response.put("jour", updated.getJour());
            response.put("heure", updated.getHeure().toString());
            response.put("heureFin", updated.getHeureFin().toString());
            response.put("matiere", updated.getMatiere());
            response.put("classe", updated.getClasse());
            response.put("salle", updated.getSalle());
            
            return ResponseEntity.ok(Map.of("success", true, "data", response));
            
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", e.getMessage()));
        }
    }
    
    // DELETE /api/schedules/{id}
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteSchedule(@PathVariable Long id, HttpServletRequest request) {
        try {
            String token = extractToken(request);
            Long teacherId = jwtService.extractClaims(token).get("userId", Long.class);
            
            scheduleService.deleteSchedule(id, teacherId);
            return ResponseEntity.ok(Map.of("success", true, "message", "Cours supprimé"));
            
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", e.getMessage()));
        }
    }
    
    private String extractToken(HttpServletRequest request) {
        String auth = request.getHeader("Authorization");
        if (auth != null && auth.startsWith("Bearer ")) {
            return auth.substring(7);
        }
        throw new RuntimeException("Token manquant");
    }
}