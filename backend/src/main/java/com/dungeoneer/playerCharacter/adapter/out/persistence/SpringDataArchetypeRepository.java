package com.dungeoneer.playerCharacter.adapter.out.persistence;

import com.dungeoneer.playerCharacter.domain.model.Ruleset;
import com.dungeoneer.tavern.domain.model.ModerationStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface SpringDataArchetypeRepository extends JpaRepository<ArchetypeJpaEntity, UUID> {

    @Query("""
            SELECT a FROM ArchetypeJpaEntity a
            WHERE a.ruleset = :ruleset
              AND a.ruleset <> com.dungeoneer.playerCharacter.domain.model.Ruleset.HOMEBREW
              AND a.deletedAt IS NULL
            """)
    List<ArchetypeJpaEntity> findByRuleset(@Param("ruleset") Ruleset ruleset);

    @Query(value = """
        SELECT * FROM player_character.archetypes a
        WHERE a.ruleset IN ('SRD_2014', 'SRD_2024')
          AND a.deleted_at IS NULL
          AND (CAST(:ruleset AS VARCHAR) IS NULL OR a.ruleset = CAST(:ruleset AS VARCHAR))
          AND (
            CAST(:q AS VARCHAR) IS NULL
            OR TRIM(CAST(:q AS VARCHAR)) = ''
            OR translate(lower(coalesce(a.name, '') || ' ' || coalesce(a.primary_ability, '')), 'áàâãäéèêëíìîïóòôõöúùûüçñ', 'aaaaaeeeeiiiiooooouuuucn')
               LIKE '%' || replace(translate(lower(TRIM(CAST(:q AS VARCHAR))), 'áàâãäéèêëíìîïóòôõöúùûüçñ', 'aaaaaeeeeiiiiooooouuuucn'), ' ', '%') || '%'
            OR to_tsvector('portuguese', coalesce(a.name, '') || ' ' || coalesce(a.primary_ability, '')) @@ plainto_tsquery('portuguese', CAST(:q AS VARCHAR))
          )
          AND (CAST(:afterName AS VARCHAR) IS NULL OR a.name > CAST(:afterName AS VARCHAR) OR (a.name = CAST(:afterName AS VARCHAR) AND a.id > CAST(:afterId AS UUID)))
        ORDER BY a.name ASC, a.id ASC
        LIMIT :limit
        """, nativeQuery = true)
    List<ArchetypeJpaEntity> findArchetypesWithCursor(
            @Param("ruleset") String ruleset,
            @Param("q") String q,
            @Param("afterName") String afterName,
            @Param("afterId") UUID afterId,
            @Param("limit") int limit,
            @Param("ownerId") UUID ownerId
    );

    @Query("""
            SELECT a FROM ArchetypeJpaEntity a
            WHERE a.tavernId IN :tavernIds
              AND a.deletedAt IS NULL
              AND (:moderationStatus IS NULL OR a.moderationStatus = :moderationStatus)
              AND (:moduleTag = '' OR a.moduleTag = :moduleTag)
              AND (:q = '' OR LOWER(a.name) LIKE LOWER(CONCAT('%', :q, '%')))
            ORDER BY a.name ASC, a.id ASC
            """)
    List<ArchetypeJpaEntity> findTavernArchetypes(
            @Param("tavernIds") List<UUID> tavernIds,
            @Param("moderationStatus") ModerationStatus moderationStatus,
            @Param("moduleTag") String moduleTag,
            @Param("q") String q,
            Pageable pageable
    );
}
