package com.dungeoneer.playerCharacter.adapter.out.persistence;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface SpringDataStatusEffectRepository extends JpaRepository<StatusEffectJpaEntity, UUID> {

    @Query(value = """
        SELECT * FROM player_character.status_effects s
        WHERE s.ruleset = :ruleset
          AND (s.owner_id IS NULL OR (CAST(:ownerId AS UUID) IS NOT NULL AND s.owner_id = CAST(:ownerId AS UUID)))
          AND (
            CAST(:q AS VARCHAR) IS NULL
            OR LOWER(s.name) LIKE LOWER('%' || CAST(:q AS VARCHAR) || '%')
            OR LOWER(s.name_en) LIKE LOWER('%' || CAST(:q AS VARCHAR) || '%')
          )
        ORDER BY s.name ASC
        """, nativeQuery = true)
    List<StatusEffectJpaEntity> searchStatusEffects(
            @Param("ruleset") String ruleset,
            @Param("ownerId") UUID ownerId,
            @Param("q") String q,
            Pageable pageable
    );

    @Query(value = """
        SELECT * FROM player_character.status_effects s
        WHERE (
            (s.ruleset = :ruleset AND s.owner_id IS NULL)
            OR (s.ruleset = 'HOMEBREW' AND CAST(:ownerId AS UUID) IS NOT NULL AND s.owner_id = CAST(:ownerId AS UUID))
        )
          AND (
            CAST(:q AS VARCHAR) IS NULL
            OR LOWER(s.name) LIKE LOWER('%' || CAST(:q AS VARCHAR) || '%')
            OR LOWER(s.name_en) LIKE LOWER('%' || CAST(:q AS VARCHAR) || '%')
          )
        ORDER BY s.name ASC
        """, nativeQuery = true)
    List<StatusEffectJpaEntity> searchStatusEffectsIncludingHomebrew(
            @Param("ruleset") String ruleset,
            @Param("ownerId") UUID ownerId,
            @Param("q") String q,
            Pageable pageable
    );
}
