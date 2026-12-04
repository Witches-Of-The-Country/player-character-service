package com.dungeoneer.tavern.adapter.out.persistence;

import com.dungeoneer.tavern.domain.model.MembershipStatus;
import com.dungeoneer.tavern.domain.model.TavernMember;
import com.dungeoneer.tavern.domain.model.TavernRole;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "tavern_members", schema = "player_character")
public class TavernMemberJpaEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "tavern_id", nullable = false, updatable = false)
    private UUID tavernId;

    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 20)
    private TavernRole role;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private MembershipStatus status;

    @Column(name = "joined_at", nullable = false, updatable = false)
    private Instant joinedAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected TavernMemberJpaEntity() {
    }

    public static TavernMemberJpaEntity fromDomain(TavernMember member) {
        TavernMemberJpaEntity entity = new TavernMemberJpaEntity();
        entity.id = member.getId();
        entity.tavernId = member.getTavernId();
        entity.userId = member.getUserId();
        entity.role = member.getRole();
        entity.status = member.getStatus();
        entity.joinedAt = member.getJoinedAt();
        entity.updatedAt = member.getUpdatedAt();
        return entity;
    }

    public TavernMember toDomain() {
        return new TavernMember(
                id,
                tavernId,
                userId,
                role,
                status,
                joinedAt,
                updatedAt
        );
    }
}
