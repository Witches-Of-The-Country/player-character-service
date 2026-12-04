package com.dungeoneer.tavern.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SpringDataTavernMemberRepository extends JpaRepository<TavernMemberJpaEntity, UUID> {

    Optional<TavernMemberJpaEntity> findByTavernIdAndUserId(UUID tavernId, UUID userId);

    List<TavernMemberJpaEntity> findByTavernIdOrderByJoinedAtAsc(UUID tavernId);

    @Query("""
            SELECT COUNT(m) FROM TavernMemberJpaEntity m
            WHERE m.tavernId = :tavernId
              AND m.status = com.dungeoneer.tavern.domain.model.MembershipStatus.APPROVED
              AND m.role IN (
                  com.dungeoneer.tavern.domain.model.TavernRole.WAITER,
                  com.dungeoneer.tavern.domain.model.TavernRole.DRUNKARD
              )
            """)
    long countApprovedCollaborators(@Param("tavernId") UUID tavernId);
}
