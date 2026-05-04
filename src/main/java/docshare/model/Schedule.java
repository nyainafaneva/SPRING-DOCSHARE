package docshare.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalTime;

@Entity
@Table(name = "schedules")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Schedule {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false)
    private String jour;  // "Lundi", "Mardi", etc.
    
    @Column(nullable = false)
    private LocalTime heure;
    
    @Column(name = "heure_fin", nullable = false)
    private LocalTime heureFin;
    
    @Column(nullable = false)
    private String matiere;
    
    @Column(nullable = false)
    private String classe;
    
    private String salle;
    
    @ManyToOne
    @JoinColumn(name = "teacher_id", nullable = false)
    private User teacher;
    
    @Column(name = "created_at")
    private java.time.Instant createdAt;
    
    @PrePersist
    protected void onCreate() {
        createdAt = java.time.Instant.now();
    }
}