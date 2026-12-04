package com.dungeoneer.playerCharacter.adapter.out.persistence;

import com.dungeoneer.tavern.domain.model.ModerationStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface SpringDataFeatRepository extends JpaRepository<FeatJpaEntity, UUID> {

    @Query(value = """
        SELECT * FROM player_character.feats f
        WHERE f.ruleset IN ('SRD_2014', 'SRD_2024')
          AND f.deleted_at IS NULL
          AND (CAST(:ruleset AS VARCHAR) IS NULL OR f.ruleset = CAST(:ruleset AS VARCHAR))
          AND (CAST(:featTypesStr AS VARCHAR) IS NULL OR f.feat_type = ANY(string_to_array(CAST(:featTypesStr AS VARCHAR), ',')))
          AND (
            CAST(:q AS VARCHAR) IS NULL
            OR TRIM(CAST(:q AS VARCHAR)) = ''
            OR translate(lower(coalesce(f.name, '') || ' ' || coalesce(f.name_en, '') || ' ' || coalesce(f.description, '') || ' ' || coalesce(f.feat_type, '')), 'áàâãäéèêëíìîïóòôõöúùûüçñ', 'aaaaaeeeeiiiiooooouuuucn')
               LIKE '%' || replace(translate(lower(TRIM(CAST(:q AS VARCHAR))), 'áàâãäéèêëíìîïóòôõöúùûüçñ', 'aaaaaeeeeiiiiooooouuuucn'), ' ', '%') || '%'
            OR to_tsvector('portuguese', coalesce(f.name, '') || ' ' || coalesce(f.name_en, '') || ' ' || coalesce(f.description, '')) @@ plainto_tsquery('portuguese', CAST(:q AS VARCHAR))
          )
          AND (CAST(:afterName AS VARCHAR) IS NULL OR f.name > CAST(:afterName AS VARCHAR) OR (f.name = CAST(:afterName AS VARCHAR) AND f.id > CAST(:afterId AS UUID)))
        ORDER BY f.name ASC, f.id ASC
        LIMIT :limit
        """, nativeQuery = true)
    List<FeatJpaEntity> findFeatsWithCursor(
            @Param("ruleset") String ruleset,
            @Param("featTypesStr") String featTypesStr,
            @Param("q") String q,
            @Param("afterName") String afterName,
            @Param("afterId") UUID afterId,
            @Param("limit") int limit,
            @Param("ownerId") UUID ownerId
    );

    @Query("""
            SELECT f FROM FeatJpaEntity f
            WHERE f.tavernId IN :tavernIds
              AND f.deletedAt IS NULL
              AND (:moderationStatus IS NULL OR f.moderationStatus = :moderationStatus)
              AND (:moduleTag = '' OR f.moduleTag = :moduleTag)
              AND (:q = '' OR LOWER(f.name) LIKE LOWER(CONCAT('%', :q, '%')) OR LOWER(f.nameEn) LIKE LOWER(CONCAT('%', :q, '%')))
            ORDER BY f.name ASC, f.id ASC
            """)
    List<FeatJpaEntity> findTavernFeats(
            @Param("tavernIds") List<UUID> tavernIds,
            @Param("moderationStatus") ModerationStatus moderationStatus,
            @Param("moduleTag") String moduleTag,
            @Param("q") String q,
            Pageable pageable
    );
}
