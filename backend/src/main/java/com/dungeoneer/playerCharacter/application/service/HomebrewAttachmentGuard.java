package com.dungeoneer.playerCharacter.application.service;

import com.dungeoneer.playerCharacter.domain.exception.CharacterValidationException;
import com.dungeoneer.playerCharacter.domain.model.HomebrewGoverned;
import com.dungeoneer.tavern.application.service.TavernHomebrewAuthorizationHelper;
import com.dungeoneer.tavern.domain.model.ModerationStatus;

import java.time.Instant;
import java.util.UUID;

public final class HomebrewAttachmentGuard {

    private HomebrewAttachmentGuard() {
    }

    public static void validate(HomebrewGoverned entry, UUID actorUserId, TavernHomebrewAuthorizationHelper auth) {
        if (entry == null || !entry.isHomebrew()) {
            return;
        }
        validateFields(entry.getTavernId(), actorUserId, true, entry.getModerationStatus(), entry.getDeletedAt(), auth);
    }

    public static void validateFields(
            UUID tavernId,
            UUID actorUserId,
            boolean isHomebrew,
            ModerationStatus status,
            Instant deletedAt,
            TavernHomebrewAuthorizationHelper auth) {
        if (!isHomebrew) {
            return;
        }
        if (auth != null) {
            auth.validateAttachableHomebrew(tavernId, actorUserId, true, status, deletedAt);
            return;
        }
        if (deletedAt != null) {
            throw new CharacterValidationException("Cannot attach a soft-deleted homebrew entry to a character");
        }
        if (status != ModerationStatus.PUBLISHED) {
            throw new CharacterValidationException("Cannot attach an unpublished homebrew entry (status: " + status + ")");
        }
    }
}
