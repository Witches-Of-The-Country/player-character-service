package com.dungeoneer.tavern.adapter.out.persistence;

import com.dungeoneer.tavern.domain.model.Tavern;
import com.dungeoneer.tavern.domain.model.TavernVisibility;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "taverns", schema = "player_character")
public class TavernJpaEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "name", nullable = false, length = 120)
    private String name;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "owner_id", nullable = false, updatable = false)
    private UUID ownerId;

    @Enumerated(EnumType.STRING)
    @Column(name = "visibility", nullable = false, length = 20)
    private TavernVisibility visibility;

    @Column(name = "invite_code", unique = true, length = 64)
    private String inviteCode;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    protected TavernJpaEntity() {
    }

    public static TavernJpaEntity fromDomain(Tavern tavern) {
        TavernJpaEntity entity = new TavernJpaEntity();
        entity.id = tavern.getId();
        entity.name = tavern.getName();
        entity.description = tavern.getDescription();
        entity.ownerId = tavern.getOwnerId();
        entity.visibility = tavern.getVisibility();
        entity.inviteCode = tavern.getInviteCode();
        entity.createdAt = tavern.getCreatedAt();
        entity.updatedAt = tavern.getUpdatedAt();
        entity.deletedAt = tavern.getDeletedAt();
        return entity;
    }

    public Tavern toDomain() {
        return new Tavern(
                id,
                name,
                description,
                ownerId,
                visibility,
                inviteCode,
                createdAt,
                updatedAt,
                deletedAt
        );
    }
}
