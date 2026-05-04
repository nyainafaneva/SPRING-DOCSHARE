package docshare.controller;

import docshare.model.*;
import docshare.repository.*;
import docshare.service.JwtService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/spaces")
@RequiredArgsConstructor
@CrossOrigin(origins = {"http://localhost:3000", "http://localhost:5000"})
public class DocumentController {
    
    private final JwtService jwtService;
    private final SpaceRepository spaceRepository;
    private final DocumentRepository documentRepository;
    private final SpaceMemberRepository memberRepository;
    
    // Directory pour stocker les fichiers (à configurer en prod)
    private static final String UPLOAD_DIR = System.getProperty("user.dir") + "/uploads";
    
    // GET /api/spaces/{spaceId}/files - Lister les fichiers d'un espace
    @GetMapping("/{spaceId}/files")
    public ResponseEntity<?> getFiles(@PathVariable Long spaceId, 
                                      @RequestParam(required = false) String type,
                                      HttpServletRequest request) {
        try {
            String token = extractToken(request);
            Long userId = jwtService.extractClaims(token).get("userId", Long.class);
            
            // Vérifier l'accès à l'espace
            if (!memberRepository.existsBySpaceIdAndUserId(spaceId, userId)) {
                return ResponseEntity.status(403).body(Map.of("success", false, "message", "Accès refusé"));
            }
            
            // Récupérer les fichiers (avec filtrage optionnel par type)
            List<Document> docs = documentRepository.findBySpaceIdOrderByUploadedAtDesc(spaceId);
            
            List<Map<String, Object>> response = docs.stream()
                .filter(d -> type == null || type.isEmpty() || d.getMimeType().startsWith(type))
                .map(d -> {
                    Map<String, Object> file = new HashMap<>();
                    file.put("id", d.getId());
                    file.put("filename", d.getFilename());
                    file.put("originalFilename", d.getOriginalFilename());
                    file.put("mimeType", d.getMimeType());
                    file.put("size", d.getSize());
                    file.put("uploadedAt", d.getUploadedAt());
                    file.put("downloadCount", d.getDownloadCount());
                    file.put("uploadedBy", d.getUploadedBy().getUsername());
                    return file;
                })
                .collect(Collectors.toList());
            
            return ResponseEntity.ok(Map.of("success", true, "data", response));
            
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("success", false, "message", e.getMessage()));
        }
    }
    
    // POST /api/spaces/{spaceId}/files - Upload de fichier
    @PostMapping("/{spaceId}/files")
    public ResponseEntity<?> uploadFile(@PathVariable Long spaceId,
                                        @RequestParam("file") MultipartFile file,
                                        HttpServletRequest request) {
        try {
            String token = extractToken(request);
            Long userId = jwtService.extractClaims(token).get("userId", Long.class);
            
            // Vérifier l'accès à l'espace
            Space space = spaceRepository.findById(spaceId)
                .orElseThrow(() -> new RuntimeException("Espace non trouvé"));
            
            if (!memberRepository.existsBySpaceIdAndUserId(spaceId, userId)) {
                return ResponseEntity.status(403).body(Map.of("success", false, "message", "Accès refusé"));
            }
            
            // Créer le dossier d'upload si nécessaire
            Path uploadPath = Paths.get(UPLOAD_DIR, "space-" + spaceId);
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }
            
            // Générer un nom de fichier unique
            String originalFilename = file.getOriginalFilename();
            String extension = originalFilename != null && originalFilename.contains(".") 
                ? originalFilename.substring(originalFilename.lastIndexOf(".")) 
                : "";
            String storedFilename = UUID.randomUUID().toString() + extension;
            Path filePath = uploadPath.resolve(storedFilename);
            
            // Sauvegarder le fichier
            file.transferTo(filePath);
            
            // Créer l'entrée en base de données
            Document doc = Document.builder()
                .filename(storedFilename)
                .originalFilename(originalFilename)
                .mimeType(file.getContentType())
                .size(file.getSize())
                .storagePath("space-" + spaceId + "/" + storedFilename)
                .downloadCount(0L)
                .space(space)
                .uploadedBy(new User() {{ setId(userId); }})
                .uploadedAt(Instant.now())
                .build();
            
            Document saved = documentRepository.save(doc);
            
            Map<String, Object> response = new HashMap<>();
            response.put("id", saved.getId());
            response.put("filename", saved.getFilename());
            response.put("originalFilename", saved.getOriginalFilename());
            response.put("size", saved.getSize());
            response.put("uploadedAt", saved.getUploadedAt());
            
            return ResponseEntity.ok(Map.of("success", true, "message", "Fichier uploadé", "data", response));
            
        } catch (IOException e) {
            return ResponseEntity.status(500).body(Map.of("success", false, "message", "Erreur upload: " + e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", e.getMessage()));
        }
    }
    
    // DELETE /api/files/{fileId} - Supprimer un fichier
    @DeleteMapping("/files/{fileId}")
    public ResponseEntity<?> deleteFile(@PathVariable Long fileId, HttpServletRequest request) {
        try {
            String token = extractToken(request);
            Long userId = jwtService.extractClaims(token).get("userId", Long.class);
            
            Document doc = documentRepository.findById(fileId)
                .orElseThrow(() -> new RuntimeException("Fichier non trouvé"));
            
            // Vérifier que l'utilisateur est l'uploader ou le propriétaire de l'espace
            boolean isUploader = doc.getUploadedBy().getId().equals(userId);
            boolean isOwner = doc.getSpace().getOwner().getId().equals(userId);
            
            if (!isUploader && !isOwner) {
                return ResponseEntity.status(403).body(Map.of("success", false, "message", "Accès refusé"));
            }
            
            // Supprimer le fichier physique
            Path filePath = Paths.get(UPLOAD_DIR, doc.getStoragePath());
            if (Files.exists(filePath)) {
                Files.delete(filePath);
            }
            
            // Supprimer l'entrée en base
            documentRepository.delete(doc);
            
            return ResponseEntity.ok(Map.of("success", true, "message", "Fichier supprimé"));
            
        } catch (IOException e) {
            return ResponseEntity.status(500).body(Map.of("success", false, "message", "Erreur suppression: " + e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", e.getMessage()));
        }
    }
    
    // GET /api/files/{fileId}/download - Télécharger un fichier
    @GetMapping("/files/{fileId}/download")
    public ResponseEntity<?> downloadFile(@PathVariable Long fileId, HttpServletRequest request) {
        try {
            String token = extractToken(request);
            Long userId = jwtService.extractClaims(token).get("userId", Long.class);
            
            Document doc = documentRepository.findById(fileId)
                .orElseThrow(() -> new RuntimeException("Fichier non trouvé"));
            
            // Vérifier l'accès à l'espace
            if (!memberRepository.existsBySpaceIdAndUserId(doc.getSpace().getId(), userId)) {
                return ResponseEntity.status(403).body(Map.of("success", false, "message", "Accès refusé"));
            }
            
            // Incrémenter le compteur de téléchargements
            doc.setDownloadCount(doc.getDownloadCount() + 1);
            documentRepository.save(doc);
            
            // Servir le fichier
            Path filePath = Paths.get(UPLOAD_DIR, doc.getStoragePath());
            byte[] content = Files.readAllBytes(filePath);
            
            return ResponseEntity.ok()
                .header("Content-Type", doc.getMimeType())
                .header("Content-Disposition", "attachment; filename=\"" + doc.getOriginalFilename() + "\"")
                .body(content);
                
        } catch (IOException e) {
            return ResponseEntity.status(500).body(Map.of("success", false, "message", "Erreur lecture: " + e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", e.getMessage()));
        }
    }
    
    // Helper pour extraire le token
    private String extractToken(HttpServletRequest request) {
        String auth = request.getHeader("Authorization");
        if (auth != null && auth.startsWith("Bearer ")) {
            return auth.substring(7);
        }
        throw new RuntimeException("Token manquant");
    }
}