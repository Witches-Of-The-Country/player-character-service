package com.dungeoneer.playerCharacter.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SpringDataCharacterSpellSlotRepository extends JpaRepository<CharacterSpellSlotJpaEntity, UUID> {
    List<CharacterSpellSlotJpaEntity> findByCharacterIdOrderBySlotTypeAscSpellLevelAsc(UUID characterId);
    Optional<CharacterSpellSlotJpaEntity> findByCharacterIdAndSlotTypeAndSpellLevel(UUID characterId, String slotType, int spellLevel);
    void deleteByCharacterId(UUID characterId);
}
