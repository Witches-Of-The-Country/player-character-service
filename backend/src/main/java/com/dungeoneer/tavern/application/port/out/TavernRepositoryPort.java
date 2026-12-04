package com.dungeoneer.tavern.application.port.out;

import com.dungeoneer.tavern.domain.model.Tavern;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TavernRepositoryPort {

    Tavern save(Tavern tavern);

    Optional<Tavern> findById(UUID id);

    Optional<Tavern> findByIdForUpdate(UUID id);

    Optional<Tavern> findByInviteCode(String inviteCode);

    List<Tavern> findAllPublic();

    List<Tavern> findByMemberUserId(UUID userId);
}
