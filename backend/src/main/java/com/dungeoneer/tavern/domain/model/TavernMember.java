package com.dungeoneer.tavern.domain.model;

import com.dungeoneer.tavern.domain.exception.TavernConflictException;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public class TavernMember {

    private final UUID id;
    private final UUID tavernId;
    private final UUID userId;
    private TavernRole role;
    private MembershipStatus status;
    private final Instant joinedAt;
    private Instant updatedAt;

    public TavernMember(
            UUID id,
            UUID tavernId,
            UUID userId,
            TavernRole role,
            MembershipStatus status,
            Instant joinedAt,
            Instant updatedAt) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.tavernId = Objects.requireNonNull(tavernId, "tavernId must not be null");
        this.userId = Objects.requireNonNull(userId, "userId must not be null");
        this.role = Objects.requireNonNull(role, "role must not be null");
        this.status = Objects.requireNonNull(status, "status must not be null");
        this.joinedAt = Objects.requireNonNull(joinedAt, "joinedAt must not be null");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt must not be null");
    }

    public static TavernMember createBarkeeper(UUID tavernId, UUID userId, Instant now) {
        Objects.requireNonNull(now, "now must not be null");
        return new TavernMember(
                UUID.randomUUID(),
                tavernId,
                userId,
                TavernRole.BARKEEPER,
                MembershipStatus.APPROVED,
                now,
                now
        );
    }

    public static TavernMember createJoinRequest(UUID tavernId, UUID userId, Instant now) {
        Objects.requireNonNull(now, "now must not be null");
        return new TavernMember(
                UUID.randomUUID(),
                tavernId,
                userId,
                TavernRole.DRUNKARD,
                MembershipStatus.PENDING,
                now,
                now
        );
    }

    public void approve(Instant now) {
        Objects.requireNonNull(now, "now must not be null");
        if (this.status != MembershipStatus.PENDING) {
            throw new TavernConflictException("Only PENDING membership requests can be approved");
        }
        this.status = MembershipStatus.APPROVED;
        this.updatedAt = now;
    }

    public void reject(Instant now) {
        Objects.requireNonNull(now, "now must not be null");
        if (this.status != MembershipStatus.PENDING) {
            throw new TavernConflictException("Only PENDING membership requests can be rejected");
        }
        this.status = MembershipStatus.REJECTED;
        this.updatedAt = now;
    }

    public void resubmitJoinRequest(Instant now) {
        Objects.requireNonNull(now, "now must not be null");
        if (this.status != MembershipStatus.REJECTED) {
            throw new TavernConflictException("Membership already exists with status: " + this.status);
        }
        this.role = TavernRole.DRUNKARD;
        this.status = MembershipStatus.PENDING;
        this.updatedAt = now;
    }

    public void promoteToWaiter(Instant now) {
        Objects.requireNonNull(now, "now must not be null");
        if (this.status != MembershipStatus.APPROVED || this.role != TavernRole.DRUNKARD) {
            throw new TavernConflictException("Only an APPROVED DRUNKARD can be promoted to WAITER");
        }
        this.role = TavernRole.WAITER;
        this.updatedAt = now;
    }

    public void demoteToDrunkard(Instant now) {
        Objects.requireNonNull(now, "now must not be null");
        if (this.status != MembershipStatus.APPROVED || this.role != TavernRole.WAITER) {
            throw new TavernConflictException("Only an APPROVED WAITER can be demoted to DRUNKARD");
        }
        this.role = TavernRole.DRUNKARD;
        this.updatedAt = now;
    }

    public boolean isApproved() {
        return status == MembershipStatus.APPROVED;
    }

    public boolean isPending() {
        return status == MembershipStatus.PENDING;
    }

    public boolean isBarkeeper() {
        return role == TavernRole.BARKEEPER;
    }

    public boolean isWaiter() {
        return role == TavernRole.WAITER;
    }

    public boolean isDrunkard() {
        return role == TavernRole.DRUNKARD;
    }

    public boolean canManageTavern() {
        return isApproved() && (isBarkeeper() || isWaiter());
    }

    public boolean canDeleteTavern() {
        return isApproved() && isBarkeeper();
    }

    public boolean isCollaborator() {
        return isApproved() && (isWaiter() || isDrunkard());
    }

    public UUID getId() {
        return id;
    }

    public UUID getTavernId() {
        return tavernId;
    }

    public UUID getUserId() {
        return userId;
    }

    public TavernRole getRole() {
        return role;
    }

    public MembershipStatus getStatus() {
        return status;
    }

    public Instant getJoinedAt() {
        return joinedAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
