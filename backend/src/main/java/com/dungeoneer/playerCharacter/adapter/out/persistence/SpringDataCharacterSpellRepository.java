package com.dungeoneer.playerCharacter.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SpringDataCharacterSpellRepository extends JpaRepository<CharacterSpellJpaEntity, UUID> {
    List<CharacterSpellJpaEntity> findByCharacterId(UUID characterId);
    Optional<CharacterSpellJpaEntity> findByIdAndCharacterId(UUID id, UUID characterId);
    void deleteByCharacterId(UUID characterId);
}
