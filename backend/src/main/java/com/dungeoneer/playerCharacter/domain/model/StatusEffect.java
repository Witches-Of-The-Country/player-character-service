package com.dungeoneer.playerCharacter.domain.model;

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
        UUID ownerId
) {
    public StatusEffect {
        modifiers = modifiers == null ? Map.of() : Map.copyOf(modifiers);
    }
}
