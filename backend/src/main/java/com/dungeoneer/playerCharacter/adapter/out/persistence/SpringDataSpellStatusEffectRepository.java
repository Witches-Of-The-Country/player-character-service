package com.dungeoneer.playerCharacter.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SpringDataSpellStatusEffectRepository extends JpaRepository<SpellStatusEffectJpaEntity, UUID> {
    List<SpellStatusEffectJpaEntity> findBySpellId(UUID spellId);
    List<SpellStatusEffectJpaEntity> findBySpellIdIn(List<UUID> spellIds);
    void deleteBySpellId(UUID spellId);
}
