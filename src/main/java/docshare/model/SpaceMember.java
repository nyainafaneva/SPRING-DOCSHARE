package docshare.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity
@Table(name = "space_members", uniqueConstraints = @UniqueConstraint(columnNames = {"space_id", "user_id"}))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SpaceMember {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @ManyToOne
    @JoinColumn(name = "space_id", nullable = false)
    private Space space;
    
    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MemberRole role;  // ← Référence l'enum dans son propre fichier
    
    @Column(name = "joined_at")
    private Instant joinedAt;
    
    @PrePersist
    protected void onCreate() {
        joinedAt = Instant.now();
    }
}