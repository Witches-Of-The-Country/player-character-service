package com.dungeoneer.playerCharacter.adapter.out.persistence;

import com.dungeoneer.playerCharacter.domain.model.Ruleset;
import com.dungeoneer.tavern.domain.model.ModerationStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface SpringDataLineageRepository extends JpaRepository<LineageJpaEntity, UUID> {

    @Query("""
            SELECT l FROM LineageJpaEntity l
            WHERE l.ruleset = :ruleset
              AND l.ruleset <> com.dungeoneer.playerCharacter.domain.model.Ruleset.HOMEBREW
              AND l.deletedAt IS NULL
            """)
    List<LineageJpaEntity> findByRuleset(@Param("ruleset") Ruleset ruleset);

    @Query(value = """
        SELECT * FROM player_character.lineages l
        WHERE l.ruleset IN ('SRD_2014', 'SRD_2024')
          AND l.deleted_at IS NULL
          AND (CAST(:ruleset AS VARCHAR) IS NULL OR l.ruleset = CAST(:ruleset AS VARCHAR))
          AND (
            CAST(:q AS VARCHAR) IS NULL
            OR TRIM(CAST(:q AS VARCHAR)) = ''
            OR translate(lower(coalesce(l.name, '') || ' ' || coalesce(l.description, '')), 'áàâãäéèêëíìîïóòôõöúùûüçñ', 'aaaaaeeeeiiiiooooouuuucn')
               LIKE '%' || replace(translate(lower(TRIM(CAST(:q AS VARCHAR))), 'áàâãäéèêëíìîïóòôõöúùûüçñ', 'aaaaaeeeeiiiiooooouuuucn'), ' ', '%') || '%'
            OR to_tsvector('portuguese', coalesce(l.name, '') || ' ' || coalesce(l.description, '')) @@ plainto_tsquery('portuguese', CAST(:q AS VARCHAR))
          )
          AND (CAST(:afterName AS VARCHAR) IS NULL OR l.name > CAST(:afterName AS VARCHAR) OR (l.name = CAST(:afterName AS VARCHAR) AND l.id > CAST(:afterId AS UUID)))
        ORDER BY l.name ASC, l.id ASC
        LIMIT :limit
        """, nativeQuery = true)
    List<LineageJpaEntity> findLineagesWithCursor(
            @Param("ruleset") String ruleset,
            @Param("q") String q,
            @Param("afterName") String afterName,
            @Param("afterId") UUID afterId,
            @Param("limit") int limit,
            @Param("ownerId") UUID ownerId
    );

    @Query("""
            SELECT l FROM LineageJpaEntity l
            WHERE l.tavernId IN :tavernIds
              AND l.deletedAt IS NULL
              AND (:moderationStatus IS NULL OR l.moderationStatus = :moderationStatus)
              AND (:moduleTag = '' OR l.moduleTag = :moduleTag)
              AND (:q = '' OR LOWER(l.name) LIKE LOWER(CONCAT('%', :q, '%')))
            ORDER BY l.name ASC, l.id ASC
            """)
    List<LineageJpaEntity> findTavernLineages(
            @Param("tavernIds") List<UUID> tavernIds,
            @Param("moderationStatus") ModerationStatus moderationStatus,
            @Param("moduleTag") String moduleTag,
            @Param("q") String q,
            Pageable pageable
    );
}
