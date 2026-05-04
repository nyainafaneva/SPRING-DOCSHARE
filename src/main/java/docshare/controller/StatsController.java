package docshare.controller;

import docshare.model.MemberRole;
import docshare.repository.*;
import docshare.service.JwtService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/stats")
@RequiredArgsConstructor
@CrossOrigin(origins = {"http://localhost:3000", "http://localhost:5000"})
public class StatsController {
    
    private final JwtService jwtService;
    private final SpaceRepository spaceRepository;
    private final DocumentRepository documentRepository;
    private final SpaceMemberRepository memberRepository;
    
    @GetMapping("/teacher")
    public ResponseEntity<?> getTeacherStats(HttpServletRequest request) {
        try {
            String token = extractToken(request);
            Long teacherId = jwtService.extractClaims(token).get("userId", Long.class);
            
            long totalSpaces = spaceRepository.countByOwnerId(teacherId);
            long totalFiles = documentRepository.countByUploadedBy(teacherId);
            long totalDownloads = 0L; // À implémenter si vous avez un champ download_count
            long totalStudents = memberRepository.countBySpaceOwnerIdAndRole(teacherId, MemberRole.STUDENT);
            
            return ResponseEntity.ok(Map.of(
                "success", true,
                "data", Map.of(
                    "totalSpaces", totalSpaces,
                    "totalFiles", totalFiles,
                    "totalDownloads", totalDownloads,
                    "totalStudents", totalStudents
                )
            ));
            
        } catch (Exception e) {
            return ResponseEntity.status(401).body(Map.of("success", false, "message", "Non authentifié"));
        }
    }
    
    private String extractToken(HttpServletRequest request) {
        String auth = request.getHeader("Authorization");
        if (auth != null && auth.startsWith("Bearer ")) {
            return auth.substring(7);
        }
        throw new RuntimeException("Token manquant");
    }

    // GET /api/stats/student - Stats pour un étudiant
    @GetMapping("/student")
    public ResponseEntity<?> getStudentStats(HttpServletRequest request) {
        try {
            String token = extractToken(request);
            Long studentId = jwtService.extractClaims(token).get("userId", Long.class);
        
            // Stats basiques pour un étudiant
            long joinedSpaces = memberRepository.countByUserId(studentId);
            long uploadedFiles = documentRepository.countByUploadedBy(studentId);
        
            return ResponseEntity.ok(Map.of(
                "success", true,
                "data", Map.of(
                    "joinedSpaces", joinedSpaces,
                    "uploadedFiles", uploadedFiles,
                    "totalDownloads", 0  // À implémenter si besoin
                )
            ));
        
        } catch (Exception e) {
            return ResponseEntity.status(401).body(Map.of("success", false, "message", "Non authentifié"));
        }
    }
}