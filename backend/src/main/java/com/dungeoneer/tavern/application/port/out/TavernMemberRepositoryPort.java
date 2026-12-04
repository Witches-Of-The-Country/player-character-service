package com.dungeoneer.tavern.application.port.out;

import com.dungeoneer.tavern.domain.model.TavernMember;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface TavernMemberRepositoryPort {

    TavernMember save(TavernMember member);

    Optional<TavernMember> findById(UUID id);

    Optional<TavernMember> findByTavernIdAndUserId(UUID tavernId, UUID userId);

    default Map<UUID, TavernMember> findByTavernIdsAndUserId(Collection<UUID> tavernIds, UUID userId) {
        Map<UUID, TavernMember> result = new HashMap<>();
        if (tavernIds == null || userId == null) {
            return result;
        }
        for (UUID tavernId : tavernIds) {
            findByTavernIdAndUserId(tavernId, userId).ifPresent(m -> result.put(tavernId, m));
        }
        return result;
    }

    List<TavernMember> findByTavernId(UUID tavernId);

    long countApprovedCollaborators(UUID tavernId);

    default Map<UUID, Long> countApprovedCollaboratorsByTavernIds(Collection<UUID> tavernIds) {
        Map<UUID, Long> result = new HashMap<>();
        if (tavernIds == null) {
            return result;
        }
        for (UUID tavernId : tavernIds) {
            result.put(tavernId, countApprovedCollaborators(tavernId));
        }
        return result;
    }

    void delete(TavernMember member);
}
