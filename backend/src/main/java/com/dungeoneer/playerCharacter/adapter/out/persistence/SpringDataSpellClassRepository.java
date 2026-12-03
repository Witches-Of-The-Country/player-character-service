package com.dungeoneer.playerCharacter.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SpringDataSpellClassRepository extends JpaRepository<SpellClassJpaEntity, SpellClassJpaEntity.SpellClassId> {
    List<SpellClassJpaEntity> findBySpellId(UUID spellId);
    void deleteBySpellId(UUID spellId);
}
