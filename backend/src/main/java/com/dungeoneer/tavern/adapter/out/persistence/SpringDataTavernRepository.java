package com.dungeoneer.tavern.adapter.out.persistence;

import com.dungeoneer.tavern.domain.model.TavernVisibility;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SpringDataTavernRepository extends JpaRepository<TavernJpaEntity, UUID> {

    Optional<TavernJpaEntity> findByIdAndDeletedAtIsNull(UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM TavernJpaEntity t WHERE t.id = :id AND t.deletedAt IS NULL")
    Optional<TavernJpaEntity> findByIdForUpdate(@Param("id") UUID id);

    Optional<TavernJpaEntity> findByInviteCodeAndDeletedAtIsNull(String inviteCode);

    List<TavernJpaEntity> findByVisibilityAndDeletedAtIsNullOrderByCreatedAtDesc(TavernVisibility visibility);

    @Query("""
            SELECT t FROM TavernJpaEntity t
            JOIN TavernMemberJpaEntity m ON m.tavernId = t.id
            WHERE m.userId = :userId
              AND m.status = com.dungeoneer.tavern.domain.model.MembershipStatus.APPROVED
              AND t.deletedAt IS NULL
            ORDER BY t.createdAt DESC
            """)
    List<TavernJpaEntity> findApprovedByMemberUserId(@Param("userId") UUID userId);
}
