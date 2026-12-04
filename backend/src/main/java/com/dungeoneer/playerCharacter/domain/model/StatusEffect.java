package com.dungeoneer.playerCharacter.domain.model;

import com.dungeoneer.tavern.domain.model.ModerationStatus;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * First-class Status Effect / Condition catalog entity with combat-control flags.
 */
public record StatusEffect(
        UUID id,
        String ruleset,
        String slug,
        String nameEn,
        String name,
        String description,
        boolean skipsTurn,
        boolean blocksActions,
        boolean blocksReactions,
        boolean blocksMovement,
        boolean breaksConcentration,
        Map<String, Object> modifiers,
        String source,
        UUID ownerId,
        UUID tavernId,
        ModerationStatus moderationStatus,
        String moduleTag,
        Instant deletedAt
) {
    public StatusEffect {
        modifiers = modifiers == null ? Map.of() : Map.copyOf(modifiers);
    }

    public StatusEffect(
            UUID id,
            String ruleset,
            String slug,
            String nameEn,
            String name,
            String description,
            boolean skipsTurn,
            boolean blocksActions,
            boolean blocksReactions,
            boolean blocksMovement,
            boolean breaksConcentration,
            Map<String, Object> modifiers,
            String source,
            UUID ownerId
    ) {
        this(id, ruleset, slug, nameEn, name, description, skipsTurn, blocksActions, blocksReactions,
                blocksMovement, breaksConcentration, modifiers, source, ownerId, null, null, null, null);
    }

    public boolean isHomebrew() {
        return "HOMEBREW".equalsIgnoreCase(ruleset) || "HOMEBREW".equalsIgnoreCase(source);
    }

    public boolean isDeleted() {
        return deletedAt != null;
    }

    public boolean isPublished() {
        return moderationStatus == ModerationStatus.PUBLISHED;
    }
}
