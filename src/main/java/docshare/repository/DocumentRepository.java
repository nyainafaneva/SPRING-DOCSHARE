package docshare.repository;

import docshare.model.Document;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface DocumentRepository extends JpaRepository<Document, Long> {
    
    List<Document> findBySpaceIdOrderByUploadedAtDesc(Long spaceId);
    long countBySpaceId(Long spaceId);
    
    // ✅ Correction : utiliser @Query pour accéder à uploadedBy.id
    @Query("SELECT COUNT(d) FROM Document d WHERE d.uploadedBy.id = :uploadedById")
    long countByUploadedBy(@Param("uploadedById") Long uploadedById);
}