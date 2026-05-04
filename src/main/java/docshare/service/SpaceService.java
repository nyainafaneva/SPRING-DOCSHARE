package docshare.service;

import docshare.model.*;
import docshare.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.*;

@Service
@RequiredArgsConstructor
public class SpaceService {
    
    private final SpaceRepository spaceRepository;
    private final SpaceMemberRepository memberRepository;
    private final DocumentRepository documentRepository;
    
    public List<Space> getSpacesByOwner(Long ownerId) {
        return spaceRepository.findByOwnerId(ownerId);
    }
    
    @Transactional
    public Space createSpace(Space space, User owner) {
        space.setOwner(owner);
        space.setCreatedAt(Instant.now());
        space.setUpdatedAt(Instant.now());
        
        Space saved = spaceRepository.save(space);
        
        // Ajouter le propriétaire comme membre OWNER
        SpaceMember member = SpaceMember.builder()
            .space(saved)
            .user(owner)
            .role(MemberRole.OWNER)
            .joinedAt(Instant.now())
            .build();
        memberRepository.save(member);
        
        return saved;
    }
    
    public void deleteSpace(Long spaceId, Long userId) {
        // Vérifier que l'utilisateur est le propriétaire
        Space space = spaceRepository.findById(spaceId)
            .orElseThrow(() -> new RuntimeException("Espace non trouvé"));
        
        if (!space.getOwner().getId().equals(userId)) {
            throw new RuntimeException("Vous n'êtes pas autorisé à supprimer cet espace");
        }
        
        // Supprimer les documents associés (cascade ou manuel)
        documentRepository.deleteAll(documentRepository.findBySpaceIdOrderByUploadedAtDesc(spaceId));
        
        // Supprimer les membres
        memberRepository.deleteAll(memberRepository.findBySpaceId(spaceId));
        
        // Supprimer l'espace
        spaceRepository.delete(space);
    }
    
    public Space getSpaceById(Long spaceId) {
        return spaceRepository.findById(spaceId)
            .orElseThrow(() -> new RuntimeException("Espace non trouvé"));
    }
    
    public Space joinSpaceByCode(String inviteCode, User user) {
        Space space = spaceRepository.findByInviteCode(inviteCode)
            .orElseThrow(() -> new RuntimeException("Code d'invitation invalide"));
        
        // Vérifier si déjà membre
        if (memberRepository.existsBySpaceIdAndUserId(space.getId(), user.getId())) {
            return space;
        }
        
        // Ajouter comme étudiant
        SpaceMember member = SpaceMember.builder()
            .space(space)
            .user(user)
            .role(MemberRole.STUDENT)
            .joinedAt(Instant.now())
            .build();
        memberRepository.save(member);
        
        return space;
    }
    
    public List<User> getStudentsWithPhone(Long spaceId) {
        List<SpaceMember> members = memberRepository.findBySpaceIdAndRole(spaceId, MemberRole.STUDENT);
        return members.stream()
            .map(SpaceMember::getUser)
            .filter(u -> u.getPhone() != null && !u.getPhone().isEmpty())
            .toList();
    }
}