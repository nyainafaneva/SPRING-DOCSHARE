package docshare.service;

import docshare.model.Role;
import docshare.model.User;
import docshare.model.dto.AuthResponse;
import docshare.model.dto.RegisterRequest;
import docshare.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class AuthService {
    
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    
    public AuthResponse login(String email, String password) {
        try {
            authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email, password)
            );
            
            User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Utilisateur non trouvé"));
            
            String token = jwtService.generateToken(user);
            
            return AuthResponse.builder()
                .success(true)
                .token(token)
                .user(mapToUserInfo(user))
                .build();
                
        } catch (Exception e) {
            return AuthResponse.builder()
                .success(false)
                .message("Email ou mot de passe incorrect")
                .build();
        }
    }
    
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            return AuthResponse.builder()
                .success(false)
                .message("Cet email est déjà utilisé")
                .build();
        }
        
        // Validation téléphone (format Malagasy)
        if (request.getPhone() != null && !request.getPhone().isEmpty()) {
            String cleanPhone = request.getPhone().replaceAll("\\s", "");
            if (!cleanPhone.matches("^03[2-4]\\d{7}$")) {
                return AuthResponse.builder()
                    .success(false)
                    .message("Numéro invalide. Format attendu : 034 XX XXX XX")
                    .build();
            }
        }
        
        User user = User.builder()
            .username(request.getUsername())
            .email(request.getEmail())
            .password(passwordEncoder.encode(request.getPassword()))
            .phone(request.getPhone())
            .role(request.getRole())
            .provider("local")
            .createdAt(Instant.now())
            .updatedAt(Instant.now())
            .build();
        
        userRepository.save(user);
        String token = jwtService.generateToken(user);
        
        return AuthResponse.builder()
            .success(true)
            .message("Inscription réussie")
            .token(token)
            .user(mapToUserInfo(user))
            .build();
    }
    
    private AuthResponse.UserInfo mapToUserInfo(User user) {
        return AuthResponse.UserInfo.builder()
            .id(user.getId())
            .username(user.getUsername())
            .email(user.getEmail())
            .role(user.getRole())
            .phone(user.getPhone())
            .build();
    }
}