package com.dungeoneer.tavern.domain.model;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public class Tavern {

    public static final int MAX_COLLABORATORS = 100;
    public static final int MAX_NAME_LENGTH = 120;
    public static final int MAX_DESCRIPTION_LENGTH = 2000;

    private final UUID id;
    private String name;
    private String description;
    private final UUID ownerId;
    private TavernVisibility visibility;
    private String inviteCode;
    private final Instant createdAt;
    private Instant updatedAt;
    private Instant deletedAt;

    public Tavern(
            UUID id,
            String name,
            String description,
            UUID ownerId,
            TavernVisibility visibility,
            String inviteCode,
            Instant createdAt,
            Instant updatedAt,
            Instant deletedAt) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.name = validateName(name);
        this.description = validateDescription(description);
        this.ownerId = Objects.requireNonNull(ownerId, "ownerId must not be null");
        this.visibility = Objects.requireNonNull(visibility, "visibility must not be null");
        this.inviteCode = inviteCode;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt must not be null");
        this.deletedAt = deletedAt;
    }

    public static Tavern create(
            String name,
            String description,
            UUID ownerId,
            TavernVisibility visibility,
            String inviteCode,
            Instant now) {
        Objects.requireNonNull(now, "now must not be null");
        if (visibility == TavernVisibility.PRIVATE && (inviteCode == null || inviteCode.isBlank())) {
            throw new IllegalArgumentException("Private tavern requires a non-blank inviteCode");
        }
        return new Tavern(
                UUID.randomUUID(),
                name,
                description,
                ownerId,
                visibility,
                inviteCode,
                now,
                now,
                null
        );
    }

    public void updateMetadata(String name, String description, TavernVisibility visibility, String newInviteCodeIfPrivate, Instant now) {
        Objects.requireNonNull(now, "now must not be null");
        this.name = validateName(name);
        this.description = validateDescription(description);
        this.visibility = Objects.requireNonNull(visibility, "visibility must not be null");
        if (this.visibility == TavernVisibility.PRIVATE && (this.inviteCode == null || this.inviteCode.isBlank())) {
            if (newInviteCodeIfPrivate == null || newInviteCodeIfPrivate.isBlank()) {
                throw new IllegalArgumentException("Private tavern requires a non-blank inviteCode");
            }
            this.inviteCode = newInviteCodeIfPrivate;
        }
        this.updatedAt = now;
    }

    public void regenerateInviteCode(String newInviteCode, Instant now) {
        Objects.requireNonNull(now, "now must not be null");
        if (newInviteCode == null || newInviteCode.isBlank()) {
            throw new IllegalArgumentException("inviteCode must not be blank");
        }
        this.inviteCode = newInviteCode;
        this.updatedAt = now;
    }

    public void softDelete(Instant now) {
        Objects.requireNonNull(now, "now must not be null");
        if (this.deletedAt == null) {
            this.deletedAt = now;
            this.updatedAt = now;
        }
    }

    public boolean isDeleted() {
        return deletedAt != null;
    }

    public boolean isPublic() {
        return visibility == TavernVisibility.PUBLIC;
    }

    public boolean isPrivate() {
        return visibility == TavernVisibility.PRIVATE;
    }

    public boolean matchesInviteCode(String candidate) {
        return inviteCode != null && candidate != null && inviteCode.equals(candidate);
    }

    private static String validateName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Tavern name must not be blank");
        }
        String trimmed = name.trim();
        if (trimmed.length() > MAX_NAME_LENGTH) {
            throw new IllegalArgumentException("Tavern name must not exceed " + MAX_NAME_LENGTH + " characters");
        }
        return trimmed;
    }

    private static String validateDescription(String description) {
        if (description == null) {
            return null;
        }
        String trimmed = description.trim();
        if (trimmed.length() > MAX_DESCRIPTION_LENGTH) {
            throw new IllegalArgumentException("Tavern description must not exceed " + MAX_DESCRIPTION_LENGTH + " characters");
        }
        return trimmed;
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public UUID getOwnerId() {
        return ownerId;
    }

    public TavernVisibility getVisibility() {
        return visibility;
    }

    public String getInviteCode() {
        return inviteCode;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Instant getDeletedAt() {
        return deletedAt;
    }
}
