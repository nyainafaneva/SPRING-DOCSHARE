package docshare.controller;

// ✅ Imports Java
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

// ✅ Imports Spring/Jakarta
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import jakarta.servlet.http.HttpServletRequest;

// ✅ Imports métier
import docshare.model.User;
import docshare.model.dto.AuthRequest;
import docshare.model.dto.AuthResponse;
import docshare.model.dto.RegisterRequest;
import docshare.repository.UserRepository;
import docshare.service.AuthService;
import docshare.service.JwtService;

// ✅ Lombok
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor  // ← Génère le constructeur avec les final fields
@CrossOrigin(origins = {"http://localhost:3000", "http://localhost:5000"})
public class AuthController {
    
    private final AuthService authService;
    private final JwtService jwtService;           // ← Injecté via Lombok
    private final UserRepository userRepository;   // ← Injecté via Lombok
    private final PasswordEncoder passwordEncoder; // ← Injecté via Lombok
    
    // ── Login/Register (déjà existants) ──
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@RequestBody AuthRequest request) {
        return ResponseEntity.ok(authService.login(request.getEmail(), request.getPassword()));
    }
    
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@RequestBody RegisterRequest request) {
        return ResponseEntity.ok(authService.register(request));
    }
    
    // ── OAuth2 redirects ──
    @GetMapping("/google")
    public void googleLogin(jakarta.servlet.http.HttpServletResponse response) throws java.io.IOException {
        response.sendRedirect("http://localhost:8080/oauth2/authorization/google");
    }
    
    @GetMapping("/facebook")
    public void facebookLogin(jakarta.servlet.http.HttpServletResponse response) throws java.io.IOException {
        response.sendRedirect("http://localhost:8080/oauth2/authorization/facebook");
    }
    
    // ── PATCH /api/auth/me - Mettre à jour le profil ──
    @PatchMapping("/me")
    public ResponseEntity<?> updateProfile(@RequestBody Map<String, String> body, HttpServletRequest request) {
        try {
            String token = extractToken(request);
            String email = jwtService.extractEmail(token);
            
            User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Utilisateur non trouvé"));
            
            if (body.containsKey("name") && !body.get("name").isBlank()) {
                user.setUsername(body.get("name"));
            }
            if (body.containsKey("phone")) {
                user.setPhone(body.get("phone"));
            }
            user.setUpdatedAt(Instant.now());
            
            userRepository.save(user);
            
            Map<String, Object> userInfo = new HashMap<>();
            userInfo.put("id", user.getId());
            userInfo.put("username", user.getUsername());
            userInfo.put("email", user.getEmail());
            userInfo.put("role", user.getRole().name());
            userInfo.put("phone", user.getPhone());
            
            return ResponseEntity.ok(Map.of("success", true, "message", "Profil mis à jour", "user", userInfo));
            
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", e.getMessage()));
        }
    }
    
    // ── PATCH /api/auth/password - Changer le mot de passe ──
    @PatchMapping("/password")
    public ResponseEntity<?> changePassword(@RequestBody Map<String, String> body, HttpServletRequest request) {
        try {
            String token = extractToken(request);
            String email = jwtService.extractEmail(token);
            
            User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Utilisateur non trouvé"));
            
            if (!passwordEncoder.matches(body.get("currentPassword"), user.getPassword())) {
                return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Mot de passe actuel incorrect"));
            }
            
            String newPwd = body.get("newPassword");
            if (newPwd == null || newPwd.length() < 6) {
                return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Mot de passe trop court (min 6 caractères)"));
            }
            
            user.setPassword(passwordEncoder.encode(newPwd));
            user.setUpdatedAt(Instant.now());
            userRepository.save(user);
            
            return ResponseEntity.ok(Map.of("success", true, "message", "Mot de passe modifié"));
            
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", e.getMessage()));
        }
    }
    
    // ── Helper privé pour extraire le token ──
    private String extractToken(HttpServletRequest request) {
        String auth = request.getHeader("Authorization");
        if (auth != null && auth.startsWith("Bearer ")) {
            return auth.substring(7);
        }
        throw new RuntimeException("Token manquant");
    }
}