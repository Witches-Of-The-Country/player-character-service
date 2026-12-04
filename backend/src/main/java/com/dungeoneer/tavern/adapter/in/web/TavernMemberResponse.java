package com.dungeoneer.tavern.adapter.in.web;

import com.dungeoneer.tavern.domain.model.MembershipStatus;
import com.dungeoneer.tavern.domain.model.TavernRole;

import java.time.Instant;
import java.util.UUID;

public record TavernMemberResponse(
        UUID id,
        UUID tavernId,
        UUID userId,
        TavernRole role,
        MembershipStatus status,
        Instant joinedAt,
        Instant updatedAt
) {
}
