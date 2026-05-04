package docshare.repository;

import docshare.model.SpaceMember;
import docshare.model.MemberRole;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface SpaceMemberRepository extends JpaRepository<SpaceMember, Long> {
    List<SpaceMember> findBySpaceId(Long spaceId);
    List<SpaceMember> findByUserId(Long userId);
    Optional<SpaceMember> findBySpaceIdAndUserId(Long spaceId, Long userId);
    List<SpaceMember> findBySpaceIdAndRole(Long spaceId, MemberRole role);
    boolean existsBySpaceIdAndUserId(Long spaceId, Long userId);
    
    // ✅ Méthodes pour les stats
    long countBySpaceOwnerIdAndRole(Long ownerId, MemberRole role);
    
    // ✅ AJOUTER CETTE MÉTHODE (manquante)
    long countByUserId(Long userId);
}