package docshare.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity
@Table(name = "documents")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Document {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false)
    private String filename;
    
    @Column(name = "original_filename", nullable = false)
    private String originalFilename;
    
    @Column(nullable = false)
    private String mimeType;
    
    @Column(nullable = false)
    private Long size;  // en bytes
    
    @Column(name = "storage_path", nullable = false)
    private String storagePath;  // chemin relatif sur le serveur
    
    @Column(name = "download_count", nullable = false)
    private Long downloadCount;
    
    @ManyToOne
    @JoinColumn(name = "space_id", nullable = false)
    private Space space;
    
    @ManyToOne
    @JoinColumn(name = "uploaded_by", nullable = false)
    private User uploadedBy;
    
    @Column(name = "uploaded_at")
    private Instant uploadedAt;
    
    @PrePersist
    protected void onCreate() {
        uploadedAt = Instant.now();
        downloadCount = 0L;
    }
}