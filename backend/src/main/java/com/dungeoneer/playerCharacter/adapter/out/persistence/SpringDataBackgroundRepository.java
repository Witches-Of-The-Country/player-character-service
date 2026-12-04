package com.dungeoneer.playerCharacter.adapter.out.persistence;

import com.dungeoneer.playerCharacter.domain.model.Ruleset;
import com.dungeoneer.tavern.domain.model.ModerationStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface SpringDataBackgroundRepository extends JpaRepository<BackgroundJpaEntity, UUID> {

    @Query("""
            SELECT b FROM BackgroundJpaEntity b
            WHERE b.ruleset = :ruleset
              AND b.ruleset <> com.dungeoneer.playerCharacter.domain.model.Ruleset.HOMEBREW
              AND b.deletedAt IS NULL
            """)
    List<BackgroundJpaEntity> findByRuleset(@Param("ruleset") Ruleset ruleset);

    @Query("""
            SELECT b FROM BackgroundJpaEntity b
            WHERE b.ruleset <> com.dungeoneer.playerCharacter.domain.model.Ruleset.HOMEBREW
              AND b.deletedAt IS NULL
            """)
    List<BackgroundJpaEntity> findAllSrd();

    @Query("""
            SELECT b FROM BackgroundJpaEntity b
            WHERE b.tavernId IN :tavernIds
              AND b.deletedAt IS NULL
              AND (:moderationStatus IS NULL OR b.moderationStatus = :moderationStatus)
              AND (:moduleTag = '' OR b.moduleTag = :moduleTag)
              AND (:q = '' OR LOWER(b.name) LIKE LOWER(CONCAT('%', :q, '%')))
            ORDER BY b.name ASC, b.id ASC
            """)
    List<BackgroundJpaEntity> findTavernBackgrounds(
            @Param("tavernIds") List<UUID> tavernIds,
            @Param("moderationStatus") ModerationStatus moderationStatus,
            @Param("moduleTag") String moduleTag,
            @Param("q") String q,
            Pageable pageable
    );
}
