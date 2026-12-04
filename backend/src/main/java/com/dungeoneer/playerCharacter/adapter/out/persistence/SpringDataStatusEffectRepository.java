package com.dungeoneer.playerCharacter.adapter.out.persistence;

import com.dungeoneer.tavern.domain.model.ModerationStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface SpringDataStatusEffectRepository extends JpaRepository<StatusEffectJpaEntity, UUID> {

    @Query(value = """
        SELECT * FROM player_character.status_effects s
        WHERE s.ruleset IN ('SRD_2014', 'SRD_2024')
          AND s.deleted_at IS NULL
          AND s.ruleset = :ruleset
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
        WHERE s.ruleset IN ('SRD_2014', 'SRD_2024')
          AND s.deleted_at IS NULL
          AND s.ruleset = :ruleset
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

    @Query("""
            SELECT s FROM StatusEffectJpaEntity s
            WHERE s.tavernId IN :tavernIds
              AND s.deletedAt IS NULL
              AND (:moderationStatus IS NULL OR s.moderationStatus = :moderationStatus)
              AND (:moduleTag = '' OR s.moduleTag = :moduleTag)
              AND (:q = '' OR LOWER(s.name) LIKE LOWER(CONCAT('%', :q, '%')) OR LOWER(s.nameEn) LIKE LOWER(CONCAT('%', :q, '%')))
            ORDER BY s.name ASC, s.id ASC
            """)
    List<StatusEffectJpaEntity> findTavernStatusEffects(
            @Param("tavernIds") List<UUID> tavernIds,
            @Param("moderationStatus") ModerationStatus moderationStatus,
            @Param("moduleTag") String moduleTag,
            @Param("q") String q,
            Pageable pageable
    );
}
