package docshare.repository;

import docshare.model.Space;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface SpaceRepository extends JpaRepository<Space, Long> {
    List<Space> findByOwnerId(Long ownerId);
    Optional<Space> findByInviteCode(String inviteCode);
    boolean existsByInviteCode(String inviteCode);
    long countByOwnerId(Long ownerId);  // ← Ajoutée
}