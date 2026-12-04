package com.dungeoneer.tavern.application.dto;

import com.dungeoneer.tavern.domain.model.MembershipStatus;
import com.dungeoneer.tavern.domain.model.TavernRole;
import com.dungeoneer.tavern.domain.model.TavernVisibility;

import java.time.Instant;
import java.util.UUID;

public record TavernResult(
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
