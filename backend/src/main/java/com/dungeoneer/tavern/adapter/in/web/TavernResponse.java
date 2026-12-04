package com.dungeoneer.tavern.adapter.in.web;

import com.dungeoneer.tavern.domain.model.MembershipStatus;
import com.dungeoneer.tavern.domain.model.TavernRole;
import com.dungeoneer.tavern.domain.model.TavernVisibility;

import java.time.Instant;
import java.util.UUID;

public record TavernResponse(
        UUID id,
        String name,
        String description,
        UUID ownerId,
        TavernVisibility visibility,
        String inviteCode,
        Instant createdAt,
        Instant updatedAt,
        TavernRole myRole,
        MembershipStatus myStatus,
        long collaboratorCount
) {
}
