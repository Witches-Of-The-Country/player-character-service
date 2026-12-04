package com.dungeoneer.playerCharacter.domain.model;

import com.dungeoneer.tavern.domain.model.ModerationStatus;

import java.time.Instant;
import java.util.UUID;

/**
 * Pure domain contract for reference entities that can be governed by a Tavern.
 */
public interface HomebrewGoverned {

    UUID getId();

    Ruleset getRuleset();

    String getSource();

    UUID getOwnerId();

    UUID getTavernId();

    ModerationStatus getModerationStatus();

    String getModuleTag();

    Instant getDeletedAt();

    default boolean isHomebrew() {
        return getRuleset() == Ruleset.HOMEBREW || "HOMEBREW".equalsIgnoreCase(getSource());
    }

    default boolean isDeleted() {
        return getDeletedAt() != null;
    }

    default boolean isPublished() {
        return getModerationStatus() == ModerationStatus.PUBLISHED;
    }
}
