package com.dungeoneer.playerCharacter.adapter.out.persistence;

import com.dungeoneer.playerCharacter.domain.model.Ruleset;
import com.dungeoneer.tavern.domain.model.ModerationStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SpringDataSubclassRepository extends JpaRepository<SubclassJpaEntity, UUID> {

    @Query("""
            SELECT s FROM SubclassJpaEntity s
            WHERE s.archetypeId = :archetypeId
              AND s.ruleset = :ruleset
              AND s.ruleset <> com.dungeoneer.playerCharacter.domain.model.Ruleset.HOMEBREW
              AND s.deletedAt IS NULL
            """)
    List<SubclassJpaEntity> findByArchetypeIdAndRuleset(@Param("archetypeId") UUID archetypeId, @Param("ruleset") Ruleset ruleset);

    @Query("""
            SELECT s FROM SubclassJpaEntity s
            WHERE s.archetypeId = :archetypeId
              AND s.ruleset = :ruleset
              AND s.ruleset <> com.dungeoneer.playerCharacter.domain.model.Ruleset.HOMEBREW
              AND s.deletedAt IS NULL
            """)
    List<SubclassJpaEntity> findAccessibleSubclasses(
            @Param("archetypeId") UUID archetypeId,
            @Param("ruleset") Ruleset ruleset,
            @Param("ownerId") UUID ownerId
    );

    Optional<SubclassJpaEntity> findByRulesetAndSlug(Ruleset ruleset, String slug);

    @Query("""
            SELECT s FROM SubclassJpaEntity s
            WHERE s.tavernId IN :tavernIds
              AND s.deletedAt IS NULL
              AND (:moderationStatus IS NULL OR s.moderationStatus = :moderationStatus)
              AND (:moduleTag = '' OR s.moduleTag = :moduleTag)
              AND (:q = '' OR LOWER(s.name) LIKE LOWER(CONCAT('%', :q, '%')) OR LOWER(s.nameEn) LIKE LOWER(CONCAT('%', :q, '%')))
            ORDER BY s.name ASC, s.id ASC
            """)
    List<SubclassJpaEntity> findTavernSubclasses(
            @Param("tavernIds") List<UUID> tavernIds,
            @Param("moderationStatus") ModerationStatus moderationStatus,
            @Param("moduleTag") String moduleTag,
            @Param("q") String q,
            Pageable pageable
    );
}
