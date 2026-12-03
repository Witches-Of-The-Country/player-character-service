package com.dungeoneer.playerCharacter.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SpringDataCharacterStatusEffectRepository extends JpaRepository<CharacterStatusEffectJpaEntity, UUID> {
    List<CharacterStatusEffectJpaEntity> findByCharacterIdOrderByAppliedAtAsc(UUID characterId);
    Optional<CharacterStatusEffectJpaEntity> findByIdAndCharacterId(UUID id, UUID characterId);
    void deleteByCharacterId(UUID characterId);
}
