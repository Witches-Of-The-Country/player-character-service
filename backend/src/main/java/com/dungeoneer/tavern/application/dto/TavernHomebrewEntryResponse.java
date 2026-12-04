package com.dungeoneer.tavern.application.dto;

import com.dungeoneer.tavern.domain.model.ModerationStatus;

import java.util.UUID;

public record TavernHomebrewEntryResponse(
        UUID id,
        String category,
        UUID tavernId,
        UUID authorId,
        ModerationStatus moderationStatus,
        String moduleTag,
        Object data
) {
}
