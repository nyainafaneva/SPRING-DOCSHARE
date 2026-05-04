package docshare.controller;

// ✅ Imports requis
import docshare.model.*;
import docshare.repository.*;
import docshare.service.*;  // ← Contient SpaceService
import docshare.service.JwtService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;  // ← Pour l'injection automatique
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.*;

@RestController
@RequestMapping("/api/spaces")
@RequiredArgsConstructor  // ← Génère le constructeur avec TOUS les champs final
@CrossOrigin(origins = {"http://localhost:3000", "http://localhost:5000"})
public class SpaceController {
    
    // ✅ Déclarer TOUS les services/repositories utilisés, en final
    private final SpaceService spaceService;           // ← AJOUTER CETTE LIGNE
    private final SpaceRepository spaceRepository;
    private final SpaceMemberRepository memberRepository;
    private final JwtService jwtService;
    
    // ... reste du code inchangé ...
    
    // GET /api/spaces - Liste des espaces du teacher connecté
    @GetMapping
    public ResponseEntity<?> getSpaces(HttpServletRequest request) {
        try {
            String token = extractToken(request);
            String email = jwtService.extractEmail(token);
            Long teacherId = jwtService.extractClaims(token).get("userId", Long.class);
            
            List<Space> spaces = spaceService.getSpacesByOwner(teacherId);
            
            // Enrichir avec des infos pour le frontend
            List<Map<String, Object>> response = spaces.stream().map(space -> {
                Map<String, Object> s = new HashMap<>();
                s.put("id", space.getId());
                s.put("name", space.getName());
                s.put("subject", space.getSubject());
                s.put("className", space.getClassName());
                s.put("description", space.getDescription());
                s.put("inviteCode", space.getInviteCode());
                s.put("filesCount", 0); // À calculer via DocumentRepository
                s.put("totalDownloads", 0); // À calculer
                return s;
            }).toList();
            
            return ResponseEntity.ok(Map.of("success", true, "data", response));
            
        } catch (Exception e) {
            return ResponseEntity.status(401).body(Map.of("success", false, "message", "Non authentifié"));
        }
    }
    
    // POST /api/spaces - Créer un espace
    @PostMapping
    public ResponseEntity<?> createSpace(@RequestBody Map<String, String> body, HttpServletRequest request) {
        try {
            String token = extractToken(request);
            Long teacherId = jwtService.extractClaims(token).get("userId", Long.class);
            
            Space space = Space.builder()
                .name(body.get("name"))
                .subject(body.get("subject"))
                .className(body.get("className"))
                .description(body.getOrDefault("description", ""))
                .build();
            
            Space created = spaceService.createSpace(space, new User() {{ setId(teacherId); }});
            
            Map<String, Object> response = new HashMap<>();
            response.put("id", created.getId());
            response.put("name", created.getName());
            response.put("className", created.getClassName());
            response.put("inviteCode", created.getInviteCode());
            response.put("filesCount", 0);
            
            return ResponseEntity.ok(Map.of("success", true, "data", response));
            
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", e.getMessage()));
        }
    }
    
    // DELETE /api/spaces/{id}
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteSpace(@PathVariable Long id, HttpServletRequest request) {
        try {
            String token = extractToken(request);
            Long userId = jwtService.extractClaims(token).get("userId", Long.class);
            
            spaceService.deleteSpace(id, userId);
            return ResponseEntity.ok(Map.of("success", true, "message", "Espace supprimé"));
            
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", e.getMessage()));
        }
    }
    
    // GET /api/spaces/{id} - Détails d'un espace + étudiants
    @GetMapping("/{id}")
    public ResponseEntity<?> getSpaceDetails(@PathVariable Long id) {
        try {
            Space space = spaceService.getSpaceById(id);
            
            // Récupérer les étudiants avec téléphone
            List<Map<String, Object>> students = spaceService.getStudentsWithPhone(id).stream().map(u -> {
                Map<String, Object> s = new HashMap<>();
                s.put("id", u.getId());
                s.put("name", u.getUsername());
                s.put("email", u.getEmail());
                s.put("phone", u.getPhone());
                return s;
            }).toList();
            
            Map<String, Object> response = new HashMap<>();
            response.put("id", space.getId());
            response.put("name", space.getName());
            response.put("className", space.getClassName());
            response.put("inviteCode", space.getInviteCode());
            response.put("students", students);
            
            return ResponseEntity.ok(Map.of("success", true, "data", response));
            
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", e.getMessage()));
        }
    }
    
    // POST /api/spaces/{id}/sms - Envoyer SMS (simulation pour l'instant)
    @PostMapping("/{id}/sms")
    public ResponseEntity<?> sendSms(@PathVariable Long id, @RequestBody Map<String, String> body, HttpServletRequest request) {
        // TODO: Intégrer un service SMS réel (Twilio, Orange, etc.)
        // Pour l'instant, on simule
        
        String token = extractToken(request);
        Long teacherId = jwtService.extractClaims(token).get("userId", Long.class);
        
        // Compter les étudiants éligibles
        List<User> students = spaceService.getStudentsWithPhone(id);
        int sent = body.get("targetStudents").equals("all") ? (int) students.stream().filter(u -> u.getPhone() != null).count() : 0;
        
        return ResponseEntity.ok(Map.of(
            "success", true,
            "message", "SMS envoyé",
            "sent", sent
        ));
    }
    
    // GET /api/spaces/{id}/stats
    @GetMapping("/{id}/stats")
    public ResponseEntity<?> getSpaceStats(@PathVariable Long id) {
        // TODO: Calculer les vraies stats depuis la BDD
        return ResponseEntity.ok(Map.of(
            "success", true,
            "data", Map.of(
                "totalFiles", 0,
                "totalDownloads", 0,
                "totalStudents", 0
            )
        ));
    }
    
    private String extractToken(HttpServletRequest request) {
        String auth = request.getHeader("Authorization");
        if (auth != null && auth.startsWith("Bearer ")) {
            return auth.substring(7);
        }
        throw new RuntimeException("Token manquant");
    }

    // POST /api/spaces/join - Rejoindre un espace par code d'invitation
    @PostMapping("/join")
    public ResponseEntity<?> joinSpace(@RequestBody Map<String, String> body, HttpServletRequest request) {
        try {
            String token = extractToken(request);
            Long userId = jwtService.extractClaims(token).get("userId", Long.class);
            String inviteCode = body.get("code");
        
            if (inviteCode == null || inviteCode.isBlank()) {
                return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Code requis"));
            }
        
            Space space = spaceRepository.findByInviteCode(inviteCode)
                .orElseThrow(() -> new RuntimeException("Code d'invitation invalide"));
        
            // Vérifier si déjà membre
            if (memberRepository.existsBySpaceIdAndUserId(space.getId(), userId)) {
               return ResponseEntity.ok(Map.of("success", true, "message", "Déjà membre", "data", space));
            }
        
           // Ajouter comme étudiant
            SpaceMember member = SpaceMember.builder()
               .space(space)
                .user(new User() {{ setId(userId); }})
                .role(MemberRole.STUDENT)
                .joinedAt(Instant.now())
                .build();
            memberRepository.save(member);
        
            return ResponseEntity.ok(Map.of("success", true, "message", "Espace rejoint", "data", space));
        
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", e.getMessage()));
        }
    }

    // Helper pour valider le format du code d'invitation
    private boolean isValidInviteCode(String code) {
        if (code == null || code.length() != 11) return false;
        // Format : XXX-YYYY-ZZZ
        return code.matches("^[A-HJ-KM-NP-Z2-9]{3}-[0-9]{4}-[A-HJ-KM-NP-Z2-9]{3}$");
    }
}