package com.dungeoneer.tavern.application.port.out;

import com.dungeoneer.tavern.domain.model.TavernMember;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TavernMemberRepositoryPort {

    TavernMember save(TavernMember member);

    Optional<TavernMember> findById(UUID id);

    Optional<TavernMember> findByTavernIdAndUserId(UUID tavernId, UUID userId);

    List<TavernMember> findByTavernId(UUID tavernId);

    long countApprovedCollaborators(UUID tavernId);

    void delete(TavernMember member);
}
