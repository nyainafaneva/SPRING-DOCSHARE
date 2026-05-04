package docshare.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity
@Table(name = "spaces")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Space {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false)
    private String name;
    
    private String subject;
    
    @Column(name = "class_name", nullable = false)
    private String className;
    
    private String description;
    
    @Column(unique = true, nullable = false, length = 10)
    private String inviteCode;  // Code d'invitation (ex: "ABC123")
    
    @ManyToOne
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;
    
    @Column(name = "created_at")
    private Instant createdAt;
    
    @Column(name = "updated_at")
    private Instant updatedAt;
    
    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
        updatedAt = Instant.now();
        if (inviteCode == null) {
            inviteCode = generateInviteCode();
        }
    }
    
    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }
    
    private String generateInviteCode() {
        // Génère un code aléatoire de 6 caractères
        String chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"; // Pas de O/0, I/1 pour éviter la confusion
        StringBuilder code = new StringBuilder();
        for (int i = 0; i < 6; i++) {
            code.append(chars.charAt((int) (Math.random() * chars.length())));
        }
        return code.toString();
    }
}